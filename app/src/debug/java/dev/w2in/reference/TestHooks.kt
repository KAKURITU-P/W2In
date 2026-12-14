package dev.w2in.reference

import android.content.Intent
import dev.w2in.core.WebOriginPolicy

/**
 * Debug-only intent hooks. This source set is not part of a release APK.
 *
 * The hooks exist so automated verification can drive a package without
 * bypassing the runtime's permission checks in production.
 */
internal object TestHooks {

    fun onCreate(activity: MainActivity, intent: Intent?) {
        if (intent?.getBooleanExtra("storage_test", false) == true) {
            runStorageTest(activity)
        }
        if (intent?.getBooleanExtra("grant_all", false) != true) return
        val pkg = activity.store.active()
            ?: activity.store.findById("dev.w2in.sample")
            ?: return
        val editor = activity.prefs.edit().putBoolean(activity.consentKey(pkg), true)
        for (request in pkg.manifest.permissionRequests) {
            editor.putBoolean(activity.permissionKey(pkg, request.permission), true)
        }
        activity.keyFingerprint(pkg)?.let { editor.putString(activity.keyPinKey(pkg), it) }
        editor.apply()
        activity.appendLog(
            "warn",
            "test mode: granted all requested permissions to ${pkg.identity.id}",
        )
    }

    private fun runStorageTest(activity: MainActivity) {
        val id = "dev.w2in.storage-test"
        val keyA = "a".repeat(64)
        val keyB = "b".repeat(64)
        val storageA = PrefsPackageStorage(activity, id, keyA)
        val storageB = PrefsPackageStorage(activity, id, keyB)
        storageA.remove("probe")
        storageB.remove("probe")
        storageA.put("probe", "from-a")
        val isolated = storageB.get("probe") == null
        val originA = WebOriginPolicy.packageHost(id, keyA)
        val originB = WebOriginPolicy.packageHost(id, keyB)
        val originIsolated = originA != originB
        activity.appendLog(
            if (isolated && originIsolated) "info" else "error",
            "storage/origin isolation test: ${if (isolated && originIsolated) "PASSED" else "FAILED"} " +
                "(native=${isolated}, origin=${originIsolated})",
        )
        storageA.remove("probe")
        storageB.remove("probe")
    }

    fun onPageReady(activity: MainActivity) {
        val intent = activity.intent ?: return
        if (intent.getBooleanExtra("selftest", false)) {
            runScript(
                activity,
                "self-test",
                "(function(){if(window.runW2inSelfTest){window.runW2inSelfTest();}else{" +
                    "W2INNative.log('self-test function is not present');}})()",
            )
        }
        if (intent.getBooleanExtra("disconnect_test", false)) {
            runScript(
                activity,
                "disconnect cleanup test",
                "(function(){if(window.runW2inDisconnectTest){window.runW2inDisconnectTest();}else{" +
                    "W2INNative.log('disconnect test function is not present');}})()",
            )
        }
        val script = intent.getStringExtra("eval_js")?.takeIf { it.isNotBlank() }?.take(4096)
        if (script != null) {
            activity.appendLog("warn", "debug eval requested (${script.length} chars)")
            activity.window.decorView.postDelayed(
                { activity.webRuntime?.evaluate(script) },
                1200,
            )
        }
    }

    private fun runScript(activity: MainActivity, label: String, script: String) {
        fun attempt() {
            val runtime = activity.webRuntime
            if (runtime == null || activity.session?.isWebReady() != true) {
                activity.appendLog("warn", "$label waiting for web client")
                activity.window.decorView.postDelayed({ attempt() }, 500)
                return
            }
            activity.appendLog("info", "running $label")
            runtime.evaluate(script)
        }
        activity.window.decorView.postDelayed({ attempt() }, 1200)
    }
}
