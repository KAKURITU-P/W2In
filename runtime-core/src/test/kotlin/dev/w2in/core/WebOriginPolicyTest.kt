package dev.w2in.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WebOriginPolicyTest {

    @Test
    fun packageOriginsAreDistinctAndStable() {
        val vn = WebOriginPolicy.packageHost("dev.w2in.vn")
        val fx = WebOriginPolicy.packageHost("dev.w2in.fx")
        assertNotEquals(vn, fx)
        assertTrue(vn.endsWith(".w2in.local"))
        assertTrue(fx.endsWith(".w2in.local"))
        assertTrue(WebOriginPolicy.isAllowedRequest("dev.w2in.vn", "https", vn))
    }

    @Test
    fun rejectsExternalAndNonHttpsOrigins() {
        val host = WebOriginPolicy.packageHost("dev.w2in.vn")
        assertFalse(WebOriginPolicy.isAllowedRequest("dev.w2in.vn", "http", host))
        assertFalse(WebOriginPolicy.isAllowedRequest("dev.w2in.vn", "https", "example.com"))
        assertFalse(WebOriginPolicy.isAllowedRequest("dev.w2in.vn", "file", null))
        assertFalse(WebOriginPolicy.isAllowedRequest("dev.w2in.vn", "https", null))
        assertFalse(WebOriginPolicy.isAllowedRequest("dev.w2in.fx", "https", host))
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
