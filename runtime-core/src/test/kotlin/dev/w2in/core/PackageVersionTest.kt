package dev.w2in.core

import org.junit.Assert.assertEquals
import org.junit.Test

class PackageVersionTest {
    @Test
    fun comparesSemVerNotLexicographically() {
        assertEquals(PackageUpdateKind.UPGRADE, PackageVersion.classify("1.9.0", "a", "1.10.0", "b"))
        assertEquals(PackageUpdateKind.DOWNGRADE, PackageVersion.classify("2.0.0", "a", "1.99.0", "b"))
        assertEquals(PackageUpdateKind.UPGRADE, PackageVersion.classify("1.0.0-beta", "a", "1.0.0", "b"))
        assertEquals(PackageUpdateKind.DOWNGRADE, PackageVersion.classify("1.0.0", "a", "1.0.0-rc.1", "b"))
    }

    @Test
    fun distinguishesSameVersionHashesAndNewInstall() {
        assertEquals(PackageUpdateKind.NEW_INSTALL, PackageVersion.classify(null, null, "1.0.0", "a"))
        assertEquals(
            PackageUpdateKind.SAME_VERSION_SAME_HASH,
            PackageVersion.classify("1.0.0", "a", "1.0.0", "a"),
        )
        assertEquals(
            PackageUpdateKind.SAME_VERSION_DIFFERENT_HASH,
            PackageVersion.classify("1.0.0", "a", "1.0.0", "b"),
        )
    }

    @Test
    fun classifiesTrustChanges() {
        assertEquals(PackageTrustRelation.SAME_SIGNER, PackageVersion.trustRelation("a", "a"))
        assertEquals(PackageTrustRelation.SIGNER_CHANGED, PackageVersion.trustRelation("a", "b"))
        assertEquals(PackageTrustRelation.SIGNATURE_REMOVED, PackageVersion.trustRelation("a", null))
        assertEquals(PackageTrustRelation.SIGNATURE_ADDED, PackageVersion.trustRelation(null, "b"))
        assertEquals(PackageTrustRelation.UNSIGNED_TO_UNSIGNED, PackageVersion.trustRelation(null, null))
    }
}
