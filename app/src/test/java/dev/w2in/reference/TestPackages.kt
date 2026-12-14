package dev.w2in.reference

import dev.w2in.core.sha256Hex
import net.i2p.crypto.eddsa.EdDSAEngine
import net.i2p.crypto.eddsa.EdDSAPublicKey
import net.i2p.crypto.eddsa.KeyPairGenerator
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.security.KeyPair
import java.security.SecureRandom
import java.util.Base64
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Builds real .w2in archives so PackageStore tests use PackageReader validation. */
object TestPackages {

    fun keyPair(): KeyPair =
        KeyPairGenerator().apply { initialize(256, SecureRandom()) }.generateKeyPair()

    fun unsigned(
        id: String = "dev.w2in.test",
        version: String = "1.0.0",
        permissions: Map<String, Boolean> = emptyMap(),
        content: String = "<html>content</html>",
        tamperContent: Boolean = false,
    ): ByteArray = build(
        id, version, permissions, content, null,
        corruptSignature = false, tamperContent = tamperContent,
    )

    fun signed(
        signer: KeyPair,
        id: String = "dev.w2in.test",
        version: String = "1.0.0",
        permissions: Map<String, Boolean> = emptyMap(),
        content: String = "<html>content</html>",
        corruptSignature: Boolean = false,
        tamperContent: Boolean = false,
    ): ByteArray = build(
        id, version, permissions, content, signer,
        corruptSignature = corruptSignature, tamperContent = tamperContent,
    )

    private fun build(
        id: String,
        version: String,
        permissions: Map<String, Boolean>,
        content: String,
        signer: KeyPair?,
        corruptSignature: Boolean,
        tamperContent: Boolean,
    ): ByteArray {
        val files = LinkedHashMap<String, ByteArray>()
        files["index.html"] = content.toByteArray(Charsets.UTF_8)

        val integrity = JSONObject()
        for ((path, data) in files) integrity.put(path, sha256Hex(data))

        val manifest = JSONObject()
            .put("specVersion", "0.1")
            .put("id", id)
            .put("name", "Test Input")
            .put("version", version)
            .put("entry", "index.html")
            .put("description", "test package")
            .put("protocol", JSONObject().put("min", 1).put("max", 100))
            .put("integrity", JSONObject().put("algorithm", "sha256").put("files", integrity))
        if (permissions.isNotEmpty()) {
            val required = JSONArray()
            val optional = JSONArray()
            for ((wire, isRequired) in permissions) {
                if (isRequired) required.put(wire) else optional.put(wire)
            }
            manifest.put(
                "permissions",
                JSONObject().put("required", required).put("optional", optional),
            )
        }
        val manifestBytes = manifest.toString().toByteArray(Charsets.UTF_8)

        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            fun entry(name: String, data: ByteArray) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(data)
                zip.closeEntry()
            }
            entry("manifest.json", manifestBytes)
            if (signer != null) {
                val engine = EdDSAEngine()
                engine.initSign(signer.private)
                engine.update(manifestBytes)
                var signature = engine.sign()
                if (corruptSignature) {
                    signature = signature.copyOf()
                    signature[0] = (signature[0].toInt() xor 0xFF).toByte()
                }
                val publicKey = Base64.getEncoder()
                    .encodeToString((signer.public as EdDSAPublicKey).abyte)
                entry(
                    "META-INF/publisher.json",
                    JSONObject()
                        .put("algorithm", "ed25519")
                        .put("keyId", "test-key")
                        .put("publicKey", publicKey)
                        .toString()
                        .toByteArray(Charsets.UTF_8),
                )
                entry("META-INF/publisher.sig", signature)
            }
            for ((path, data) in files) {
                entry(
                    path,
                    if (tamperContent && path == "index.html") {
                        "tampered".toByteArray(Charsets.UTF_8)
                    } else {
                        data
                    },
                )
            }
        }
        return out.toByteArray()
    }
}
