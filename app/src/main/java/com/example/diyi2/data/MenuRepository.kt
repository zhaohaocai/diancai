package com.example.diyi2.data

import android.content.Context
import com.example.diyi2.model.Category
import com.example.diyi2.model.Ingredient
import com.example.diyi2.model.MenuDish
import org.json.JSONArray
import org.json.JSONObject

/**
 * 菜单只读一次：assets/menu_dishes.json → List<MenuDish>。
 * 解析失败的单条直接跳过，不让一条脏数据把整本菜单拖垮。
 */
class MenuRepository(private val context: Context) {

    fun load(): List<MenuDish> {
        val text = context.assets.open(ASSET).bufferedReader().use { it.readText() }
        return parse(text)
    }

    companion object {
        const val ASSET = "menu_dishes.json"

        fun parse(text: String): List<MenuDish> {
            val root = JSONObject(text)
            val arr = root.optJSONArray("dishes") ?: JSONArray()
            val out = ArrayList<MenuDish>(arr.length())
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                out += parseOne(o) ?: continue
            }
            return out
        }

        private fun parseOne(o: JSONObject): MenuDish? {
            val id = o.optString("id").trim()
            val name = o.optString("name").trim()
            val image = o.optString("image").trim()
            if (id.isBlank() || name.isBlank() || image.isBlank()) return null
            val price = o.optInt("price", -1)
            if (price < 0) return null

            val tags = ArrayList<String>()
            o.optJSONArray("tags")?.let { arr ->
                for (i in 0 until arr.length()) arr.optString(i).takeIf { it.isNotBlank() }?.let { tags += it }
            }

            val ings = ArrayList<Ingredient>()
            o.optJSONArray("ingredients")?.let { arr ->
                for (i in 0 until arr.length()) {
                    val ing = arr.optJSONObject(i) ?: continue
                    val n = ing.optString("name").trim()
                    if (n.isBlank()) continue
                    ings += Ingredient(n, ing.optString("amount").trim())
                }
            }

            val steps = ArrayList<String>()
            o.optJSONArray("steps")?.let { arr ->
                for (i in 0 until arr.length()) {
                    arr.optString(i).takeIf { it.isNotBlank() }?.let { steps += it }
                }
            }

            return MenuDish(
                id = id,
                name = name,
                category = Category.of(o.optString("category")),
                price = price,
                image = image,
                intro = o.optString("intro").trim(),
                tags = tags,
                cookMinutes = o.optInt("cookMinutes", 0),
                ingredients = ings,
                steps = steps
            )
        }
    }
}
