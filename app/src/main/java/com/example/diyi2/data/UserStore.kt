package com.example.diyi2.data

import android.content.Context
import com.example.diyi2.domain.HistoryEntry
import org.json.JSONArray
import org.json.JSONObject

/**
 * 用户侧持久化：喜欢、黑名单、浏览历史。
 * 与购物单分开存，清空购物单不影响这些。
 */
class UserStore(context: Context) {

    private val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadLiked(): Set<String> = sp.getStringSet(KEY_LIKED, emptySet())?.toSet() ?: emptySet()

    fun saveLiked(ids: Set<String>) {
        sp.edit().putStringSet(KEY_LIKED, ids).apply()
    }

    fun loadBlacklist(): Set<String> =
        sp.getStringSet(KEY_BLACKLIST, emptySet())?.toSet() ?: emptySet()

    fun saveBlacklist(ids: Set<String>) {
        sp.edit().putStringSet(KEY_BLACKLIST, ids).apply()
    }

    fun loadHistory(): List<HistoryEntry> {
        val raw = sp.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val out = ArrayList<HistoryEntry>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val id = o.optString("id").trim()
                val time = o.optLong("time", 0L)
                if (id.isNotEmpty() && time > 0) out.add(HistoryEntry(id, time))
            }
            out
        }.getOrDefault(emptyList())
    }

    fun saveHistory(list: List<HistoryEntry>) {
        val arr = JSONArray()
        list.forEach { entry ->
            arr.put(JSONObject().put("id", entry.id).put("time", entry.time))
        }
        sp.edit().putString(KEY_HISTORY, arr.toString()).apply()
    }

    /** 首次打开时间：没记过就记下现在，之后原样返回。用来算「陪伴天数」。 */
    fun loadOrInitFirstLaunch(): Long {
        val saved = sp.getLong(KEY_FIRST_LAUNCH, 0L)
        if (saved > 0) return saved
        val now = System.currentTimeMillis()
        sp.edit().putLong(KEY_FIRST_LAUNCH, now).apply()
        return now
    }

    private companion object {
        const val PREFS = "user_v2"
        const val KEY_LIKED = "liked"
        const val KEY_BLACKLIST = "blacklist"
        const val KEY_HISTORY = "history"
        const val KEY_FIRST_LAUNCH = "first_launch"
    }
}
