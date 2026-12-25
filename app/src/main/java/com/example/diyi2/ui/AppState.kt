package com.example.diyi2.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.diyi2.data.CartStore
import com.example.diyi2.data.MenuRepository
import com.example.diyi2.data.UserStore
import com.example.diyi2.domain.CartLine
import com.example.diyi2.domain.CartMath
import com.example.diyi2.domain.HistoryEntry
import com.example.diyi2.domain.MergedIngredient
import com.example.diyi2.domain.UserLists
import com.example.diyi2.model.Category
import com.example.diyi2.model.MenuDish

/** 个人页四个折叠入口，点进去各有一页。 */
enum class ProfileEntry { History, Liked, Blacklist, Settings }

sealed class Screen {
    data object Menu : Screen()
    data class Detail(val dishId: String) : Screen()
    data class Similar(val targetId: String) : Screen()
    data class ProfilePage(val entry: ProfileEntry) : Screen()
    data object Cart : Screen()
    data object Ingredients : Screen()
}

/**
 * 全部界面状态。购物单是真源，页面只是它的投影。
 */
class AppState(context: Context) {

    private val store = CartStore(context)
    private val userStore = UserStore(context)

    val dishes: List<MenuDish> = MenuRepository(context).load()
    val byId: Map<String, MenuDish> = dishes.associateBy { it.id }

    var screen by mutableStateOf<Screen>(Screen.Menu)
        private set

    /** 菜单横滑页：0=个人页，1=全部，2..5=主食/荤菜/素菜/汤饮。 */
    var menuPage by mutableIntStateOf(1)
        private set

    /** 当前分类，胶囊行与分页页共用；null 表示「全部」。 */
    var filter by mutableStateOf<Category?>(null)
        private set

    var message by mutableStateOf<String?>(null)

    var items by mutableStateOf(store.loadCart())
        private set
    var bought by mutableStateOf(store.loadBought())
        private set

    var liked by mutableStateOf(userStore.loadLiked())
        private set
    var blacklist by mutableStateOf(userStore.loadBlacklist())
        private set
    var history by mutableStateOf(userStore.loadHistory())
        private set

    /** 首次打开时间，App 创建时初始化一次，之后只读。 */
    val firstLaunch: Long = userStore.loadOrInitFirstLaunch()

    /** 陪伴天数：从首次打开当天算第 1 天。 */
    val daysTogether: Int
        get() = ((System.currentTimeMillis() - firstLaunch) / 86_400_000L).toInt() + 1

    // ---------- 派生数据 ----------

    /** 菜单可见的菜：黑名单里的菜不再出现在任何分类页。 */
    val menuDishes: List<MenuDish>
        get() = if (blacklist.isEmpty()) dishes else dishes.filter { it.id !in blacklist }

    fun dishesFor(category: Category?): List<MenuDish> =
        if (category == null) menuDishes else menuDishes.filter { it.category == category }

    val cartCount: Int get() = CartMath.count(items)
    val cartTotal: Int get() = CartMath.total(items, byId)
    val cartLines: List<CartLine> get() = CartMath.lines(items, byId)
    val mergedIngredients: List<MergedIngredient> get() = CartMath.mergeIngredients(items, byId)

    val likedDishes: List<MenuDish> get() = liked.mapNotNull { byId[it] }.sortedBy { it.name }
    val blacklistDishes: List<MenuDish> get() = blacklist.mapNotNull { byId[it] }.sortedBy { it.name }

    /** 历史里的菜按浏览时间倒序；菜已被拉黑或数据里删掉的条目自动跳过。 */
    val historyDishes: List<Pair<MenuDish, Long>> get() =
        history.mapNotNull { entry ->
            byId[entry.id]?.takeIf { it.id !in blacklist }?.let { it to entry.time }
        }

    fun qtyOf(id: String): Int = items[id] ?: 0

