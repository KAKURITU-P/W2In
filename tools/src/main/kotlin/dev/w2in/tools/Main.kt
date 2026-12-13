package dev.w2in.tools

import dev.w2in.core.Ed25519
import dev.w2in.core.ManifestParser
import dev.w2in.core.PackageReader
import dev.w2in.core.W2in
import dev.w2in.core.sha256Hex
import net.i2p.crypto.eddsa.EdDSAEngine
import net.i2p.crypto.eddsa.EdDSAPrivateKey
import net.i2p.crypto.eddsa.EdDSAPublicKey
import net.i2p.crypto.eddsa.spec.EdDSANamedCurveTable
import net.i2p.crypto.eddsa.spec.EdDSAPrivateKeySpec
import net.i2p.crypto.eddsa.spec.EdDSAPublicKeySpec
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import kotlin.system.exitProcess

/**
 * .w2in パッケージのビルド・署名・検査ツール。
 *
 * 使い方:
 *   gradlew :tools:run --args="keygen tools/keys dev.w2in.sample"
 *   gradlew :tools:run --args="build packages/sample dist/sample.w2in --key tools/keys/dev.w2in.sample.private --key-id dev.w2in.sample"
 *   gradlew :tools:run --args="inspect dist/sample.w2in"
 *
 * 秘密鍵は 32 バイトの Ed25519 seed を Base64 で保存する。
 * tools/keys 配下の private ファイルは .gitignore で除外している。
 */
fun main(args: Array<String>) {
    if (args.isEmpty()) {
        usage()
        exitProcess(2)
    }
    try {
        when (args[0]) {
            "keygen" -> keygen(args)
            "build" -> build(args)
            "inspect" -> inspect(args)
            else -> {
                usage()
                exitProcess(2)
            }
        }
    } catch (e: Exception) {
        System.err.println("error: ${e.message}")
        exitProcess(1)
    }
}

private fun usage() {
    println(
        """
        W2IN package tools 0.1 (Beta)

          keygen <outputDir> <keyId>
          build <sourceDir> <output.w2in> [--key <privateKeyFile>] [--key-id <keyId>]
          inspect <package.w2in>
        """.trimIndent()
    )
}

private val spec = EdDSANamedCurveTable.getByName("Ed25519")

private fun keygen(args: Array<String>) {
    if (args.size < 3) throw IllegalArgumentException("keygen needs <outputDir> <keyId>")
    val dir = File(args[1]).apply { mkdirs() }
    val keyId = args[2]
    if (!Regex("^[A-Za-z0-9._-]{3,64}$").matches(keyId)) {
        throw IllegalArgumentException("keyId must match [A-Za-z0-9._-]{3,64}")
    }
    val seed = ByteArray(32).also { SecureRandom().nextBytes(it) }
    val privateKey = EdDSAPrivateKey(EdDSAPrivateKeySpec(seed, spec))
    val publicKey = EdDSAPublicKey(EdDSAPublicKeySpec(privateKey.a, spec))
    val publicBytes = publicKey.a.toByteArray()
    File(dir, "$keyId.private").writeText(Base64.getEncoder().encodeToString(seed))
    File(dir, "$keyId.public").writeText(Base64.getEncoder().encodeToString(publicBytes))
    println("keyId:     $keyId")
    println("private:   ${File(dir, "$keyId.private").absolutePath}")
    println("public:    ${File(dir, "$keyId.public").absolutePath}")
    println("publicKey: ${Base64.getEncoder().encodeToString(publicBytes)}")
}

private fun build(args: Array<String>) {
    if (args.size < 3) throw IllegalArgumentException("build needs <sourceDir> <output.w2in>")
    val sourceDir = File(args[1])
    if (!sourceDir.isDirectory) throw IllegalArgumentException("source directory not found: $sourceDir")
    val output = File(args[2])
    var keyFile: File? = null
    var keyId: String? = null
    var i = 3
    while (i < args.size) {
        when (args[i]) {
            "--key" -> keyFile = File(args[++i])
            "--key-id" -> keyId = args[++i]
            else -> throw IllegalArgumentException("unknown option: ${args[i]}")
        }
        i++
    }
    if (keyFile != null && keyId == null) {
        // Default to the key file name without its extension.
        keyId = keyFile.name.substringBeforeLast('.')
    }

    val contentDir = File(sourceDir, "content")
    if (!contentDir.isDirectory) throw IllegalArgumentException("content/ is missing")
    val files = contentDir.walkTopDown()
        .filter { it.isFile }
        .sortedBy { it.relativeTo(sourceDir).invariantSeparatorsPath }
        .associateBy { it.relativeTo(sourceDir).invariantSeparatorsPath }
    if (files.isEmpty()) throw IllegalArgumentException("content/ has no files")
    if (files.size > W2in.MAX_ENTRIES - 8) throw IllegalArgumentException("too many files")

    val manifestFile = File(sourceDir, "manifest.json")
    val manifest = JSONObject(manifestFile.readText(StandardCharsets.UTF_8))
    val entry = manifest.optString("entry")
    if (entry !in files) throw IllegalArgumentException("entry is not present under content/: $entry")

    val integrity = JSONObject().put("algorithm", "sha256")
    val hashes = JSONObject()
    for ((path, file) in files) {
        val bytes = file.readBytes()
        if (bytes.size > W2in.MAX_ENTRY_BYTES) throw IllegalArgumentException("file is too large: $path")
        hashes.put(path, sha256Hex(bytes))
    }
    integrity.put("files", hashes)
    manifest.put("integrity", integrity)

    val writer = StableJson()
    val manifestBytes = writer.write(manifest).toByteArray(StandardCharsets.UTF_8)
    ManifestParser.parse(manifestBytes)

    val entries = LinkedHashMap<String, ByteArray>()
    entries["manifest.json"] = manifestBytes
    for ((path, file) in files) entries[path] = file.readBytes()

    if (keyFile != null) {
        val seed = Base64.getDecoder().decode(keyFile.readText().trim())
        if (seed.size != 32) throw IllegalArgumentException("private key must be 32 raw bytes (Base64)")
        val privateKey = EdDSAPrivateKey(EdDSAPrivateKeySpec(seed, spec))
        val publicKey = EdDSAPublicKey(EdDSAPublicKeySpec(privateKey.a, spec))
        val publicBytes = publicKey.a.toByteArray()
        val engine = EdDSAEngine(MessageDigest.getInstance("SHA-512"))
        engine.initSign(privateKey)
        engine.update(manifestBytes)
        val signature = engine.sign()
        val publisher = StableJson().write(
            JSONObject()
                .put("algorithm", "ed25519")
                .put("keyId", keyId)
                .put("publicKey", Base64.getEncoder().encodeToString(publicBytes))
        ).toByteArray(StandardCharsets.UTF_8)
        entries["META-INF/publisher.sig"] = signature
        entries["META-INF/publisher.json"] = publisher
        if (!Ed25519.verify(publicBytes, manifestBytes, signature)) {
            throw IllegalStateException("self-check: signature does not verify")
        }
    }

    val zipBytes = writeZip(entries)
    val loaded = PackageReader.read(zipBytes)

    output.parentFile?.mkdirs()
    output.writeBytes(zipBytes)
    println("built:      ${output.absolutePath}")
    println("bytes:      ${zipBytes.size}")
    println("package:    ${loaded.manifest.id} ${loaded.manifest.version}")
    println("manifest:   ${loaded.manifestSha256}")
    println("signed:     ${loaded.signature.verified}${loaded.signature.keyId?.let { " ($it)" } ?: ""}")
}

