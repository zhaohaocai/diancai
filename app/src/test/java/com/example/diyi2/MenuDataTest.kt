package com.example.diyi2

import com.example.diyi2.data.MenuRepository
import com.example.diyi2.domain.CartMath
import com.example.diyi2.model.Category
import com.example.diyi2.model.Ingredient
import com.example.diyi2.model.MenuDish
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MenuDataTest {

    private val json = """
    {
      "dishes": [
        {
          "id": "p01", "name": "清蒸鲈鱼", "category": "protein", "price": 38,
          "image": "dishes/p01.jpg", "intro": "鲜", "tags": ["少油", "高蛋白", "多出来的标签"],
          "cookMinutes": 15,
          "ingredients": [{"name": "鲈鱼", "amount": "1 条"}, {"name": "姜", "amount": "4 片"}],
          "steps": ["蒸"]
        },
        {
          "id": "v01", "name": "蒜蓉油麦菜", "category": "veg", "price": 16,
          "image": "dishes/v01.jpg", "intro": "脆", "tags": ["少油"],
          "cookMinutes": 8,
          "ingredients": [{"name": "油麦菜", "amount": "400g"}, {"name": "大蒜", "amount": "4 瓣"}],
          "steps": ["炒"]
        },
        {
          "id": "bad", "name": "", "category": "veg", "price": 10,
          "image": "dishes/x.jpg", "ingredients": [], "steps": []
        },
        {
          "id": "bad2", "name": "没图片", "category": "veg", "price": 10,
          "image": "", "ingredients": [], "steps": []
        }
      ]
    }
    """.trimIndent()

    private fun dish(id: String, name: String, price: Int, ing: List<Ingredient>) = MenuDish(
        id = id, name = name, category = Category.PROTEIN, price = price,
        image = "dishes/$id.jpg", intro = "", tags = emptyList(), cookMinutes = 10,
        ingredients = ing, steps = emptyList()
    )

    private val ingsA = listOf(Ingredient("葱", "1 根"), Ingredient("姜", "3 片"))
    private val ingsB = listOf(Ingredient("葱", "2 根"), Ingredient("蒜", "4 瓣"))

    private val dishes = mapOf(
        "a" to dish("a", "A", 38, ingsA),
        "b" to dish("b", "B", 16, ingsB)
    )

    @Test
    fun `解析只保留字段完整的菜`() {
        val list = MenuRepository.parse(json)
        assertEquals(2, list.size)
        assertEquals("清蒸鲈鱼", list[0].name)
        assertEquals(Category.PROTEIN, list[0].category)
        assertEquals(38, list[0].price)
        assertEquals(2, list[0].cardTags.size)
    }

    @Test
    fun `分类中文也能识别`() {
        val text = """{"dishes":[{"id":"x","name":"汤","category":"汤饮","price":10,"image":"a.jpg"}]}"""
        assertEquals(Category.SOUP, MenuRepository.parse(text).first().category)
    }

    @Test
    fun `加入购物单不会重复建行`() {
        var items = CartMath.add(emptyMap(), "a")
        items = CartMath.add(items, "a")
        assertEquals(2, items["a"])
        assertEquals(1, items.size)
    }

    @Test
    fun `数量减到零整行移除`() {
        var items = CartMath.add(emptyMap(), "a")
        items = CartMath.dec(items, "a")
        assertTrue(items.isEmpty())
    }

    @Test
    fun `数量上限 99`() {
        val items = CartMath.add(emptyMap(), "a", 500)
        assertEquals(99, items["a"])
    }

    @Test
    fun `合计金额按份数算`() {
        val items = mapOf("a" to 2, "b" to 1)
        assertEquals(92, CartMath.total(items, dishes))
        assertEquals(3, CartMath.count(items))
    }

    @Test
    fun `食材同名合并后直接给总数`() {
        val merged = CartMath.mergeIngredients(mapOf("a" to 2, "b" to 1), dishes)
        val onion = merged.first { it.name == "葱" }
        // 1 根 ×2 份 + 2 根 ×1 份，买菜要的是「4 根」
        assertEquals("4 根", onion.amountText)
        assertEquals(3, merged.size)
    }

    @Test
    fun `单位不一样就分开写不硬加`() {
        val mixed = mapOf(
            "g" to dish("g", "G", 10, listOf(Ingredient("鱼", "1 条"))),
            "h" to dish("h", "H", 10, listOf(Ingredient("鱼", "300g")))
        )
        val merged = CartMath.mergeIngredients(mapOf("g" to 1, "h" to 1), mixed)
        assertEquals("1 条 + 300g", merged.first().amountText)
    }

    @Test
    fun `克数按份数翻倍`() {
        val gram = mapOf("g" to dish("g", "G", 10, listOf(Ingredient("面粉", "300g"))))
        val merged = CartMath.mergeIngredients(mapOf("g" to 2), gram)
        assertEquals("600g", merged.first().amountText)
    }

    @Test
    fun `清水这类不用买的不进清单`() {
        val withWater = mapOf(
            "w" to dish(
                "w", "W", 10,
                listOf(Ingredient("清水", "适量"), Ingredient("鲈鱼", "1 条"))
            )
        )
        val merged = CartMath.mergeIngredients(mapOf("w" to 1), withWater)
        assertEquals(1, merged.size)
        assertEquals("鲈鱼", merged.first().name)
    }

    @Test
    fun `购物单里不存在的菜不参与计算`() {
        val items = mapOf("a" to 1, "ghost" to 5)
        assertEquals(38, CartMath.total(items, dishes))
        // a 这道菜有葱和姜两样，ghost 不参与
        assertEquals(2, CartMath.mergeIngredients(items, dishes).size)
    }
}
