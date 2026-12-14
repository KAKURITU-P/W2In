package dev.w2in.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WebOriginPolicyTest {

    private val keyA = "a".repeat(64)
    private val keyB = "b".repeat(64)

    @Test
    fun packageOriginsIncludeSignerIdentity() {
        val vnA = WebOriginPolicy.packageHost("dev.w2in.vn", keyA)
        val vnB = WebOriginPolicy.packageHost("dev.w2in.vn", keyB)
        val vnUnsigned = WebOriginPolicy.packageHost("dev.w2in.vn", null)
        val fxA = WebOriginPolicy.packageHost("dev.w2in.fx", keyA)
        assertNotEquals(vnA, vnB)
        assertNotEquals(vnA, vnUnsigned)
        assertNotEquals(vnA, fxA)
        assertTrue(vnA.endsWith(".w2in.local"))
        assertTrue(WebOriginPolicy.isAllowedRequest("dev.w2in.vn", keyA, "https", vnA))
    }

    @Test
    fun sameSignerKeepsOriginAcrossUpdates() {
        assertTrue(
            WebOriginPolicy.packageHost("dev.w2in.vn", keyA) ==
                WebOriginPolicy.packageHost("dev.w2in.vn", keyA),
        )
        assertNotEquals(
            WebOriginPolicy.legacyPackageHost("dev.w2in.vn"),
            WebOriginPolicy.packageHost("dev.w2in.vn", keyA),
        )
    }

    @Test
    fun rejectsExternalAndNonHttpsOrigins() {
        val host = WebOriginPolicy.packageHost("dev.w2in.vn", keyA)
        assertFalse(WebOriginPolicy.isAllowedRequest("dev.w2in.vn", keyA, "http", host))
        assertFalse(WebOriginPolicy.isAllowedRequest("dev.w2in.vn", keyA, "https", "example.com"))
        assertFalse(WebOriginPolicy.isAllowedRequest("dev.w2in.vn", keyA, "file", null))
        assertFalse(WebOriginPolicy.isAllowedRequest("dev.w2in.vn", keyA, "https", null))
        assertFalse(WebOriginPolicy.isAllowedRequest("dev.w2in.fx", keyA, "https", host))
        assertFalse(WebOriginPolicy.isAllowedRequest("dev.w2in.vn", keyB, "https", host))
        assertFalse(WebOriginPolicy.isAllowedRequest("dev.w2in.vn", null, "https", host))
    }

    @Test
    fun reservesRuntimeMetadataAndSdkPaths() {
        assertTrue(WebOriginPolicy.isReservedPath(".w2in/manifest.json"))
        assertTrue(WebOriginPolicy.isReservedPath("META-INF/publisher.sig"))
        assertTrue(WebOriginPolicy.isReservedPath("__w2in/sdk.js"))
        assertTrue(WebOriginPolicy.isReservedPath("manifest.json"))
        assertTrue(WebOriginPolicy.isReservedPath("source.txt"))
        assertFalse(WebOriginPolicy.isReservedPath("content/index.html"))
        assertFalse(WebOriginPolicy.isReservedPath("index.html"))
        assertFalse(WebOriginPolicy.isReservedPath("ui/pad.js"))
    }
}
