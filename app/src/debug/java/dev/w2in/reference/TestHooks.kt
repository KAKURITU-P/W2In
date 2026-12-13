package dev.w2in.reference

import android.content.Intent

/** Debug-only intent hooks. This source set is not part of a release APK. */
internal object TestHooks {
    fun request(intent: Intent?): TestRequest? {
        if (intent == null) return null
        val grantAll = intent.getBooleanExtra("grant_all", false)
        val selfTest = intent.getBooleanExtra("selftest", false)
        val disconnectTest = intent.getBooleanExtra("disconnect_test", false)
        if (!grantAll && !selfTest && !disconnectTest) return null
        return TestRequest(grantAll, selfTest, disconnectTest)
    }
}
