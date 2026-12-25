package com.example.diyi2.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.diyi2.model.Category
import com.example.diyi2.ui.components.EmptyState
import com.example.diyi2.ui.components.TextAction
import com.example.diyi2.ui.components.pressScale
import kotlinx.coroutines.launch

/** 分页标签：第 0 页个人页，1=全部，2..5=四个分类。胶囊只显示 1..5，个人页靠横滑到最左进入。 */
private val TAB_LABELS = listOf("全部", "主食", "荤菜", "素菜", "汤饮")

private fun categoryOfPage(page: Int): Category? {
    val index = page - 2
    return if (index >= 0 && index < Category.entries.size) Category.entries[index] else null
}

/**
 * 首页：固定标题与胶囊，下面横向分页，网格区域任意位置左右滑直接换页。
 * 右下角悬浮购物点，有菜才显示，下滑藏、上滑出。
 */
@Composable
fun MenuScreen(state: AppState) {
    val pagerState = rememberPagerState(initialPage = state.menuPage) { TAB_LABELS.size + 1 }
    val scope = rememberCoroutineScope()

    // 页面 ↔ AppState 同步：换页时更新 menuPage 和 filter（返回本页时靠 menuPage 还原位置）
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }.collect { state.syncMenuPage(it) }
    }

    // 回到菜单时若停在个人页，按返回键先回「全部」，而不是直接退出
    BackHandler(enabled = pagerState.currentPage == 0) {
        scope.launch { pagerState.animateScrollToPage(1) }
    }

    var cartVisible by remember { mutableStateOf(true) }

    // 页面内搜索：标题行原地震开成搜索栏，结果直接替换下面的网格，不弹遮罩层
    var searchActive by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }

    BackHandler(enabled = searchActive) {
        searchActive = false
        query = ""
    }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            // 个人页是「我的」空间，不要被标题和分类胶囊压着：滑到第 0 页时整块淡出并收起。
            AnimatedVisibility(
                visible = pagerState.currentPage != 0,
                enter = fadeIn(tween(200)) + expandVertically(tween(200)),
                exit = fadeOut(tween(160)) + shrinkVertically(tween(160))
            ) {
                MenuHeader(
                    dishCount = state.menuDishes.size,
                    currentPage = pagerState.currentPage,
                    searchActive = searchActive,
                    query = query,
                    onQueryChange = { query = it },
                    onStartSearch = { searchActive = true },
                    onCancelSearch = {
                        searchActive = false
                        query = ""
                    },
                    onSelect = { page -> scope.launch { pagerState.animateScrollToPage(page) } }
                )
            }

            if (searchActive) {
                SearchResultPage(state = state, query = query)
            } else {
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxSize(),
                    // 预合成左右各一页：手指一按下去邻页已经画好，
                    // 只留当前页时滑动开头会空白一片，看着就是「卡」。
                    beyondViewportPageCount = 1
                ) { page ->
                    if (page == 0) {
                        ProfilePage(state)
                    } else {
                        CategoryGridPage(
                            state = state,
                            category = categoryOfPage(page),
                            isAll = page == 1,
                            onScrollDown = { cartVisible = false },
                            onScrollUp = { cartVisible = true }
                        )
                    }
                }
            }
        }

        FloatingCartDot(
            count = state.cartCount,
            total = state.cartTotal,
            visible = cartVisible,
            onClick = { state.openCart() },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(Dimens.Page)
        )
    }
}

