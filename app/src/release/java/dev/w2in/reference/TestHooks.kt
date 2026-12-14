package dev.w2in.reference

import android.content.Intent

/** Release builds have no test intent hooks. */
internal object TestHooks {
    fun onCreate(activity: MainActivity, intent: Intent?) = Unit
    fun onPageReady(activity: MainActivity) = Unit
}
