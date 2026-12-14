package dev.w2in.reference

import dev.w2in.core.PackageFormatException
import dev.w2in.core.PackageTrustRelation
import dev.w2in.core.PackageUpdateKind
import dev.w2in.core.PackageUpdateMode
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.util.Properties

class PackageStoreTest {

    private class MapPreferences : PackagePreferences {
        val values = LinkedHashMap<String, String>()
        override fun getString(key: String): String? = values[key]
        override fun put(values: Map<String, String>, remove: Set<String>) {
            remove.forEach { this.values.remove(it) }
            this.values.putAll(values)
        }
    }

    private lateinit var root: File
    private lateinit var prefs: MapPreferences
    private lateinit var store: PackageStore

    @Before
    fun setUp() {
        root = Files.createTempDirectory("w2in-store").toFile()
        prefs = MapPreferences()
        store = PackageStore(root, prefs)
    }

    @After
    fun tearDown() {
        root.deleteRecursively()
    }

    private fun installNew(bytes: ByteArray): PackageStore.Installed =
        store.commit(store.prepare(bytes, "test", newInstall = true))

    private fun update(
        bytes: ByteArray,
        target: PackageStore.Installed,
    ): PackageStore.Installed =
        store.commit(store.prepare(bytes, "test", targetInstallId = target.installId))

    private fun currentKey(pkg: PackageStore.Installed): String =
        "current:${pkg.identity.id}:" +
            (pkg.identity.signerKeySha256 ?: "unsigned:${pkg.installId}")

    @Test
    fun newInstallIsVisibleAndCurrent() {
        val pkg = installNew(TestPackages.unsigned())
        assertEquals(1, store.list().size)
        assertEquals(pkg.directory.absolutePath, store.list().single().directory.absolutePath)
        assertEquals(pkg.directory.absolutePath, store.active()?.directory?.absolutePath)
        assertTrue(pkg.installId.isNotBlank())
    }

    @Test
    fun updateKeepsInstallIdAndCurrentVersion() {
        val v1 = installNew(TestPackages.unsigned(version = "1.0.0"))
        val prepared = store.prepare(
            TestPackages.unsigned(version = "1.1.0"),
            "test",
            v1.installId,
        )
        assertEquals(PackageUpdateMode.UPDATE, prepared.assessment.mode)
        assertTrue(prepared.assessment.keepsInstallId)
        assertTrue(prepared.assessment.keepsStorageNamespace)
        assertEquals(v1.installId, prepared.plannedInstallId)

        val v2 = store.commit(prepared)
        assertEquals(v1.installId, v2.installId)
        assertEquals("1.1.0", store.list().single().identity.version)
        assertEquals(2, store.listAll().size)
        assertTrue(store.isCurrent(v2))
        assertFalse(store.isCurrent(v1))
        assertEquals(
            PrefsPackageStorage.namespace(v1.identity.id, null, v1.installId),
            PrefsPackageStorage.namespace(v2.identity.id, null, v2.installId),
        )
    }

    @Test
    fun downgradeSurvivesSwitchingToAnotherInput() {
        val vn2 = installNew(TestPackages.unsigned(id = "dev.w2in.vn", version = "2.0.0"))
        val vn1 = update(TestPackages.unsigned(id = "dev.w2in.vn", version = "1.9.0"), vn2)
        val fx = installNew(TestPackages.unsigned(id = "dev.w2in.fx", version = "1.0.0"))
        store.select(fx)

        val vn = store.list().first { it.identity.id == "dev.w2in.vn" }
        assertEquals("1.9.0", vn.identity.version)
        assertEquals(vn1.directory.absolutePath, vn.directory.absolutePath)
    }

    @Test
    fun deletingCurrentDirectoryDoesNotPromoteRetainedVersion() {
        val v1 = installNew(TestPackages.unsigned(version = "1.0.0"))
        val v2 = update(TestPackages.unsigned(version = "1.1.0"), v1)
        v2.directory.deleteRecursively()

        assertTrue(store.list().isEmpty())
        assertEquals(
            listOf(v1.directory.absolutePath),
            store.retainedVersions().map { it.directory.absolutePath },
        )
    }

    @Test
    fun sameHashReimportDoesNotSwitchToRetainedVersion() {
        val bytes1 = TestPackages.unsigned(version = "1.0.0")
        val v1 = installNew(bytes1)
        val v2 = update(TestPackages.unsigned(version = "1.1.0"), v1)

        val prepared = store.prepare(bytes1, "test", v2.installId)
        assertEquals(PackageUpdateMode.DOWNGRADE, prepared.assessment.mode)
        assertThrows(PackageStore.AlreadyInstalled::class.java) { store.commit(prepared) }

        assertEquals(v2.directory.absolutePath, store.list().single().directory.absolutePath)
        assertEquals(2, store.listAll().size)
    }

