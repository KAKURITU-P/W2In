package dev.w2in.reference

import android.content.Intent

/** Release builds have no test intent hooks. */
internal object TestHooks {
    fun request(intent: Intent?): TestRequest? = null
}
