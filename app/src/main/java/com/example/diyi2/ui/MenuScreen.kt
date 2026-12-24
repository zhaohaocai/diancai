package com.example.diyi2.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.diyi2.model.Category
import com.example.diyi2.model.MenuDish
import com.example.diyi2.ui.components.DishImage
import com.example.diyi2.ui.components.EmptyState
import com.example.diyi2.ui.components.PriceText
import com.example.diyi2.ui.components.TagChip
import com.example.diyi2.ui.components.pressScale

/**
 * 首页：一本带照片的菜单。双列卡片 + 顶部胶囊分类 + 底部常驻购物条。
 */
@Composable
fun MenuScreen(state: AppState) {
    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 0.dp, bottom = 108.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Header(state)
            }

            if (state.visibleDishes.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    EmptyState(
                        title = "菜单还是空的",
                        hint = "assets/menu_dishes.json 没有读到菜"
                    )
                }
            } else {
                items(state.visibleDishes, key = { it.id }) { dish ->
                    DishCard(dish) { state.openDetail(dish) }
                }
            }
        }

        CartBar(
            count = state.cartCount,
            total = state.cartTotal,
            onClick = { state.openCart() },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun Header(state: AppState) {
    Column {
        Spacer(Modifier.height(18.dp))
        Text(
            "今晚点菜",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "${state.dishes.size} 道家常菜 · 点好了照着买菜",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(16.dp))
        CategoryRow(state)
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun CategoryRow(state: AppState) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        item {
            FilterPill(
                text = "全部",
                selected = state.filter == null,
                onClick = { state.filter = null }
            )
        }
        items(Category.entries.size) { index ->
            val c = Category.entries[index]
            FilterPill(
                text = c.label,
                selected = state.filter == c,
                onClick = { state.filter = c }
            )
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
private fun DishCard(dish: MenuDish, onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Column(
        Modifier
            .pressScale(interaction)
            .clickable(interactionSource = interaction, indication = null, onClick = onClick)
    ) {
        DishImage(
            path = dish.image,
            contentDescription = dish.name,
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f),
            corner = 16.dp
        )
        Spacer(Modifier.height(9.dp))
        Row(verticalAlignment = Alignment.Top) {
            Text(
                dish.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(6.dp))
            PriceText(dish.price)
        }
        Spacer(Modifier.height(5.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            dish.cardTags.forEach { TagChip(it) }
            Text(
                "${dish.cookMinutes} 分钟",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/**
 * 底部常驻购物条：左边数量，中间金额，右边去购物单。
 * 空车时保持实心（半透明会透出菜品图显脏），只把数字和按钮压暗。
 */
@Composable
fun CartBar(
    count: Int,
    total: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val barColor = MaterialTheme.colorScheme.onBackground
    val fg = MaterialTheme.colorScheme.background
    val hasItems = count > 0

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = barColor,
        shadowElevation = 10.dp
    ) {
        Row(
            Modifier.padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (hasItems) MaterialTheme.colorScheme.primary else fg.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "$count",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (hasItems) MaterialTheme.colorScheme.onPrimary else fg.copy(alpha = 0.7f),
                    fontSize = 13.sp
                )
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (hasItems) "已选 $count 道" else "购物单还空着",
                    style = MaterialTheme.typography.labelSmall,
                    color = fg.copy(alpha = if (hasItems) 0.6f else 0.45f)
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        "¥",
                        color = fg.copy(alpha = if (hasItems) 1f else 0.45f),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                    Text(
                        "$total",
                        color = fg.copy(alpha = if (hasItems) 1f else 0.45f),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFeatureSettings = "tnum",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold
                        )
                    )
                }
            }
            Button(
                onClick = onClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (hasItems) MaterialTheme.colorScheme.primary
                    else fg.copy(alpha = 0.14f),
                    contentColor = if (hasItems) MaterialTheme.colorScheme.onPrimary
                    else fg.copy(alpha = 0.6f)
                ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text("去购物单", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}
