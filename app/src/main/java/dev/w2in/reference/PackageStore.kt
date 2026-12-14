package dev.w2in.reference

import android.content.Context
import dev.w2in.core.LoadedPackage
import dev.w2in.core.ManifestParser
import dev.w2in.core.PackageIdentity
import dev.w2in.core.PackageReader
import dev.w2in.core.PackageVersion
import dev.w2in.core.SemVer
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
        /** Where the package came from, when the runtime knows it. */
        val source: String?,
        /** Stable per-install identifier; unsigned packages use it for storage. */
        val installId: String,
    ) {
        val entryFile: File get() = File(directory, manifest.entry)
        val iconFile: File? get() = manifest.icon?.let { File(directory, it) }
    }

    private val root = File(context.filesDir, "packages")
    private val prefs = context.getSharedPreferences("w2in_packages", Context.MODE_PRIVATE)

    fun install(
        bytes: ByteArray,
        source: String? = null,
        installId: String? = null,
    ): Installed {
        val loaded = PackageReader.read(bytes)
        val sha = loaded.packageSha256
        val id = loaded.manifest.id
        // The same bytes for the same trust identity are one install, not a duplicate.
        val duplicate = listAll().firstOrNull {
            it.identity.id == id &&
                it.identity.packageSha256 == loaded.packageSha256 &&
                it.identity.signerKeySha256 == loaded.identity.signerKeySha256 &&
                (loaded.identity.signerKeySha256 != null || it.installId == installId)
        }
        if (duplicate != null) {
            // Re-importing the same bytes must not silently replace a retained
            // older install. Keep the identity's current reference if one exists.
            val current = currentFor(duplicate)
            val chosen = current ?: duplicate
            if (current == null) {
                prefs.edit()
                    .putString(currentKey(duplicate), duplicate.directory.absolutePath)
                    .apply()
            }
            prefs.edit().putString("active", chosen.directory.absolutePath).apply()
            return chosen
        }

        val resolvedInstallId = installId ?: UUID.randomUUID().toString()
        val installLabel = resolvedInstallId.replace(Regex("[^A-Za-z0-9._-]"), "_").take(8)
        val target = File(File(root, id), "$sha-$installLabel")

        if (!target.isDirectory) {
            val staging = File(root, ".staging/${UUID.randomUUID()}")
            try {
                for ((path, data) in loaded.files) {
                    val file = File(staging, path)
                    file.parentFile?.mkdirs()
                    file.writeBytes(data)
                }
                check(File(staging, loaded.manifest.entry).isFile) { "package entry is missing" }
                // Runtime metadata is kept out of the HTML-visible package root.
                val meta = File(staging, ".w2in").apply { mkdirs() }
                File(meta, "manifest.json").writeBytes(loaded.manifestBytes)
                File(meta, "package.sha256").writeText(loaded.packageSha256)
                File(meta, "signature.json").writeText(signatureJson(loaded.signature).toString())
                File(meta, "install-id").writeText(resolvedInstallId)
                source?.let { File(meta, "source.txt").writeText(it) }
                target.parentFile?.mkdirs()
                if (!staging.renameTo(target)) {
                    staging.copyRecursively(target, overwrite = true)
                    staging.deleteRecursively()
                }
            } finally {
                if (staging.exists()) staging.deleteRecursively()
            }
        }

        val installed = readInstalled(target) ?: error("installed package cannot be read back")
        prefs.edit()
            .putString("active", target.absolutePath)
            .putString("last", target.absolutePath)
            .putString(currentKey(installed), target.absolutePath)
            .apply()
        return installed
    }

    fun active(): Installed? {
        val path = prefs.getString("active", null) ?: prefs.getString("last", null) ?: return null
        return readInstalled(File(path))
    }

    fun findById(id: String): Installed? = list().firstOrNull { it.identity.id == id }

    /** Every installed directory, including superseded versions kept for rollback. */
    fun listAll(): List<Installed> {
        val result = ArrayList<Installed>()
        val ids = root.listFiles()?.filter { it.isDirectory && !it.name.startsWith(".") } ?: return result
        for (idDir in ids) {
            val versions = idDir.listFiles()?.filter { it.isDirectory } ?: continue
            for (dir in versions) {
                readInstalled(dir)?.let { result += it }
            }
        }
        return result
    }

    /**
     * One visible Input per logical identity. The active install wins; otherwise
     * the highest SemVer is shown. Old directories are kept for rollback.
     */
    private fun identityKey(installed: Installed): String =
        installed.identity.id + ":" +
            (installed.identity.signerKeySha256 ?: "unsigned:" + installed.installId)

    private fun currentKey(installed: Installed): String = "current:" + identityKey(installed)

    private fun currentFor(installed: Installed): Installed? {
        val path = prefs.getString(currentKey(installed), null) ?: return null
        return readInstalled(File(path))
    }

    fun list(): List<Installed> {
        val activePath = prefs.getString("active", null)
        return listAll()
            .groupBy { identityKey(it) }
            .values
            .map { versions ->
                val key = currentKey(versions.first())
                val currentPath = prefs.getString(key, null)
                val chosen = versions.firstOrNull { it.directory.absolutePath == currentPath }
                    ?: versions.firstOrNull { it.directory.absolutePath == activePath }
                    ?: versions.maxWith(
                        compareBy { PackageVersion.parse(it.manifest.version) ?: SemVer(0, 0, 0) },
                    )
                if (currentPath == null) {
                    prefs.edit().putString(key, chosen.directory.absolutePath).apply()
                }
                chosen
            }
            .sortedWith(compareBy({ it.identity.name.lowercase() }, { it.identity.version }))
    }

    fun select(installed: Installed) {
        prefs.edit()
            .putString("active", installed.directory.absolutePath)
            .putString(currentKey(installed), installed.directory.absolutePath)
            .apply()
    }

    /** Explicit user rollback; saved data compatibility is not guaranteed. */
    fun rollback(installed: Installed) = select(installed)

    fun delete(installed: Installed) {
        installed.directory.deleteRecursively()
        val editor = prefs.edit()
        if (prefs.getString("active", null) == installed.directory.absolutePath) {
            editor.remove("active")
        }
        if (prefs.getString(currentKey(installed), null) == installed.directory.absolutePath) {
            editor.remove(currentKey(installed))
        }
        editor.apply()
    }

    private fun metadata(directory: File, name: String): File {
        val nested = File(File(directory, ".w2in"), name)
        return if (nested.isFile) nested else File(directory, name)
    }

    private fun readInstallId(directory: File): String? = try {
        File(File(directory, ".w2in"), "install-id").readText().trim().takeIf { it.isNotEmpty() }
    } catch (_: Exception) {
        null
    }

    private fun readInstalled(directory: File): Installed? {
        return try {
            val manifestBytes = metadata(directory, "manifest.json").readBytes()
            val manifest = ManifestParser.parse(manifestBytes)
            if (!File(directory, manifest.entry).isFile) return null
            val signatureJson = try {
                JSONObject(metadata(directory, "signature.json").readText())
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
            val manifestSha256 = dev.w2in.core.sha256Hex(manifestBytes)
            val packageSha256 = try {
                metadata(directory, "package.sha256").readText().trim()
            } catch (_: Exception) {
                manifestSha256
            }
            val identity = PackageIdentity(
                id = manifest.id,
                name = manifest.name,
                version = manifest.version,
                publisherId = manifest.publisher?.id,
                publisherName = manifest.publisher?.name,
                manifestSha256 = manifestSha256,
                packageSha256 = packageSha256,
                signatureVerified = signature.verified,
                signerKeyId = signature.keyId,
                signerKeySha256 = signature.publicKeyBase64
                    ?.let { java.util.Base64.getDecoder().decode(it) }
                    ?.let { dev.w2in.core.sha256Hex(it) },
            )
            val source = try {
                metadata(directory, "source.txt").readText().takeIf { it.isNotBlank() }
            } catch (_: Exception) {
                null
            }
            Installed(
                directory,
                manifest,
                identity,
                signature,
                source,
                readInstallId(directory) ?: packageSha256,
            )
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