private fun inspect(args: Array<String>) {
    if (args.size < 2) throw IllegalArgumentException("inspect needs <package.w2in>")
    val loaded = PackageReader.read(File(args[1]))
    println("id:          ${loaded.manifest.id}")
    println("name:        ${loaded.manifest.name}")
    println("version:     ${loaded.manifest.version}")
    println("spec:        ${loaded.manifest.specVersion}")
    println("protocol:    ${loaded.manifest.protocol.min}..${loaded.manifest.protocol.max}")
    println("entry:       ${loaded.manifest.entry}")
    println("permissions: ${loaded.manifest.requestedCapabilities()}")
    println("publisher:   ${loaded.manifest.publisher?.id ?: "-"} / ${loaded.manifest.publisher?.name ?: "-"}")
    println("manifest:    ${loaded.manifestSha256}")
    println("signature:   present=${loaded.signature.present} verified=${loaded.signature.verified} keyId=${loaded.signature.keyId ?: "-"}")
    println("files:")
    for ((path, bytes) in loaded.files.entries.sortedBy { it.key }) {
        println("  ${String.format("%7d", bytes.size)}  $path")
    }
}

private fun writeZip(entries: Map<String, ByteArray>): ByteArray {
    val out = ByteArrayOutputStream()
    ZipOutputStream(out).use { zip ->
        for ((name, data) in entries) {
            val entry = ZipEntry(name)
            entry.time = 315_532_800_000L // 1980-01-01, the earliest ZIP timestamp.
            zip.putNextEntry(entry)
            zip.write(data)
            zip.closeEntry()
        }
    }
    return out.toByteArray()
}

/**
 * JSONObject はキー順を保持しないため、オブジェクトのキーを辞書順に並べた
 * 安定した JSON を出力する。署名対象のバイト列を再現可能にするために使う。
 */
private class StableJson {
    fun write(value: Any?): String {
        val sb = StringBuilder()
        writeValue(sb, value, 0)
        sb.append('\n')
        return sb.toString()
    }

    private fun writeValue(sb: StringBuilder, value: Any?, indent: Int) {
        when (value) {
            null, JSONObject.NULL -> sb.append("null")
            is JSONObject -> {
                sb.append("{\n")
                val keys = value.keys().asSequence().toList().sorted()
                keys.forEachIndexed { index, key ->
                    indent(sb, indent + 1)
                    sb.append(JSONObject.quote(key)).append(": ")
                    writeValue(sb, value.get(key), indent + 1)
                    if (index != keys.lastIndex) sb.append(',')
                    sb.append('\n')
                }
                indent(sb, indent)
                sb.append('}')
            }
            is JSONArray -> {
                if (value.length() == 0) {
                    sb.append("[]")
                    return
                }
                sb.append("[\n")
                for (index in 0 until value.length()) {
                    indent(sb, indent + 1)
                    writeValue(sb, value.get(index), indent + 1)
                    if (index != value.length() - 1) sb.append(',')
                    sb.append('\n')
                }
                indent(sb, indent)
                sb.append(']')
            }
            is String -> sb.append(JSONObject.quote(value))
            is Boolean -> sb.append(value.toString())
            is Int, is Long, is Short, is Byte -> sb.append(value.toString())
            is Double -> sb.append(if (value == value.toLong().toDouble()) value.toLong().toString() else value.toString())
            is Float -> sb.append(if (value == value.toLong().toFloat()) value.toLong().toString() else value.toString())
            else -> sb.append(JSONObject.quote(value.toString()))
        }
    }

    private fun indent(sb: StringBuilder, level: Int) {
        for (i in 0 until level) sb.append("  ")
    }
}