    fun similarFor(id: String): List<MenuDish> = UserLists.similarDishes(id, dishes, blacklist)

    /**
     * 页面内搜索：菜名、标签、分类三类命中，交给 UserLists 的纯函数做，方便单测。
     */
    fun searchDishes(rawQuery: String): List<MenuDish> =
        UserLists.searchDishes(rawQuery, menuDishes)

    // ---------- 导航 ----------

    fun openMenu() {
        screen = Screen.Menu
    }

    fun openDetail(dish: MenuDish) {
        recordHistory(dish.id)
        screen = Screen.Detail(dish.id)
    }

    fun openSimilar(id: String) {
        screen = Screen.Similar(id)
    }

    fun openCart() {
        screen = Screen.Cart
    }

    fun openIngredients() {
        screen = Screen.Ingredients
    }

    fun openProfileEntry(entry: ProfileEntry) {
        screen = Screen.ProfilePage(entry)
    }

    /** 分页换页时同步当前页与分类；返回本页时靠 menuPage 还原位置。 */
    fun syncMenuPage(page: Int) {
        menuPage = page
        filter = categoryOfPage(page)
    }

    private fun categoryOfPage(page: Int): Category? {
        val index = page - 2
        return if (index >= 0 && index < Category.entries.size) Category.entries[index] else null
    }

    fun back() {
        screen = when (screen) {
            is Screen.Detail -> Screen.Menu
            is Screen.Similar -> Screen.Menu
            is Screen.ProfilePage -> Screen.Menu
            Screen.Cart -> Screen.Menu
            Screen.Ingredients -> Screen.Cart
            Screen.Menu -> Screen.Menu
        }
    }

    // ---------- 购物单 ----------

    fun add(id: String) {
        items = CartMath.add(items, id)
        store.saveCart(items)
        byId[id]?.let { message = "「${it.name}」已加入购物单" }
    }

    fun inc(id: String) {
        items = CartMath.inc(items, id)
        store.saveCart(items)
    }

    fun dec(id: String) {
        items = CartMath.dec(items, id)
        store.saveCart(items)
    }

    fun remove(id: String) {
        items = CartMath.remove(items, id)
        store.saveCart(items)
    }

    fun clearCart() {
        items = CartMath.clear()
        bought = emptySet()
        store.saveCart(items)
        store.saveBought(bought)
        message = "购物单已清空"
    }

    // ---------- 食材勾选 ----------

    fun toggleBought(name: String) {
        val next = bought.toMutableSet()
        if (!next.add(name)) next.remove(name)
        bought = next
        store.saveBought(next)
    }

    fun setAllBought(names: Collection<String>, checked: Boolean) {
        val next = bought.toMutableSet()
        if (checked) next.addAll(names) else next.removeAll(names.toSet())
        bought = next
        store.saveBought(next)
    }

    // ---------- 喜欢 / 拉黑 / 历史 ----------

    fun toggleLike(id: String) {
        val next = liked.toMutableSet()
        if (next.add(id)) {
            message = "已加入喜欢，在个人页可以找到"
        } else {
            next.remove(id)
            message = "已取消喜欢"
        }
        liked = next
        userStore.saveLiked(next)
    }

    fun blacklist(id: String) {
        val next = blacklist + id
        blacklist = next
        liked = liked - id
        userStore.saveBlacklist(next)
        userStore.saveLiked(liked)
        byId[id]?.let { message = "「${it.name}」已拉黑，个人页可恢复" }
    }

    fun unblacklist(id: String) {
        val next = blacklist - id
        blacklist = next
        userStore.saveBlacklist(next)
        byId[id]?.let { message = "「${it.name}」已恢复" }
    }

    private fun recordHistory(id: String) {
        val next = UserLists.addHistory(history, id, System.currentTimeMillis())
        if (next != history) {
            history = next
            userStore.saveHistory(next)
        }
    }

    fun messageShown() {
        message = null
    }
}