    @Test
    fun sameHashReimportOfCurrentIsANoOp() {
        val bytes = TestPackages.unsigned()
        val v1 = installNew(bytes)
        val result = store.commit(store.prepare(bytes, "test", v1.installId))
        assertEquals(v1.directory.absolutePath, result.directory.absolutePath)
        assertEquals(1, store.listAll().size)
    }

    @Test
    fun unsignedInstallIdsAreIsolated() {
        val bytes = TestPackages.unsigned()
        val a = installNew(bytes)
        val b = installNew(bytes)

        assertNotEquals(a.installId, b.installId)
        assertEquals(2, store.list().size)
        assertNotEquals(
            PrefsPackageStorage.namespace(a.identity.id, null, a.installId),
            PrefsPackageStorage.namespace(b.identity.id, null, b.installId),
        )
    }

    @Test
    fun failedCommitKeepsOldVersion() {
        val v1 = installNew(TestPackages.unsigned(version = "1.0.0"))
        val prepared = store.prepare(
            TestPackages.unsigned(version = "1.1.0"),
            "test",
            v1.installId,
        )
        File(prepared.next.directory, "index.html").delete()

        assertThrows(Exception::class.java) { store.commit(prepared) }

        assertEquals(v1.directory.absolutePath, store.list().single().directory.absolutePath)
        assertEquals(v1.directory.absolutePath, store.active()?.directory?.absolutePath)
        assertEquals(1, store.listAll().size)
        assertFalse(prepared.stagingDirectory.exists())
    }

    @Test
    fun commitRejectsTamperedStagedContent() {
        val v1 = installNew(TestPackages.unsigned(version = "1.0.0"))
        val prepared = store.prepare(
            TestPackages.unsigned(version = "1.1.0"),
            "test",
            v1.installId,
        )
        // Metadata still describes the approved package; the actual bytes differ.
        File(prepared.next.directory, "index.html").writeText("<html>tampered</html>")

        assertThrows(IOException::class.java) { store.commit(prepared) }

        assertEquals(v1.directory.absolutePath, store.list().single().directory.absolutePath)
        assertEquals(1, store.listAll().size)
    }

    @Test
    fun commitRejectsTamperedStagedManifest() {
        val prepared = store.prepare(TestPackages.unsigned())
        val manifest = File(File(prepared.next.directory, ".w2in"), "manifest.json")
        manifest.writeText(manifest.readText().replace("Test Input", "Other Input"))

        assertThrows(IOException::class.java) { store.commit(prepared) }

        assertTrue(store.listAll().isEmpty())
    }

    @Test
    fun commitRejectsUnexpectedStagedFile() {
        val prepared = store.prepare(TestPackages.unsigned())
        File(prepared.next.directory, "extra.js").writeText("extra")

        assertThrows(IOException::class.java) { store.commit(prepared) }

        assertTrue(store.listAll().isEmpty())
    }

    @Test
    fun cancelDiscardsStagingWithoutChangingState() {
        val v1 = installNew(TestPackages.unsigned(version = "1.0.0"))
        val prepared = store.prepare(
            TestPackages.unsigned(version = "1.1.0"),
            "test",
            v1.installId,
        )
        assertTrue(prepared.stagingDirectory.exists())

        store.discard(prepared)

        assertFalse(prepared.stagingDirectory.exists())
        assertEquals(1, store.listAll().size)
        assertEquals(v1.directory.absolutePath, store.list().single().directory.absolutePath)
        assertEquals(v1.directory.absolutePath, store.active()?.directory?.absolutePath)
    }

    @Test
    fun rollbackIsExplicit() {
        val v1 = installNew(TestPackages.unsigned(version = "1.0.0"))
        val v2 = update(TestPackages.unsigned(version = "1.1.0"), v1)

        store.rollback(v1)

        assertEquals(v1.directory.absolutePath, store.list().single().directory.absolutePath)
        assertEquals(v1.directory.absolutePath, store.active()?.directory?.absolutePath)
        assertFalse(store.isCurrent(v2))
    }

    @Test
    fun retainedVersionCanBeDeletedWithoutTouchingCurrent() {
        val v1 = installNew(TestPackages.unsigned(version = "1.0.0"))
        val v2 = update(TestPackages.unsigned(version = "1.1.0"), v1)

        store.deleteVersion(v1)

        assertEquals(1, store.listAll().size)
        assertEquals(v2.directory.absolutePath, store.list().single().directory.absolutePath)
        assertThrows(IllegalArgumentException::class.java) { store.deleteVersion(v2) }
    }

