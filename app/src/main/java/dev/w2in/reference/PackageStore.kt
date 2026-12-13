package dev.w2in.reference

import android.content.Context
import dev.w2in.core.LoadedPackage
import dev.w2in.core.ManifestParser
import dev.w2in.core.PackageIdentity
import dev.w2in.core.PackageReader
import dev.w2in.core.SignatureInfo
import dev.w2in.core.W2inManifest
import org.json.JSONObject
import java.io.File
import java.util.UUID

/**
 * 検証済みパッケージをアプリ専用領域へ展開する。
 *
 * - 展開前に PackageReader が ZIP パス・サイズ・整合性・署名を検証する。
 * - 書き込みは staging ディレクトリで行い、完了後に rename する。
 * - パッケージ間でファイルを共有しない。
 */
class PackageStore(private val context: Context) {

    data class Installed(
        val directory: File,
        val manifest: W2inManifest,
        val identity: PackageIdentity,
        val signature: SignatureInfo,
    ) {
        val contentDirectory: File get() = File(directory, "content")
        val entryFile: File get() = File(directory, manifest.entry)
    }

    private val root = File(context.filesDir, "packages")
    private val prefs = context.getSharedPreferences("w2in_packages", Context.MODE_PRIVATE)

    fun installBundledSampleIfNeeded() {
        if (findById("dev.w2in.sample") != null) return
        val bytes = context.assets.open("sample.w2in").use { it.readBytes() }
        install(bytes)
    }

    fun install(bytes: ByteArray): Installed {
        val loaded = PackageReader.read(bytes)
        val sha = loaded.manifestSha256
        val id = loaded.manifest.id
        val target = File(File(root, id), sha)

        if (!target.isDirectory) {
            val staging = File(root, ".staging/${UUID.randomUUID()}")
            try {
                val contentRoot = File(staging, "content")
                for ((path, data) in loaded.files) {
                    if (!path.startsWith("content/")) continue
                    val file = File(staging, path)
                    file.parentFile?.mkdirs()
                    file.writeBytes(data)
                }
                check(contentRoot.isDirectory) { "package has no content directory" }
                File(staging, "manifest.json").writeBytes(loaded.manifestBytes)
                File(staging, "signature.json").writeText(signatureJson(loaded.signature).toString())
                target.parentFile?.mkdirs()
                if (!staging.renameTo(target)) {
                    staging.copyRecursively(target, overwrite = true)
                    staging.deleteRecursively()
                }
            } finally {
                if (staging.exists()) staging.deleteRecursively()
            }
        }

        prefs.edit()
            .putString("active", target.absolutePath)
            .putString("last", target.absolutePath)
            .apply()
        return readInstalled(target) ?: error("installed package cannot be read back")
    }

    fun active(): Installed? {
        val path = prefs.getString("active", null) ?: prefs.getString("last", null) ?: return null
        return readInstalled(File(path))
    }

    fun findById(id: String): Installed? = list().firstOrNull { it.identity.id == id }

    fun list(): List<Installed> {
        val result = ArrayList<Installed>()
        val ids = root.listFiles()?.filter { it.isDirectory && !it.name.startsWith(".") } ?: return result
        for (idDir in ids) {
            val versions = idDir.listFiles()?.filter { it.isDirectory } ?: continue
            for (dir in versions) {
                readInstalled(dir)?.let { result += it }
            }
        }
        return result.sortedWith(compareBy({ it.identity.name.lowercase() }, { it.identity.version }))
    }

    fun select(installed: Installed) {
        prefs.edit().putString("active", installed.directory.absolutePath).apply()
    }

    fun delete(installed: Installed) {
        installed.directory.deleteRecursively()
        if (prefs.getString("active", null) == installed.directory.absolutePath) {
            prefs.edit().remove("active").apply()
        }
    }

    private fun readInstalled(directory: File): Installed? {
        return try {
            val manifestBytes = File(directory, "manifest.json").readBytes()
            val manifest = ManifestParser.parse(manifestBytes)
            if (!File(directory, manifest.entry).isFile) return null
            val signatureJson = try {
                JSONObject(File(directory, "signature.json").readText())
            } catch (_: Exception) {
                JSONObject()
            }
            val signature = SignatureInfo(
                present = signatureJson.optBoolean("present", false),
                verified = signatureJson.optBoolean("verified", false),
                keyId = signatureJson.optString("keyId").takeIf { it.isNotBlank() },
                publicKeyBase64 = signatureJson.optString("publicKey").takeIf { it.isNotBlank() },
                algorithm = signatureJson.optString("algorithm").takeIf { it.isNotBlank() },
            )
            val identity = PackageIdentity(
                id = manifest.id,
                name = manifest.name,
                version = manifest.version,
                publisherId = manifest.publisher?.id,
                publisherName = manifest.publisher?.name,
                manifestSha256 = dev.w2in.core.sha256Hex(manifestBytes),
                signatureVerified = signature.verified,
                signerKeyId = signature.keyId,
            )
            Installed(directory, manifest, identity, signature)
        } catch (_: Exception) {
            null
        }
    }

    private fun signatureJson(signature: SignatureInfo): JSONObject = JSONObject()
        .put("present", signature.present)
        .put("verified", signature.verified)
        .put("keyId", signature.keyId ?: "")
        .put("publicKey", signature.publicKeyBase64 ?: "")
        .put("algorithm", signature.algorithm ?: "")
}
