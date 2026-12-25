package com.example.diyi2.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.diyi2.model.MenuDish
import com.example.diyi2.ui.components.DishImage
import com.example.diyi2.ui.components.EmptyState
import com.example.diyi2.ui.components.HairlineDivider
import com.example.diyi2.ui.components.PriceText
import com.example.diyi2.ui.components.SimpleTopBar
import com.example.diyi2.ui.components.TextAction
import java.util.Calendar

/**
 * 个人页四个入口的二级页：历史记录 / 喜欢 / 黑名单 / 设置。
 * 和相似页同一套范式：SimpleTopBar + 一块内容区，保证视觉对齐。
 */
@Composable
fun ProfileSectionScreen(state: AppState, entry: ProfileEntry) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        SimpleTopBar(
            title = entryTitle(entry),
            onBack = { state.back() },
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        when (entry) {
            ProfileEntry.History -> HistoryContent(state)
            ProfileEntry.Liked -> LikedContent(state)
            ProfileEntry.Blacklist -> BlacklistContent(state)
            ProfileEntry.Settings -> SettingsContent()
        }
    }
}

private fun entryTitle(entry: ProfileEntry): String = when (entry) {
    ProfileEntry.History -> "历史记录"
    ProfileEntry.Liked -> "喜欢"
    ProfileEntry.Blacklist -> "黑名单"
    ProfileEntry.Settings -> "设置"
}

// ---------------- 历史记录 ----------------

@Composable
private fun HistoryContent(state: AppState) {
    val list = state.historyDishes
    if (list.isEmpty()) {
        EmptyState(
            title = "还没有历史记录",
            hint = "点开任意一道菜，看过的会记在这里",
            modifier = Modifier.fillMaxWidth()
        )
        return
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Dimens.Page, end = Dimens.Page, bottom = 120.dp)
    ) {
        items(list, key = { it.first.id }) { pair ->
            HistoryRow(dish = pair.first, time = pair.second, onOpen = { state.openDetail(pair.first) })
            HairlineDivider()
        }
    }
}

@Composable
private fun HistoryRow(dish: MenuDish, time: Long, onOpen: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DishImage(
            path = dish.image,
            contentDescription = dish.name,
            modifier = Modifier.size(52.dp),
            corner = 10.dp
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                dish.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Spacer(Modifier.height(3.dp))
            Text(
                formatHistoryTime(time),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        PriceText(dish.price)
    }
}

// ---------------- 喜欢 ----------------

@Composable
private fun LikedContent(state: AppState) {
    val list = state.likedDishes
    if (list.isEmpty()) {
        EmptyState(
            title = "还没有喜欢的菜",
            hint = "在菜单里长按图片选「喜欢」，就会收进这里",
            modifier = Modifier.fillMaxWidth()
        )
        return
    }
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Dimens.Page, end = Dimens.Page, top = 4.dp, bottom = 120.dp),
        horizontalArrangement = Arrangement.spacedBy(Dimens.CardGap),
        verticalArrangement = Arrangement.spacedBy(Dimens.RowGap)
    ) {
        items(list, key = { it.id }) { dish ->
            DishCard(dish = dish, state = state)
        }
    }
}

// ---------------- 黑名单 ----------------

@Composable
private fun BlacklistContent(state: AppState) {
    val list = state.blacklistDishes
    if (list.isEmpty()) {
        EmptyState(
            title = "黑名单是空的",
            hint = "长按不想要的菜选「拉黑」，这里就不会再出现",
            modifier = Modifier.fillMaxWidth()
        )
        return
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = Dimens.Page, end = Dimens.Page, bottom = 120.dp)
    ) {
        items(list, key = { it.id }) { dish ->
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DishImage(
                    path = dish.image,
                    contentDescription = dish.name,
                    modifier = Modifier.size(44.dp),
                    corner = 10.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        dish.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        dish.category.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextAction(text = "恢复", onClick = { state.unblacklist(dish.id) })
            }
            HairlineDivider()
        }
    }
}

// ---------------- 设置 ----------------

@Composable
private fun SettingsContent() {
    val context = LocalContext.current
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull() ?: ""
    }

    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.Page)
    ) {
        Spacer(Modifier.height(4.dp))
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(Dimens.CornerPanel),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(Dimens.Hairline, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                SettingRow("外观", "跟随系统深色 / 浅色")
                HairlineDivider()
                SettingRow("数据", "只保存在这台手机上")
                HairlineDivider()
                SettingRow("版本", if (versionName.isEmpty()) "—" else "v$versionName")
            }
        }
        Spacer(Modifier.height(18.dp))
        Text(
            "更多设置项会在后续版本加入",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp)
        )
    }
}

@Composable
private fun SettingRow(title: String, value: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.weight(1f))
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

// ---------------- 时间格式化 ----------------

private fun formatHistoryTime(time: Long): String {
    val now = System.currentTimeMillis()
    val diff = (now - time).coerceAtLeast(0L)
    val minute = 60_000L
    val hour = 60 * minute
    val day = 24 * hour
    return when {
        diff < minute -> "刚刚"
        diff < hour -> "${diff / minute} 分钟前"
        diff < day -> "${diff / hour} 小时前"
        else -> {
            val c = Calendar.getInstance().apply { timeInMillis = time }
            val today = Calendar.getInstance()
            val yesterday = (today.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -1) }
            val sameYear = c.get(Calendar.YEAR) == today.get(Calendar.YEAR)
            when {
                sameDay(c, today) -> "今天 ${hourMinute(c)}"
                sameDay(c, yesterday) -> "昨天 ${hourMinute(c)}"
                sameYear -> "${c.get(Calendar.MONTH) + 1} 月 ${c.get(Calendar.DAY_OF_MONTH)} 日"
                else -> "${c.get(Calendar.YEAR)} 年 ${c.get(Calendar.MONTH) + 1} 月 ${c.get(Calendar.DAY_OF_MONTH)} 日"
            }
        }
    }
}

private fun sameDay(a: Calendar, b: Calendar): Boolean =
    a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

private fun hourMinute(c: Calendar): String {
    val h = c.get(Calendar.HOUR_OF_DAY).toString().padStart(2, '0')
    val m = c.get(Calendar.MINUTE).toString().padStart(2, '0')
    return "$h:$m"
}
