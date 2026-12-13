package dev.w2in.reference

import android.content.Context
import dev.w2in.core.PackageStorage
import dev.w2in.core.W2in
import java.nio.charset.StandardCharsets

/**
 * パッケージ ID 単位の永続ストレージ。バージョン更新後もプリセットを維持する。
 * 値は JSON 文字列としてそのまま保存する（Runtime は中身を解釈しない）。
 */
class PrefsPackageStorage(context: Context, packageId: String) : PackageStorage {

    private val prefs = context.getSharedPreferences(
        "w2in_storage_" + packageId.replace(Regex("[^a-z0-9._-]"), "_"),
        Context.MODE_PRIVATE,
    )
    private val lock = Any()
    private val cache = LinkedHashMap<String, String>()

    init {
        for ((key, value) in prefs.all) {
            if (value is String) cache[key] = value
        }
    }

    override fun get(key: String): String? = synchronized(lock) { cache[key] }

    override fun put(key: String, value: String): Boolean = synchronized(lock) {
        val valueBytes = value.toByteArray(StandardCharsets.UTF_8).size
        if (valueBytes > W2in.MAX_STORAGE_VALUE) return false
        val total = cache.entries
            .filter { it.key != key }
            .sumOf { it.value.toByteArray(StandardCharsets.UTF_8).size } + valueBytes
        if (total > W2in.MAX_STORAGE_TOTAL) return false
        cache[key] = value
        prefs.edit().putString(key, value).apply()
        true
    }

    override fun remove(key: String) {
        synchronized(lock) {
            cache.remove(key)
            prefs.edit().remove(key).apply()
        }
    }

    override fun snapshot(): Map<String, String> = synchronized(lock) { cache.toMap() }
}