    @Test
    fun uninstallRemovesEveryVersionAndReferences() {
        val v1 = installNew(TestPackages.unsigned(version = "1.0.0"))
        update(TestPackages.unsigned(version = "1.1.0"), v1)

        val removed = store.uninstall(store.list().single())

        assertEquals(2, removed)
        assertTrue(store.listAll().isEmpty())
        assertTrue(store.list().isEmpty())
        assertNull(store.active())
        assertTrue(prefs.values.keys.none { it.startsWith("current:") })
    }

    @Test
    fun recoveryRollsBackInterruptedSwitch() {
        val v1 = installNew(TestPackages.unsigned())
        val orphan = File(File(root, v1.identity.id), "orphan").apply { mkdirs() }
        File(orphan, "index.html").writeText("<html></html>")
        writeJournal(currentKey(v1), orphan)

        val result = store.recover()

        assertEquals(listOf(orphan.absolutePath), result.rolledBack)
        assertFalse(orphan.exists())
        assertEquals(v1.directory.absolutePath, store.list().single().directory.absolutePath)
    }

    @Test
    fun recoveryCompletesSwitchAfterReferenceWasWritten() {
        val v1 = installNew(TestPackages.unsigned(version = "1.0.0"))
        val v2 = update(TestPackages.unsigned(version = "1.1.0"), v1)
        // Simulate a crash after the reference switch but before the journal cleanup.
        prefs.put(mapOf(currentKey(v1) to v2.directory.absolutePath, "active" to v1.directory.absolutePath))
        writeJournal(
            currentKey(v1),
            v2.directory,
            manifestSha256 = v2.identity.manifestSha256,
            oldPath = v1.directory.absolutePath,
        )

        val result = store.recover()

        assertEquals(listOf(v2.directory.absolutePath), result.completed)
        assertEquals(v2.directory.absolutePath, prefs.values["active"])
        assertEquals(v2.directory.absolutePath, prefs.values[currentKey(v1)])
        assertTrue(v2.directory.exists())
    }

    @Test
    fun recoveryRollsBackCompletedButUnreadableVersion() {
        val v1 = installNew(TestPackages.unsigned())
        val orphan = File(File(root, v1.identity.id), "orphan").apply { mkdirs() }
        prefs.put(
            mapOf(
                currentKey(v1) to orphan.absolutePath,
                "active" to orphan.absolutePath,
            ),
        )
        writeJournal(
            currentKey(v1),
            orphan,
            manifestSha256 = "deadbeef",
            oldPath = v1.directory.absolutePath,
        )

        val result = store.recover()

        assertEquals(listOf(orphan.absolutePath), result.rolledBack)
        assertEquals(v1.directory.absolutePath, prefs.values[currentKey(v1)])
        assertEquals(v1.directory.absolutePath, prefs.values["active"])
        assertFalse(orphan.exists())
    }

    private fun writeJournal(
        currentKey: String,
        newPath: File,
        manifestSha256: String = "",
        oldPath: String = "",
    ) {
        val pending = File(root, ".pending").apply { mkdirs() }
        val journal = File(pending, "test.properties")
        Properties().apply {
            setProperty("currentKey", currentKey)
            setProperty("newPath", newPath.absolutePath)
            setProperty("oldPath", oldPath)
            setProperty("manifestSha256", manifestSha256)
            setProperty("activate", "true")
        }.store(journal.outputStream(), null)
    }

    @Test
    fun sameSignerUpdateKeepsTrust() {
        val key = TestPackages.keyPair()
        val v1 = installNew(TestPackages.signed(key, version = "1.0.0"))
        val prepared = store.prepare(TestPackages.signed(key, version = "1.1.0"))
        assertEquals(PackageTrustRelation.SAME_SIGNER, prepared.assessment.trust)
        assertTrue(prepared.assessment.inheritsApprovals)
        assertEquals(v1.installId, prepared.plannedInstallId)

        val v2 = store.commit(prepared)
        assertEquals(v1.identity.signerKeySha256, v2.identity.signerKeySha256)
        assertEquals(1, store.list().size)
        assertEquals(
            PrefsPackageStorage.namespace(
                v1.identity.id, v1.identity.signerKeySha256, v1.installId,
            ),
            PrefsPackageStorage.namespace(
                v2.identity.id, v2.identity.signerKeySha256, v2.installId,
            ),
        )
    }

