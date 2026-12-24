package com.example.diyi2.model

/** 菜单上的四个位置，只用于分类筛选，不做配餐约束。 */
enum class Category(val label: String) {
    STAPLE("主食"),
    PROTEIN("荤菜"),
    VEG("素菜"),
    SOUP("汤饮");

    companion object {
        fun of(raw: String?): Category =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
                ?: entries.firstOrNull { it.label == raw }
                ?: VEG
    }
}

data class Ingredient(
    val name: String,
    val amount: String
)

data class MenuDish(
    val id: String,
    val name: String,
    val category: Category,
    val price: Int,
    val image: String,
    val intro: String,
    val tags: List<String>,
    val cookMinutes: Int,
    val ingredients: List<Ingredient>,
    val steps: List<String>
) {
    /** 卡片上最多展示两个标签，多了就挤。 */
    val cardTags: List<String> get() = tags.take(2)
}

/** ¥32，价格统一走这里，避免各页面写法不一。 */
fun priceText(yuan: Int): String = "¥$yuan"
