package dev.w2in.core

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.charset.StandardCharsets

class ManifestParserTest {

    private fun manifest(overrides: Map<String, Any?> = emptyMap()): ByteArray {
        val json = JSONObject()
            .put("specVersion", "0.1")
            .put("id", "dev.w2in.test")
            .put("name", "Test Pad")
            .put("version", "1.2.3")
            .put("entry", "content/index.html")
            .put("description", "test")
            .put("permissions", org.json.JSONArray(listOf("input.keyboard", "input.pointer")))
            .put("protocol", JSONObject().put("min", 1).put("max", 1))
            .put(
                "integrity",
                JSONObject()
                    .put("algorithm", "sha256")
                    .put("files", JSONObject().put("content/index.html", "0".repeat(64))),
            )
        for ((key, value) in overrides) {
            if (value == null) json.remove(key) else json.put(key, value)
        }
        return json.toString().toByteArray(StandardCharsets.UTF_8)
    }

    @Test
    fun parsesValidManifest() {
        val parsed = ManifestParser.parse(manifest())
        assertEquals("dev.w2in.test", parsed.id)
        assertEquals(setOf(W2inPermission.INPUT_KEYBOARD, W2inPermission.INPUT_POINTER), parsed.permissions)
        assertEquals(listOf("input.keyboard", "input.pointer"), parsed.requestedCapabilities())
    }

    @Test
    fun rejectsUnknownPermission() {
        val bytes = manifest(
            mapOf("permissions" to org.json.JSONArray(listOf("input.keyboard", "system.anything"))),
        )
        assertThrows(PackageFormatException::class.java) { ManifestParser.parse(bytes) }
    }

    @Test
    fun rejectsEntryOutsideContent() {
        assertThrows(PackageFormatException::class.java) {
            ManifestParser.parse(manifest(mapOf("entry" to "index.html")))
        }
    }

    @Test
    fun rejectsUnsupportedProtocolRange() {
        val bytes = manifest(mapOf("protocol" to JSONObject().put("min", 2).put("max", 3)))
        assertThrows(PackageFormatException::class.java) { ManifestParser.parse(bytes) }
    }

    @Test
    fun rejectsTraversalPaths() {
        assertFalse(ManifestParser.isSafeRelativePath("../manifest.json"))
        assertFalse(ManifestParser.isSafeRelativePath("content/../../x"))
        assertFalse(ManifestParser.isSafeRelativePath("C:/x"))
        assertFalse(ManifestParser.isSafeRelativePath("content\\x"))
        assertTrue(ManifestParser.isSafeRelativePath("content/deep/ok.html"))
    }

    @Test
    fun rejectsDuplicatePermissions() {
        val bytes = manifest(
            mapOf("permissions" to org.json.JSONArray(listOf("input.keyboard", "input.keyboard"))),
        )
        assertThrows(PackageFormatException::class.java) { ManifestParser.parse(bytes) }
    }
}
