package com.example.diyi2

import com.example.diyi2.domain.UserLists
import com.example.diyi2.model.Category
import com.example.diyi2.model.MenuDish
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UserListsTest {

    private fun dish(
        id: String,
        name: String,
        category: Category = Category.PROTEIN,
        tags: List<String> = emptyList()
    ): MenuDish = MenuDish(
        id = id,
        name = name,
        category = category,
        price = 10,
        image = "dishes/$id.jpg",
        intro = "",
        tags = tags,
        cookMinutes = 10,
        ingredients = emptyList(),
        steps = emptyList()
    )

    private val target = dish("t", "糖醋里脊", Category.PROTEIN, listOf("酸甜", "下饭"))
    private val sameCatTags = dish("a", "宫保鸡丁", Category.PROTEIN, listOf("下饭", "辣"))
    private val sameCatNoTags = dish("b", "红烧肉", Category.PROTEIN, listOf("软糯"))
    private val diffCatOneTag = dish("c", "番茄炒蛋", Category.VEG, listOf("酸甜"))
    private val diffCatNoTag = dish("d", "冬瓜汤", Category.SOUP, listOf("清淡"))
    private val blocked = dish("e", "黑名单菜", Category.PROTEIN, listOf("酸甜", "下饭"))

    @Test
    fun 相似度按分数降序_同分类同标签排最前() {
        val dishes = listOf(target, diffCatNoTag, sameCatNoTags, diffCatOneTag, sameCatTags)
        val result = UserLists.similarDishes(target.id, dishes, emptySet())
        assertEquals(listOf("宫保鸡丁", "红烧肉", "番茄炒蛋"), result.map { it.name })
        // 冬瓜汤与目标零分，不进列表
        assertTrue(result.none { it.id == "d" })
    }

    @Test
    fun 排除自身与黑名单() {
        val dishes = listOf(target, blocked, sameCatTags)
        val result = UserLists.similarDishes(target.id, dishes, setOf("e"))
        assertEquals(listOf("a"), result.map { it.id })
    }

    @Test
    fun 上限十二道() {
        val many = listOf(target) + (1..30).map { i ->
            dish("p$i", "菜$i", Category.PROTEIN, listOf("下饭"))
        }
        val result = UserLists.similarDishes(target.id, many, emptySet())
        assertEquals(12, result.size)
    }

    @Test
    fun 没有相似菜时返回空() {
        val result = UserLists.similarDishes(target.id, listOf(target, diffCatNoTag), emptySet())
        assertTrue(result.isEmpty())
    }

    @Test
    fun 目标不存在时返回空() {
        assertTrue(UserLists.similarDishes("missing", listOf(target), emptySet()).isEmpty())
    }

    @Test
    fun 同分时按名字稳定排序() {
        val dishes = listOf(
            target,
            dish("z", "孜然牛肉", Category.PROTEIN, listOf("下饭")),
            dish("a", "安格斯牛排", Category.PROTEIN, listOf("下饭"))
        )
        val result = UserLists.similarDishes(target.id, dishes, emptySet())
        // 同分（6=4+2）时按名字的 Unicode 序：孜(U+5B5C) < 安(U+5B89)
        assertEquals(listOf("孜然牛肉", "安格斯牛排"), result.map { it.name })
    }

    @Test
    fun 历史去重取最新且按时间倒序() {
        val base = UserLists.addHistory(emptyList(), "a", 1000L)
        val afterB = UserLists.addHistory(base, "b", 2000L)
        val reA = UserLists.addHistory(afterB, "a", 3000L)
        assertEquals(listOf("a", "b"), reA.map { it.id })
        assertEquals(3000L, reA.first().time)
    }

    @Test
    fun 历史上限五十条_最旧的被挤掉() {
        var list = emptyList<com.example.diyi2.domain.HistoryEntry>()
        for (i in 1..60) {
            list = UserLists.addHistory(list, "d$i", i.toLong())
        }
        assertEquals(50, list.size)
        assertEquals("d60", list.first().id)
        assertEquals("d11", list.last().id)
    }

    // ---------------- 页面内搜索 ----------------

    private val menu = listOf(
        dish("m1", "番茄鸡蛋面", Category.STAPLE, listOf("快手", "开胃")),
        dish("m2", "葱油拌面", Category.STAPLE, listOf("家常", "省事")),
        dish("m3", "红烧肉", Category.PROTEIN, listOf("软糯", "下饭")),
        dish("m4", "冬瓜汤", Category.SOUP, listOf("清淡"))
    )

    @Test
    fun 搜索按菜名命中() {
        val result = UserLists.searchDishes("面", menu)
        assertEquals(listOf("m1", "m2"), result.map { it.id })
    }

    @Test
    fun 搜索按标签命中() {
        assertEquals(listOf("m3"), UserLists.searchDishes("下饭", menu).map { it.id })
    }

    @Test
    fun 搜索按分类命中() {
        assertEquals(listOf("m1", "m2"), UserLists.searchDishes("主食", menu).map { it.id })
    }

    @Test
    fun 搜索空词与空格返回空() {
        assertTrue(UserLists.searchDishes("", menu).isEmpty())
        assertTrue(UserLists.searchDishes("   ", menu).isEmpty())
    }

    @Test
    fun 搜索无命中返回空且不搜食材() {
        assertTrue(UserLists.searchDishes("盐", menu).isEmpty())
        assertTrue(UserLists.searchDishes("不存在的菜", menu).isEmpty())
    }
}
