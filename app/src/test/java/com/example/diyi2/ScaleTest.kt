package com.example.diyi2

import com.example.diyi2.data.MenuRepository
import com.example.diyi2.domain.CartMath
import com.example.diyi2.domain.UserLists
import com.example.diyi2.model.Category
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 扩容对照：500 道合成数据走真实解析、过滤、相似度、食材合并链路。
 * 时间只打印不硬断言（CI 抖动会误报），正确性必须全过。
 */
class ScaleTest {

    private fun buildMenuJson(count: Int): String {
        val arr = JSONArray()
        val categories = listOf("STAPLE", "PROTEIN", "VEG", "SOUP")
        val tagPool = listOf("清淡", "酸甜", "下饭", "辣", "快手")
        for (i in 0 until count) {
            val o = JSONObject()
            o.put("id", "d%03d".format(i))
            o.put("name", "合成菜$i")
            o.put("category", categories[i % categories.size])
            o.put("price", 8 + i % 60)
            o.put("image", "dishes/d%03d.jpg".format(i))
            o.put("intro", "扩容测试用")
            o.put(
                "tags",
                JSONArray().put(tagPool[i % tagPool.size]).put(tagPool[(i + 1) % tagPool.size])
            )
            o.put("cookMinutes", 10 + i % 40)
            o.put(
                "ingredients",
                JSONArray().put(
                    JSONObject().put("name", "食材${i % 80}").put("amount", "${100 + i % 400}g")
                )
            )
            o.put("steps", JSONArray().put("切配").put("下锅"))
            arr.put(o)
        }
        return JSONObject().put("dishes", arr).toString()
    }

    @Test
    fun 五百道合成数据_全链路正确且耗时量级合理() {
        val count = 500
        val json = buildMenuJson(count)

        val t0 = System.nanoTime()
        val dishes = MenuRepository.parse(json)
        val parseMs = (System.nanoTime() - t0) / 1_000_000
        assertEquals(count, dishes.size)

        val t1 = System.nanoTime()
        val protein = dishes.filter { it.category == Category.PROTEIN }
        val filterMs = (System.nanoTime() - t1) / 1_000_000
        assertEquals(count / 4, protein.size)

        val t2 = System.nanoTime()
        val similar = UserLists.similarDishes(dishes.first().id, dishes, emptySet())
        val similarMs = (System.nanoTime() - t2) / 1_000_000
        assertTrue(similar.size in 1..12)

        val t3 = System.nanoTime()
        val merged = CartMath.mergeIngredients(dishes.associate { it.id to 1 }, dishes.associateBy { it.id })
        val mergeMs = (System.nanoTime() - t3) / 1_000_000
        assertTrue(merged.isNotEmpty())

        println("500 道合成数据耗时：解析 ${parseMs}ms / 过滤 ${filterMs}ms / 相似 ${similarMs}ms / 食材合并 ${mergeMs}ms")
    }
}
