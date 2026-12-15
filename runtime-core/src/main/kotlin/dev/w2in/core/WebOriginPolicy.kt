package dev.w2in.core

import java.net.URLDecoder
import java.nio.charset.StandardCharsets
import java.util.Locale

/**
 * Origin and path policy for package content served to a WebView.
 *
 * This is deliberately free of Android types so the allow/deny decisions can
 * be tested on the JVM. The WebView still has to enforce the same decisions.
 */
object WebOriginPolicy {
    const val BASE_HOST = "w2in.local"
    const val SDK_PATH = "/__w2in/sdk.js"

    private val RESERVED_ROOT_FILES = setOf(
        "manifest.json",
        "signature.json",
        "package.sha256",
        "source.txt",
    )

    /**
     * Origin subject: package id plus signer public-key fingerprint.
     * An unsigned package uses its install id, so separate unsigned installs
     * and signed packages of the same id never share origin storage.
     */
    fun storageSubject(
        packageId: String,
        signerFingerprint: String?,
        installId: String? = null,
    ): String = packageId + "\n" + if (signerFingerprint != null) {
        "key:" + signerFingerprint.lowercase()
    } else {
        "unsigned:" + (installId ?: "legacy")
    }

    /** A stable DNS label for one package identity. The id is not used verbatim. */
    fun packageHost(
        packageId: String,
        signerFingerprint: String?,
        installId: String? = null,
    ): String =
        "p-" + sha256Hex(
            storageSubject(packageId, signerFingerprint, installId)
                .toByteArray(StandardCharsets.UTF_8),
        ).take(16) + "." + BASE_HOST

    fun origin(
        packageId: String,
        signerFingerprint: String?,
        installId: String? = null,
    ): String = "https://" + packageHost(packageId, signerFingerprint, installId)

    fun isAllowedRequest(
        packageId: String,
        signerFingerprint: String?,
        installId: String?,
        scheme: String?,
        host: String?,
    ): Boolean =
        scheme == "https" && host == packageHost(packageId, signerFingerprint, installId)

    /** Origin used by pre-fingerprint Beta builds, kept only for migration decisions. */
    fun legacyPackageHost(packageId: String): String =
        "p-" + sha256Hex(packageId.toByteArray(StandardCharsets.UTF_8)).take(16) + "." + BASE_HOST

    /** Runtime metadata, signature metadata, and the SDK namespace are never package content. */
    fun isReservedPath(relative: String): Boolean {
        val normalized = relative.lowercase(Locale.ROOT)
        if (normalized.startsWith(".w2in/") ||
            normalized.startsWith("meta-inf/") ||
            normalized.startsWith("__w2in/")
        ) {
            return true
        }
        return normalized in RESERVED_ROOT_FILES
    }

    /** A request path after decoding, before filesystem resolution. */
    sealed interface RequestPath {
        /** The runtime-served SDK path. */
        data object Sdk : RequestPath

        /** A package-relative content path. */
        data class Content(val relative: String) : RequestPath

        /** The request must not be served. */
        data class Rejected(val reason: String) : RequestPath
    }

    /**
     * Decodes and validates one URL path for package content.
     *
     * - Exactly one percent-decoding pass.
     * - `+` stays a literal plus (URLDecoder is form decoding).
     * - Rejects control characters, backslash and colon.
     * - Rejects empty, absolute and dot segments.
     * - Rejects reserved runtime paths, case-insensitively.
     *
     * The caller still has to canonicalize the result and confirm that it is
     * under the package root.
     */
    fun requestPath(encodedPath: String?, entryPath: String): RequestPath {
        val raw = encodedPath ?: "/"
        val decoded = try {
            URLDecoder.decode(raw.replace("+", "%2B"), "UTF-8")
        } catch (_: Exception) {
            return RequestPath.Rejected("invalid percent encoding")
        }
        if (decoded == SDK_PATH) return RequestPath.Sdk
        if (decoded.any { it.code < 0x20 || it == '\\' || it == ':' }) {
            return RequestPath.Rejected("unsafe character")
        }
        val relative = when {
            decoded == "/" || decoded.isEmpty() -> entryPath
            else -> decoded.removePrefix("/")
        }
        if (relative.isEmpty() || relative.startsWith("/")) {
            return RequestPath.Rejected("empty or absolute path")
        }
        val segments = relative.split('/')
        if (segments.any { it.isEmpty() || it == "." || it == ".." }) {
            return RequestPath.Rejected("unsafe path segment")
        }
        if (isReservedPath(relative)) return RequestPath.Rejected("reserved path")
        return RequestPath.Content(relative)
    }
}
