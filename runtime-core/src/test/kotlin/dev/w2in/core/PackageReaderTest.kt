package dev.w2in.core

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class PackageReaderTest {

    private fun zip(entries: Map<String, ByteArray>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            for ((name, bytes) in entries) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(bytes)
                zip.closeEntry()
            }
        }
        return out.toByteArray()
    }

    private fun packageBytes(
        content: Map<String, String> = mapOf("content/index.html" to "<html>ok</html>"),
        permissions: List<String> = listOf("input.keyboard"),
        signature: Pair<ByteArray, ByteArray>? = null,
    ): ByteArray {
        val contentBytes = content.mapValues { it.value.toByteArray(StandardCharsets.UTF_8) }
        val hashes = JSONObject()
        for ((path, bytes) in contentBytes) hashes.put(path, sha256Hex(bytes))
        val manifest = JSONObject()
            .put("specVersion", "0.1")
            .put("id", "dev.w2in.test")
            .put("name", "Test Pad")
            .put("version", "1.0.0")
            .put("entry", "content/index.html")
            .put("permissions", org.json.JSONArray(permissions))
            .put("protocol", JSONObject().put("min", 1).put("max", 1))
            .put("integrity", JSONObject().put("algorithm", "sha256").put("files", hashes))
            .toString(2)
            .toByteArray(StandardCharsets.UTF_8)
        val entries = LinkedHashMap<String, ByteArray>()
        entries["manifest.json"] = manifest
        entries.putAll(contentBytes)
        if (signature != null) {
            val (publicKey, sig) = signature
            entries["META-INF/publisher.sig"] = sig
            entries["META-INF/publisher.json"] = JSONObject()
                .put("algorithm", "ed25519")
                .put("keyId", "test-key")
                .put("publicKey", java.util.Base64.getEncoder().encodeToString(publicKey))
                .toString()
                .toByteArray(StandardCharsets.UTF_8)
        }
        return zip(entries)
    }

    @Test
    fun readsAndVerifiesContentHashes() {
        val loaded = PackageReader.read(packageBytes())
        assertEquals("dev.w2in.test", loaded.manifest.id)
        assertTrue(loaded.files.containsKey("content/index.html"))
        assertFalse(loaded.signature.present)
        assertEquals("dev.w2in.test", loaded.identity.id)
    }

    @Test
    fun rejectsContentThatIsNotInIntegrity() {
        val index = "<html>ok</html>".toByteArray(StandardCharsets.UTF_8)
        val manifest = JSONObject()
            .put("specVersion", "0.1")
            .put("id", "dev.w2in.test")
            .put("name", "Test Pad")
            .put("version", "1.0.0")
            .put("entry", "content/index.html")
            .put("permissions", org.json.JSONArray())
            .put("protocol", JSONObject().put("min", 1).put("max", 1))
            .put(
                "integrity",
                JSONObject().put("algorithm", "sha256").put(
                    "files",
                    JSONObject().put("content/index.html", sha256Hex(index)),
                ),
            )
            .toString()
            .toByteArray(StandardCharsets.UTF_8)
        val bytes = zip(
            mapOf(
                "manifest.json" to manifest,
                "content/index.html" to index,
                "content/extra.js" to "alert(1)".toByteArray(),
            ),
        )
        assertThrows(PackageFormatException::class.java) { PackageReader.read(bytes) }
    }

    @Test
    fun rejectsHashMismatch() {
        val manifest = JSONObject()
            .put("specVersion", "0.1")
            .put("id", "dev.w2in.test")
            .put("name", "Test Pad")
            .put("version", "1.0.0")
            .put("entry", "content/index.html")
            .put("permissions", org.json.JSONArray())
            .put("protocol", JSONObject().put("min", 1).put("max", 1))
            .put(
                "integrity",
                JSONObject().put("algorithm", "sha256").put(
                    "files",
                    JSONObject().put("content/index.html", "0".repeat(64)),
                ),
            )
            .toString()
            .toByteArray(StandardCharsets.UTF_8)
        val bytes = zip(
            mapOf(
                "manifest.json" to manifest,
                "content/index.html" to "<html>original</html>".toByteArray(),
            ),
        )
        assertThrows(PackageFormatException::class.java) { PackageReader.read(bytes) }
    }

    @Test
    fun rejectsTraversalEntries() {
        val bytes = zip(
            mapOf(
                "manifest.json" to "{}".toByteArray(),
                "../escape.html" to "x".toByteArray(),
            ),
        )
        assertThrows(PackageFormatException::class.java) { PackageReader.read(bytes) }
    }

    @Test
    fun rejectsIncompleteSignature() {
        val loaded = packageBytes(signature = Pair(ByteArray(32), ByteArray(64)))
        // The signature entries exist, but the signature itself is invalid.
        assertThrows(PackageFormatException::class.java) { PackageReader.read(loaded) }
    }

    @Test
    fun rejectsContentOutsideAllowedLayout() {
        val bytes = zip(
            mapOf(
                "manifest.json" to "{}".toByteArray(),
                "native/lib.so" to "x".toByteArray(),
            ),
        )
        assertThrows(PackageFormatException::class.java) { PackageReader.read(bytes) }
    }
}