    @Test
    fun signerChangeDoesNotInheritIdentity() {
        val key1 = TestPackages.keyPair()
        val key2 = TestPackages.keyPair()
        val v1 = installNew(TestPackages.signed(key1, version = "1.0.0"))
        val prepared = store.prepare(TestPackages.signed(key2, version = "1.1.0"))

        assertEquals(PackageUpdateMode.TRUST_CHANGE, prepared.assessment.mode)
        assertEquals(PackageTrustRelation.SIGNER_CHANGED, prepared.assessment.trust)
        assertFalse(prepared.assessment.inheritsApprovals)
        assertTrue(prepared.assessment.requiresDataMigrationDecision)

        val v2 = store.commit(prepared)
        assertNotEquals(v1.identity.signerKeySha256, v2.identity.signerKeySha256)
        assertEquals(2, store.list().size)
        // The old identity keeps its own current version.
        val old = store.list().first { it.identity.signerKeySha256 == v1.identity.signerKeySha256 }
        assertEquals(v1.directory.absolutePath, old.directory.absolutePath)
        assertNotEquals(
            PrefsPackageStorage.namespace(v1.identity.id, v1.identity.signerKeySha256, v1.installId),
            PrefsPackageStorage.namespace(v2.identity.id, v2.identity.signerKeySha256, v2.installId),
        )
    }

    @Test
    fun unsignedToSignedIsATrustChange() {
        installNew(TestPackages.unsigned(version = "1.0.0"))
        val prepared = store.prepare(TestPackages.signed(TestPackages.keyPair(), version = "1.1.0"))
        assertEquals(PackageTrustRelation.SIGNATURE_ADDED, prepared.assessment.trust)
        assertEquals(PackageUpdateMode.TRUST_CHANGE, prepared.assessment.mode)
        assertTrue(prepared.assessment.requiresDataMigrationDecision)
    }

    @Test
    fun signatureRemovalIsATrustChange() {
        installNew(TestPackages.signed(TestPackages.keyPair(), version = "1.0.0"))
        val prepared = store.prepare(TestPackages.unsigned(version = "1.1.0"))
        assertEquals(PackageTrustRelation.SIGNATURE_REMOVED, prepared.assessment.trust)
        assertEquals(PackageUpdateMode.TRUST_CHANGE, prepared.assessment.mode)
    }

    @Test
    fun invalidSignatureIsRejectedBeforeClassification() {
        assertThrows(PackageFormatException::class.java) {
            store.prepare(
                TestPackages.signed(TestPackages.keyPair(), corruptSignature = true),
            )
        }
        assertTrue(store.listAll().isEmpty())
    }

    @Test
    fun integrityMismatchIsRejected() {
        assertThrows(PackageFormatException::class.java) {
            store.prepare(TestPackages.unsigned(tamperContent = true))
        }
        assertTrue(store.listAll().isEmpty())
    }

    @Test
    fun legacyMultipleVersionsFollowActiveAndKeepOthersRetained() {
        val v1 = installNew(TestPackages.unsigned(version = "1.0.0"))
        val v2 = update(TestPackages.unsigned(version = "1.1.0"), v1)
        // Simulate an old Box that had no per-identity current reference.
        prefs.put(emptyMap(), setOf(currentKey(v1)))
        prefs.put(mapOf("active" to v1.directory.absolutePath))

        val visible = store.list().single()

        assertEquals(v1.directory.absolutePath, visible.directory.absolutePath)
        assertEquals(v1.directory.absolutePath, prefs.values[currentKey(v1)])
        assertEquals(
            listOf(v2.directory.absolutePath),
            store.retainedVersions().map { it.directory.absolutePath },
        )
    }

    @Test
    fun legacyInvalidVersionIsManageableAndNotComparedLexicographically() {
        val v1 = installNew(TestPackages.unsigned(version = "1.0.0"))
        val manifestFile = File(File(v1.directory, ".w2in"), "manifest.json")
        manifestFile.writeText(
            JSONObject(manifestFile.readText()).put("version", "01.0.0").toString(),
        )

        val legacy = store.list().single()
        assertEquals("01.0.0", legacy.identity.version)

        val prepared = store.prepare(
            TestPackages.unsigned(version = "0.9.0"),
            targetInstallId = legacy.installId,
        )
        assertEquals(PackageUpdateKind.INVALID_VERSION, prepared.assessment.versionKind)
        assertEquals(PackageUpdateMode.REINSTALL, prepared.assessment.mode)
    }

    @Test
    fun ambiguousUnsignedTargetsRequireSelection() {
        val first = installNew(TestPackages.unsigned())
        val second = installNew(TestPackages.unsigned())
        val error = assertThrows(PackageStore.AmbiguousTarget::class.java) {
            store.prepare(TestPackages.unsigned(version = "1.1.0"))
        }
        assertEquals(
            setOf(first.installId, second.installId),
            error.candidates.map { it.installId }.toSet(),
        )
    }
}
