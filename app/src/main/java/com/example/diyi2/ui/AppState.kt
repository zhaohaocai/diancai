package com.example.diyi2.ui

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.diyi2.data.CartStore
import com.example.diyi2.data.MenuRepository
import com.example.diyi2.domain.CartLine
import com.example.diyi2.domain.CartMath
import com.example.diyi2.domain.MergedIngredient
import com.example.diyi2.model.Category
import com.example.diyi2.model.MenuDish

sealed class Screen {
    data object Menu : Screen()
    data class Detail(val dishId: String) : Screen()
    data object Cart : Screen()
    data object Ingredients : Screen()
}

/**
 * 全部界面状态。购物单是真源，页面只是它的投影。
 */
class AppState(context: Context) {

    private val store = CartStore(context)

    val dishes: List<MenuDish> = MenuRepository(context).load()
    val byId: Map<String, MenuDish> = dishes.associateBy { it.id }

    var screen by mutableStateOf<Screen>(Screen.Menu)
        private set
    var filter by mutableStateOf<Category?>(null)
    var message by mutableStateOf<String?>(null)

    var items by mutableStateOf(store.loadCart())
        private set
    var bought by mutableStateOf(store.loadBought())
        private set

    // ---------- 派生数据 ----------

    val visibleDishes: List<MenuDish>
        get() = if (filter == null) dishes else dishes.filter { it.category == filter }

    val cartCount: Int get() = CartMath.count(items)
    val cartTotal: Int get() = CartMath.total(items, byId)
    val cartLines: List<CartLine> get() = CartMath.lines(items, byId)
    val mergedIngredients: List<MergedIngredient> get() = CartMath.mergeIngredients(items, byId)

    fun qtyOf(id: String): Int = items[id] ?: 0

    // ---------- 导航 ----------

    fun openMenu() {
        screen = Screen.Menu
    }

    fun openDetail(dish: MenuDish) {
        screen = Screen.Detail(dish.id)
    }

    fun openCart() {
        screen = Screen.Cart
    }

    fun openIngredients() {
        screen = Screen.Ingredients
    }

    fun back() {
        screen = when (screen) {
            is Screen.Detail -> Screen.Menu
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

    fun messageShown() {
        message = null
    }
}
