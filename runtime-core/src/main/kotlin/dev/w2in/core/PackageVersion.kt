package dev.w2in.core

/** SemVer comparison and update classification shared by runtimes. */
data class SemVer(
    val major: Int,
    val minor: Int,
    val patch: Int,
    val preRelease: List<String> = emptyList(),
) : Comparable<SemVer> {
    override fun compareTo(other: SemVer): Int {
        compareValues(major, other.major).let { if (it != 0) return it }
        compareValues(minor, other.minor).let { if (it != 0) return it }
        compareValues(patch, other.patch).let { if (it != 0) return it }
        if (preRelease.isEmpty() && other.preRelease.isNotEmpty()) return 1
        if (preRelease.isNotEmpty() && other.preRelease.isEmpty()) return -1
        val count = minOf(preRelease.size, other.preRelease.size)
        for (i in 0 until count) {
            val a = preRelease[i]
            val b = other.preRelease[i]
            val aNum = a.toIntOrNull()
            val bNum = b.toIntOrNull()
            val result = when {
                aNum != null && bNum != null -> aNum.compareTo(bNum)
                aNum != null -> -1
                bNum != null -> 1
                else -> a.compareTo(b)
            }
            if (result != 0) return result
        }
        return preRelease.size.compareTo(other.preRelease.size)
    }
}

enum class PackageUpdateKind {
    NEW_INSTALL,
    SAME_VERSION_SAME_HASH,
    SAME_VERSION_DIFFERENT_HASH,
    UPGRADE,
    DOWNGRADE,
}

enum class PackageTrustRelation {
    SAME_SIGNER,
    SIGNER_CHANGED,
    SIGNATURE_REMOVED,
    SIGNATURE_ADDED,
    UNSIGNED_TO_UNSIGNED,
}

object PackageVersion {
    private val pattern = Regex(
        "^([0-9]+)\\.([0-9]+)\\.([0-9]+)(?:-([0-9A-Za-z.-]+))?(?:\\+[0-9A-Za-z.-]+)?$",
    )

    fun parse(value: String): SemVer? {
        val match = pattern.matchEntire(value.trim()) ?: return null
        val major = match.groupValues[1].toIntOrNull() ?: return null
        val minor = match.groupValues[2].toIntOrNull() ?: return null
        val patch = match.groupValues[3].toIntOrNull() ?: return null
        val pre = match.groupValues[4].takeIf { it.isNotEmpty() }
            ?.split('.') ?: emptyList()
        if (pre.any { it.isEmpty() }) return null
        return SemVer(major, minor, patch, pre)
    }

    fun classify(
        currentVersion: String?,
        currentHash: String?,
        nextVersion: String,
        nextHash: String,
    ): PackageUpdateKind {
        if (currentVersion == null) return PackageUpdateKind.NEW_INSTALL
        if (currentVersion == nextVersion) {
            return if (currentHash == nextHash) {
                PackageUpdateKind.SAME_VERSION_SAME_HASH
            } else {
                PackageUpdateKind.SAME_VERSION_DIFFERENT_HASH
            }
        }
        val current = parse(currentVersion)
        val next = parse(nextVersion)
        if (current == null || next == null) {
            return if (nextVersion > currentVersion) {
                PackageUpdateKind.UPGRADE
            } else {
                PackageUpdateKind.DOWNGRADE
            }
        }
        return if (next > current) PackageUpdateKind.UPGRADE else PackageUpdateKind.DOWNGRADE
    }

    fun trustRelation(currentSigner: String?, nextSigner: String?): PackageTrustRelation =
        when {
            currentSigner == nextSigner && currentSigner == null -> PackageTrustRelation.UNSIGNED_TO_UNSIGNED
            currentSigner == nextSigner -> PackageTrustRelation.SAME_SIGNER
            currentSigner == null -> PackageTrustRelation.SIGNATURE_ADDED
            nextSigner == null -> PackageTrustRelation.SIGNATURE_REMOVED
            else -> PackageTrustRelation.SIGNER_CHANGED
        }
}
