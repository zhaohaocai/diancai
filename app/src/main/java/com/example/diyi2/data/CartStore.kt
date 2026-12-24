package com.example.diyi2.data

import android.content.Context
import org.json.JSONObject

/**
 * 购物单落盘：菜品份数 + 食材勾选状态。
 * 切后台、杀进程都还在。
 */
class CartStore(context: Context) {

    private val sp = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun loadCart(): Map<String, Int> {
        val raw = sp.getString(KEY_CART, null) ?: return emptyMap()
        return runCatching {
            val o = JSONObject(raw)
            val out = LinkedHashMap<String, Int>()
            o.keys().forEach { id ->
                val qty = o.optInt(id, 0)
                if (qty > 0) out[id] = qty
            }
            out
        }.getOrDefault(emptyMap())
    }

    fun saveCart(items: Map<String, Int>) {
        val o = JSONObject()
        items.forEach { (id, qty) -> o.put(id, qty) }
        sp.edit().putString(KEY_CART, o.toString()).apply()
    }

    fun loadBought(): Set<String> = sp.getStringSet(KEY_BOUGHT, emptySet())?.toSet() ?: emptySet()

    fun saveBought(names: Set<String>) {
        sp.edit().putStringSet(KEY_BOUGHT, names).apply()
    }

    private companion object {
        const val PREFS = "cart_v2"
        const val KEY_CART = "qty"
        const val KEY_BOUGHT = "bought"
    }
}
