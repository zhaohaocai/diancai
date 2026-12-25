package com.example.diyi2.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import com.example.diyi2.model.MenuDish
import com.example.diyi2.ui.components.DishImage
import com.example.diyi2.ui.components.PriceText
import com.example.diyi2.ui.components.TagChip
import com.example.diyi2.ui.components.pressScale
import kotlin.math.roundToInt

/** 长按菜单的固定几何：三个等宽选项，命中判断用纯数学，不依赖测量回调。 */
private data class MenuGeometry(
    val left: Int,
    val top: Int,
    val chipStep: Int,
    val chipWidth: Int,
    val height: Int
) {
    /** 手指在屏幕上的位置属于第几个选项；不在菜单里返回 -1。 */
    fun hit(pos: Offset): Int {
        if (pos.y < top || pos.y > top + height) return -1
        val rel = pos.x.toInt() - left
        if (rel < 0) return -1
        val index = rel / chipStep
        if (index > 2) return -1
        return if (rel - index * chipStep <= chipWidth) index else -1
    }
}

/**
 * 菜单卡片：整卡点击进详情；图片长按弹出「拉黑 / 喜欢 / 相似」，
 * 按住不松手滑到选项上松手触发，滑到外面松手等于取消。
 */
@Composable
fun DishCard(dish: MenuDish, state: AppState, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    var longPressFired by remember { mutableStateOf(false) }

    Column(
        modifier
            .pressScale(interaction)
            .clickable(interactionSource = interaction, indication = null) {
                // 长按刚结束时 clickable 也会收到这次抬起，用标志位吞掉，避免误进详情
                if (longPressFired) longPressFired = false else state.openDetail(dish)
            }
    ) {
        DishImageArea(
            dish = dish,
            liked = dish.id in state.liked,
            onLongPress = { longPressFired = true },
            onBlacklist = { state.blacklist(dish.id) },
            onLike = { state.toggleLike(dish.id) },
            onSimilar = { state.openSimilar(dish.id) },
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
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

@Composable
private fun DishImageArea(
    dish: MenuDish,
    liked: Boolean,
    onLongPress: () -> Unit,
    onBlacklist: () -> Unit,
    onLike: () -> Unit,
    onSimilar: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val config = LocalConfiguration.current
    var coords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var menuVisible by remember { mutableStateOf(false) }
    var selected by remember { mutableIntStateOf(-1) }
    var geometry by remember { mutableStateOf<MenuGeometry?>(null) }

    // 菜单固定几何：3 个 72dp 选项 + 6dp 间距 + 6dp 内边距，命中判断与渲染共用同一套数字
    val menuWDp = 240.dp
    val menuHDp = 44.dp
    val chipW = with(density) { 72.dp.toPx() }.toInt()
    val gap = with(density) { 6.dp.toPx() }.toInt()
    val menuW = with(density) { menuWDp.toPx() }.toInt()
    val menuH = with(density) { menuHDp.toPx() }.toInt()
    val lift = with(density) { 22.dp.toPx() }.toInt()
    val margin = with(density) { 8.dp.toPx() }.toInt()
    val screenW = with(density) { config.screenWidthDp.dp.toPx() }.toInt()

    Box(
        modifier
            .onGloballyPositioned { coords = it }
    ) {
        DishImage(
            path = dish.image,
            contentDescription = dish.name,
            modifier = Modifier.fillMaxSize(),
            corner = Dimens.CornerCard
        )

        // 喜欢的菜：图片右上角一个白心小徽标
        if (liked) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.30f)),
                contentAlignment = Alignment.Center
            ) {
                Text("♥", color = Color.White, fontSize = 14.sp)
            }
        }

        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(dish.id) {
                    detectDragGesturesAfterLongPress(
                        onDragStart = { pos ->
                            val c = coords
                            val anchor = c?.localToWindow(pos)?.round() ?: return@detectDragGesturesAfterLongPress
                            val left = (anchor.x - menuW / 2).coerceIn(margin, screenW - menuW - margin)
                            val top = if (anchor.y - menuH - lift < 0) anchor.y + lift else anchor.y - menuH - lift
                            geometry = MenuGeometry(
                                left = left,
                                top = top,
                                chipStep = chipW + gap,
                                chipWidth = chipW,
                                height = menuH
                            )
                            selected = -1
                            menuVisible = true
                            onLongPress()
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val win = coords?.localToWindow(change.position) ?: return@detectDragGesturesAfterLongPress
                            selected = geometry?.hit(win) ?: -1
                        },
                        onDragEnd = {
                            when (selected) {
                                0 -> onBlacklist()
                                1 -> onLike()
                                2 -> onSimilar()
                            }
                            menuVisible = false
                            selected = -1
                            geometry = null
                        },
                        onDragCancel = {
                            menuVisible = false
                            selected = -1
                            geometry = null
                        }
                    )
                }
        )
    }

    if (menuVisible) {
        geometry?.let { g ->
            // 位置提供器直接返回屏幕坐标。默认提供器会额外叠加卡片锚点位置，
            // 再在内容里做偏移就会两次叠加，把菜单推到窗口外被裁剪成不可见。
            val provider = remember(g.left, g.top) {
                object : PopupPositionProvider {
                    override fun calculatePosition(
                        anchorBounds: IntRect,
                        windowSize: IntSize,
                        layoutDirection: LayoutDirection,
                        popupContentSize: IntSize
                    ): IntOffset = IntOffset(g.left, g.top)
                }
            }
            Popup(popupPositionProvider = provider, onDismissRequest = {}) {
                Row(
                    Modifier
                        .width(menuWDp)
                        .height(menuHDp)
                        .clip(RoundedCornerShape(Dimens.CornerPanel))
                        .background(MaterialTheme.colorScheme.surface)
                        .border(
                            Dimens.Hairline,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(Dimens.CornerPanel)
                        )
                        .padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MenuOption("拉黑", selected == 0, Modifier.weight(1f).fillMaxHeight())
                    MenuOption("喜欢", selected == 1, Modifier.weight(1f).fillMaxHeight())
                    MenuOption("相似", selected == 2, Modifier.weight(1f).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun MenuOption(text: String, hovered: Boolean, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(Dimens.CornerControl))
            .background(
                if (hovered) MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                else Color.Transparent
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (hovered) FontWeight.SemiBold else FontWeight.Normal,
            color = if (hovered) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface
        )
    }
}

/** Offset → IntOffset 取整。 */
private fun Offset.round(): IntOffset = IntOffset(x.roundToInt(), y.roundToInt())
