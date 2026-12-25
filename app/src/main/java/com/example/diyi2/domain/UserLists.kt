package com.example.diyi2.domain

import com.example.diyi2.model.MenuDish

/** 一条浏览历史：哪道菜、什么时候看的。 */
data class HistoryEntry(val id: String, val time: Long)

/**
 * 用户侧列表的纯函数部分：历史去重上限、相似度打分。
 * 全在内存里做，28 道菜是微秒级，500 道也是毫秒级，不需要跨语言。
 */
object UserLists {

    const val HISTORY_LIMIT = 50

    /** 加一条历史：同菜去重取最新，按时间倒序，超出上限截断。 */
    fun addHistory(list: List<HistoryEntry>, id: String, time: Long): List<HistoryEntry> {
        val kept = list.filterNot { it.id == id }
        val out = ArrayList<HistoryEntry>(kept.size + 1)
        out.add(HistoryEntry(id, time))
        out.addAll(kept)
        return out.take(HISTORY_LIMIT)
    }

    /**
     * 相似打分：分类优先——同分类 +4，每个共有标签 +2。
     * 同分类的菜永远排在跨分类的菜前面，0 分说明毫无关系，不进相似列表。
     */
    fun similarityScore(target: MenuDish, candidate: MenuDish): Int {
        val common = target.tags.toSet().intersect(candidate.tags.toSet()).size
        var score = common * 2
        if (candidate.category == target.category) score += 4
        return score
    }

    /**
     * 找相似菜：排除自己、排除黑名单，按分数降序、同名按名字稳定排序，取前 limit 道。
     */
    fun similarDishes(
        targetId: String,
        dishes: List<MenuDish>,
        blacklist: Set<String>,
        limit: Int = 12
    ): List<MenuDish> {
        val target = dishes.firstOrNull { it.id == targetId } ?: return emptyList()
        return dishes
            .filter { it.id != targetId && it.id !in blacklist }
            .map { it to similarityScore(target, it) }
            .filter { (_, score) -> score > 0 }
            .sortedWith(
                compareByDescending<Pair<MenuDish, Int>> { it.second }.thenBy { it.first.name }
            )
            .take(limit)
            .map { it.first }
    }

    /**
     * 页面内搜索：菜名、标签、分类三类命中，忽略大小写，空词返回空列表。
     * 故意不搜食材：食材词（盐、油、水）几乎命中全部菜，结果反而没用。
     */
    fun searchDishes(rawQuery: String, dishes: List<MenuDish>): List<MenuDish> {
        val key = rawQuery.trim()
        if (key.isEmpty()) return emptyList()
        return dishes.filter { dish ->
            dish.name.contains(key, ignoreCase = true) ||
                dish.tags.any { it.contains(key, ignoreCase = true) } ||
                dish.category.label.contains(key, ignoreCase = true)
        }
    }
}
