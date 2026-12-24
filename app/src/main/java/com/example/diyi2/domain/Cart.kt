package com.example.diyi2.domain

import com.example.diyi2.model.MenuDish

/** 购物单里的一行：菜 + 份数。 */
data class CartLine(val dish: MenuDish, val qty: Int) {
    val subtotal: Int get() = dish.price * qty
}

/** 合并后的食材：同名合成一行，数量去重后拼起来。 */
data class MergedIngredient(
    val name: String,
    val amounts: List<String>
) {
    val amountText: String get() = amounts.joinToString(" + ")
}

/**
 * 购物单全部是纯函数，好写单测。
 * 数量永远在 1..99 或整行移除，不会出现 0 份的菜。
 */
object CartMath {

    const val MAX_QTY = 99

    /** 这些家里本来就有，不用买，也不该出现在买菜清单里。 */
    private val PANTRY_ONLY = setOf(
        "清水", "水", "开水", "温水", "热水", "冷水", "冰水", "纯净水", "矿泉水", "水淀粉"
    )

    fun add(items: Map<String, Int>, id: String, n: Int = 1): Map<String, Int> {
        val old = items[id] ?: 0
        return items.toMutableMap().apply { put(id, (old + n).coerceIn(1, MAX_QTY)) }
    }

    fun inc(items: Map<String, Int>, id: String): Map<String, Int> = add(items, id, 1)

    /** 减到 0 就整行拿掉。 */
    fun dec(items: Map<String, Int>, id: String): Map<String, Int> {
        val old = items[id] ?: return items
        if (old <= 1) return items - id
        return items + (id to old - 1)
    }

    fun remove(items: Map<String, Int>, id: String): Map<String, Int> = items - id

    fun clear(): Map<String, Int> = emptyMap()

    fun count(items: Map<String, Int>): Int = items.values.sum()

    fun total(items: Map<String, Int>, dishes: Map<String, MenuDish>): Int =
        items.entries.sumOf { (id, qty) -> (dishes[id]?.price ?: 0) * qty }

    fun lines(items: Map<String, Int>, dishes: Map<String, MenuDish>): List<CartLine> =
        items.entries
            .mapNotNull { (id, qty) -> dishes[id]?.let { CartLine(it, qty) } }
            .sortedBy { it.dish.name }

    /**
     * 食材按名字合并。
     * 单位一致就直接加起来（两道菜各要 2 个番茄 → 5 个），单位不一致才拼成「2 个 + 300g」。
     * 清水这类不用买的会被滤掉。
     */
    fun mergeIngredients(
        items: Map<String, Int>,
        dishes: Map<String, MenuDish>
    ): List<MergedIngredient> {
        val grouped = LinkedHashMap<String, MutableList<Pair<String, Int>>>()
        items.forEach { (id, qty) ->
            val dish = dishes[id] ?: return@forEach
            dish.ingredients.forEach { ing ->
                if (ing.name.trim() !in PANTRY_ONLY) {
                    grouped.getOrPut(ing.name) { mutableListOf() } += ing.amount to qty
                }
            }
        }
        return grouped.map { (name, list) ->
            val parsed = list.map { (amount, qty) -> parseAmount(amount)?.let { it to qty } }
            if (parsed.all { it != null } && parsed.map { it!!.first.unit }.distinct().size == 1) {
                val unit = parsed.first()!!.first.unit
                val sum = parsed.sumOf { it!!.first.value * it.second }
                MergedIngredient(name, listOf(formatAmount(sum, unit)))
            } else {
                val combined = LinkedHashMap<String, Int>()
                list.forEach { (amount, qty) ->
                    combined[amount] = (combined[amount] ?: 0) + qty
                }
                val texts = combined.map { (amount, qty) ->
                    if (qty <= 1) amount else if (amount.isBlank()) "×$qty" else "$amount ×$qty"
                }
                MergedIngredient(name, texts)
            }
        }.sortedBy { it.name }
    }

    /** 「2 个」「150g」「1 条（约 500g）」拆成数字 + 单位。拆不出数字就返回 null。 */
    private fun parseAmount(text: String): Amount? {
        val m = Regex("""^(\d+(?:\.\d+)?)\s*(\D.*)?$""").find(text.trim()) ?: return null
        val value = m.groupValues[1].toDoubleOrNull() ?: return null
        return Amount(value, m.groupValues.getOrNull(2)?.trim().orEmpty())
    }

    private fun formatAmount(value: Double, unit: String): String {
        val number = if (value % 1.0 == 0.0) value.toInt().toString()
        else String.format(java.util.Locale.US, "%.1f", value)
        return when {
            unit.isEmpty() -> number
            unit.first().code < 128 -> "$number$unit"
            else -> "$number $unit"
        }
    }

    private data class Amount(val value: Double, val unit: String)
}
