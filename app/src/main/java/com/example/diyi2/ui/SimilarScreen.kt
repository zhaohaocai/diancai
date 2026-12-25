package com.example.diyi2.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.diyi2.ui.components.EmptyState
import com.example.diyi2.ui.components.SimpleTopBar

/**
 * 相似列表页：长按图片选「相似」后进入。
 * 按分类 + 标签交集打分，取前 12 道；点菜进详情，返回回到菜单原位置。
 */
@Composable
fun SimilarScreen(state: AppState, targetId: String, onBack: () -> Unit) {
    val target = state.byId[targetId] ?: return
    val similar = state.similarFor(targetId)

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            SimpleTopBar(
                title = "和「${target.name}」相似",
                onBack = onBack,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            if (similar.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    EmptyState(
                        title = "没有找到相似的菜",
                        hint = "分类和标签都差得比较远",
                        modifier = Modifier.padding(top = 56.dp)
                    )
                }
            } else {
                LazyVerticalGrid(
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
                    items(similar, key = { it.id }) { dish ->
                        DishCard(dish, state)
                    }
                }
            }
        }
    }
}