@Composable
private fun MenuHeader(
    dishCount: Int,
    currentPage: Int,
    searchActive: Boolean,
    query: String,
    onQueryChange: (String) -> Unit,
    onStartSearch: () -> Unit,
    onCancelSearch: () -> Unit,
    onSelect: (Int) -> Unit
) {
    Column(
        Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = Dimens.Page)
            .animateContentSize(tween(200))
    ) {
        Spacer(Modifier.height(18.dp))

        if (searchActive) {
            // 搜索时不要标题，只留搜索栏，让下面的菜品尽量往上露出来
            SearchBar(query = query, onQueryChange = onQueryChange, onCancel = onCancelSearch)
            Spacer(Modifier.height(14.dp))
        } else {
            Box(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(end = 50.dp)) {
                    Text(
                        "今晚点菜",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "$dishCount 道家常菜 · 点好了照着买菜",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                // 搜索钮不占标题行的高度，而是往下落到说明那一行（中心再低几个 dp），
                // 用 offset 只挪绘制位置，不把标题区撑高。
                SearchButton(
                    onClick = onStartSearch,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(y = 30.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(TAB_LABELS.size) { index ->
                    FilterPill(
                        text = TAB_LABELS[index],
                        selected = currentPage == index + 1,
                        onClick = { onSelect(index + 1) }
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}

/** 右上角圆形搜索钮：浅底 + 细边，和胶囊同一套「低对比、圆到底」的语言。 */
@Composable
private fun SearchButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .size(Dimens.TopBar)
            .pressScale(interaction, 0.92f)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surface)
            .border(Dimens.Hairline, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        SearchGlyph(Modifier.size(16.dp), MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** 自绘放大镜，省掉一套图标依赖，颜色跟主题走。 */
@Composable
private fun SearchGlyph(modifier: Modifier, color: Color) {
    Canvas(modifier) {
        val stroke = size.minDimension * 0.09f
        val radius = size.minDimension * 0.30f
        val center = Offset(size.width * 0.42f, size.height * 0.42f)
        drawCircle(color = color, radius = radius, center = center, style = Stroke(width = stroke))
        drawLine(
            color = color,
            start = Offset(center.x + radius * 0.72f, center.y + radius * 0.72f),
            end = Offset(size.width * 0.88f, size.height * 0.88f),
            strokeWidth = stroke,
            cap = StrokeCap.Round
        )
    }
}

/** 页面内搜索栏：和标题行同一位置原位出现，输入完点「取消」回到常态。 */
@Composable
private fun SearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onCancel: () -> Unit
) {
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(Unit) {
        focus.requestFocus()
        keyboard?.show()
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .weight(1f)
                .height(Dimens.TopBar)
                .clip(RoundedCornerShape(999.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(
                    Dimens.Hairline,
                    MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(999.dp)
                )
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SearchGlyph(Modifier.size(14.dp), MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focus),
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                "搜菜名、标签、分类",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        innerTextField()
                    }
                }
            )
            if (query.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.18f))
                        .clickable { onQueryChange("") },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "×",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
        Spacer(Modifier.width(4.dp))
        TextAction(text = "取消", onClick = onCancel)
    }
}

/** 搜索结果：直接替换下面的网格区域，页面结构不动，不盖遮罩。没输词时就把整本菜单列出来。 */
@Composable
private fun SearchResultPage(state: AppState, query: String) {
    val key = query.trim()
    val results = if (key.isEmpty()) state.menuDishes else state.searchDishes(key)

    if (results.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            EmptyState(
                title = if (key.isEmpty()) "菜单都被拉黑了" else "没找到「$key」的菜",
                hint = if (key.isEmpty()) "滑到最左边，在黑名单里恢复" else "换个词试试，或者清空看看全部",
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Dimens.Page,
            end = Dimens.Page,
            top = 4.dp,
            bottom = 120.dp
        ),
        horizontalArrangement = Arrangement.spacedBy(Dimens.CardGap),
        verticalArrangement = Arrangement.spacedBy(Dimens.RowGap)
    ) {
        item(span = { GridItemSpan(2) }) {
            Text(
                if (key.isEmpty()) "全部 ${results.size} 道菜" else "找到 ${results.size} 道菜",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
        items(results, key = { it.id }) { dish ->
            DishCard(dish, state)
        }
    }
}

@Composable
private fun FilterPill(text: String, selected: Boolean, onClick: () -> Unit) {
    val bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
    val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
    Box(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 7.dp)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = fg
        )
    }
}

@Composable
private fun CategoryGridPage(
    state: AppState,
    category: Category?,
    isAll: Boolean,
    onScrollDown: () -> Unit,
    onScrollUp: () -> Unit
) {
    val dishes = state.dishesFor(category)
    val gridState = rememberLazyGridState()

    // 上报滚动方向：悬浮购物点下滑藏、上滑出
    LaunchedEffect(gridState) {
        var last = 0
        snapshotFlow { gridState.firstVisibleItemIndex * 10_000 + gridState.firstVisibleItemScrollOffset }
            .collect { pos ->
                if (pos != last) {
                    if (pos > last) onScrollDown() else onScrollUp()
                    last = pos
                }
            }
    }

    if (dishes.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            EmptyState(
                title = if (isAll) "菜单都被拉黑了" else "这个分类还没有菜",
                hint = if (isAll) "滑到最左边，在黑名单里恢复" else "换个别菜看看吧",
                modifier = Modifier.padding(top = 56.dp)
            )
        }
    } else {
        LazyVerticalGrid(
            state = gridState,
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = Dimens.Page,
                end = Dimens.Page,
                top = 8.dp,
                bottom = 120.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(Dimens.CardGap),
            verticalArrangement = Arrangement.spacedBy(Dimens.RowGap)
        ) {
            items(dishes, key = { it.id }) { dish ->
                DishCard(dish, state)
            }
        }
    }
}

/**
 * 悬浮购物点：主色胶囊，白字数量角标 + 金额。
 * 空车或有菜时被滚动隐藏则不出现；出现/消失都带 ≤220ms 动效。
 */
@Composable
fun FloatingCartDot(
    count: Int,
    total: Int,
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible && count > 0,
        modifier = modifier,
        enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 2 },
        exit = fadeOut(tween(160)) + slideOutVertically(tween(160)) { it / 2 }
    ) {
        val interaction = remember { MutableInteractionSource() }
        Surface(
            modifier = Modifier
                .pressScale(interaction)
                .clip(RoundedCornerShape(999.dp))
                .clickable(interactionSource = interaction, indication = null, onClick = onClick),
            shape = RoundedCornerShape(999.dp),
            color = MaterialTheme.colorScheme.primary,
            shadowElevation = 10.dp
        ) {
            Row(
                Modifier.padding(start = 12.dp, end = 16.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        "$count",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 13.sp
                    )
                }
                Spacer(Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        "¥",
                        color = MaterialTheme.colorScheme.onPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                    Text(
                        "$total",
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFeatureSettings = "tnum",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
        }
    }
}
