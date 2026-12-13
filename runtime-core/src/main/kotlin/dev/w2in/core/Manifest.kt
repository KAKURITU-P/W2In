package dev.w2in.core

import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

class PackageFormatException(message: String) : Exception(message)

data class PublisherIdentity(val id: String, val name: String)

data class ProtocolRange(val min: Int, val max: Int) {
    fun supports(version: Int): Boolean = version in min..max
}

data class IntegrityManifest(val algorithm: String, val files: Map<String, String>)

data class W2inManifest(
    val specVersion: String,
    val id: String,
    val name: String,
    val version: String,
    val entry: String,
    val description: String,
    val publisher: PublisherIdentity?,
    val permissions: Set<W2inPermission>,
    val protocol: ProtocolRange,
    val integrity: IntegrityManifest,
) {
    fun requestedCapabilities(): List<String> = permissions.map { it.wire }.sorted()
}

data class PackageIdentity(
    val id: String,
    val name: String,
    val version: String,
    val publisherId: String?,
    val publisherName: String?,
    val manifestSha256: String,
    val signatureVerified: Boolean,
    val signerKeyId: String?,
)

fun sha256Hex(bytes: ByteArray): String =
    MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

object ManifestParser {
    private val idRegex = Regex("^[a-z][a-z0-9]*([._-][a-z0-9]+)*$")
    private val versionRegex = Regex("^[0-9]+\\.[0-9]+\\.[0-9]+([+-][A-Za-z0-9.-]+)?$")
    private val specVersionRegex = Regex("^0\\.1(\\.\\d+)?$")

    fun parse(bytes: ByteArray): W2inManifest {
        if (bytes.size > W2in.MAX_MANIFEST_BYTES) {
            throw PackageFormatException("manifest.json is too large")
        }
        val text = String(bytes, StandardCharsets.UTF_8)
        val json = try {
            JSONObject(text)
        } catch (e: Exception) {
            throw PackageFormatException("manifest.json is not a JSON object")
        }

        val specVersion = json.optString("specVersion")
        if (!specVersionRegex.matches(specVersion)) {
            throw PackageFormatException("unsupported specVersion: $specVersion")
        }
        val id = json.optString("id")
        if (id.length !in 3..64 || !idRegex.matches(id)) {
            throw PackageFormatException("invalid package id")
        }
        val name = json.optString("name").trim()
        if (name.isEmpty() || name.length > 64 || name.any { it.code < 0x20 }) {
            throw PackageFormatException("invalid package name")
        }
        val version = json.optString("version")
        if (!versionRegex.matches(version)) {
            throw PackageFormatException("invalid package version")
        }
        val entry = json.optString("entry")
        if (!isSafeRelativePath(entry) || !entry.startsWith("content/") || !entry.endsWith(".html")) {
            throw PackageFormatException("entry must be an HTML file under content/")
        }
        val description = json.optString("description", "").takeIf { it.isNotBlank() } ?: ""
        if (description.length > 280) throw PackageFormatException("description is too long")

        val publisher = json.optJSONObject("publisher")?.let {
            val pid = it.optString("id")
            if (pid.length !in 3..64 || !idRegex.matches(pid)) {
                throw PackageFormatException("invalid publisher.id")
            }
            val pname = it.optString("name", pid).trim()
            if (pname.isEmpty() || pname.length > 64) {
                throw PackageFormatException("invalid publisher.name")
            }
            PublisherIdentity(pid, pname)
        }

        val permissionsJson = json.optJSONArray("permissions") ?: JSONArray()
        if (permissionsJson.length() > 16) throw PackageFormatException("too many permissions")
        val permissions = LinkedHashSet<W2inPermission>()
        for (i in 0 until permissionsJson.length()) {
            val wire = permissionsJson.optString(i, "")
            val permission = W2inPermission.fromWire(wire)
                ?: throw PackageFormatException("unknown permission: $wire")
            if (!permissions.add(permission)) {
                throw PackageFormatException("duplicate permission: $wire")
            }
        }

        val protocolJson = json.optJSONObject("protocol")
            ?: throw PackageFormatException("missing protocol")
        val min = protocolJson.optInt("min", -1)
        val max = protocolJson.optInt("max", -1)
        if (min < 1 || max < min || max > 100) throw PackageFormatException("invalid protocol range")
        if (!ProtocolRange(min, max).supports(W2in.PROTOCOL_VERSION)) {
            throw PackageFormatException("package does not support protocol ${W2in.PROTOCOL_VERSION}")
        }

        val integrityJson = json.optJSONObject("integrity")
            ?: throw PackageFormatException("missing integrity")
        val algorithm = integrityJson.optString("algorithm")
        if (algorithm != "sha256") throw PackageFormatException("unsupported integrity algorithm")
        val filesJson = integrityJson.optJSONObject("files")
            ?: throw PackageFormatException("missing integrity.files")
        val files = LinkedHashMap<String, String>()
        val keys = filesJson.keys()
        while (keys.hasNext()) {
            val path = keys.next()
            if (!isSafeRelativePath(path) || !path.startsWith("content/")) {
                throw PackageFormatException("integrity path must be under content/: $path")
            }
            val hash = filesJson.optString(path)
            if (!Regex("^[0-9a-f]{64}$").matches(hash)) {
                throw PackageFormatException("invalid sha256 for $path")
            }
            files[path] = hash
        }
        if (!files.containsKey(entry)) {
            throw PackageFormatException("entry is not covered by integrity.files")
        }

        return W2inManifest(
            specVersion = specVersion,
            id = id,
            name = name,
            version = version,
            entry = entry,
            description = description,
            publisher = publisher,
            permissions = permissions,
            protocol = ProtocolRange(min, max),
            integrity = IntegrityManifest(algorithm, files),
        )
    }

    fun isSafeRelativePath(path: String): Boolean {
        if (path.isEmpty() || path.length > 180) return false
        if (path.startsWith("/") || path.contains('\\') || path.contains('\u0000')) return false
        if (path.contains(':')) return false
        if (path.endsWith("/")) return false
        return path.split('/').all { it.isNotEmpty() && it != "." && it != ".." }
    }
}
