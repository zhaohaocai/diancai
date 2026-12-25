package com.example.diyi2.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.diyi2.ui.components.pressScale

/**
 * 个人页：横滑到最左的一页。
 * 顶部菜单头在进入本页时会整块收起，所以这里自己吃状态栏内边距。
 * 内容默认全部折叠，四个入口各点进一页，避免一进来就是一屏长列表。
 */
@Composable
fun ProfilePage(state: AppState) {
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = Dimens.Page)
    ) {
        Spacer(Modifier.height(18.dp))

        Text(
            "我的",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(18.dp))

        // ---------- 头像 + 陪伴天数 ----------
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Text("🍚", fontSize = 30.sp)
            }
            Spacer(Modifier.width(16.dp))
            Column {
                Text(
                    "已陪伴你 ${state.daysTogether} 天",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    "喜欢、看过、拉黑的菜，都在这里",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(24.dp))

        // ---------- 四个折叠入口 ----------
        EntryCard(
            emoji = "🕘",
            title = "历史记录",
            subtitle = state.historyDishes.size.let {
                if (it == 0) "还没有看过任何菜" else "最近看过 $it 道"
            },
            onClick = { state.openProfileEntry(ProfileEntry.History) }
        )
        Spacer(Modifier.height(10.dp))
        EntryCard(
            emoji = "❤️",
            title = "喜欢",
            subtitle = state.likedDishes.size.let {
                if (it == 0) "还没有喜欢的菜" else "喜欢了 $it 道"
            },
            onClick = { state.openProfileEntry(ProfileEntry.Liked) }
        )
        Spacer(Modifier.height(10.dp))
        EntryCard(
            emoji = "🚫",
            title = "黑名单",
            subtitle = state.blacklistDishes.size.let {
                if (it == 0) "没有拉黑的菜" else "拉黑了 $it 道"
            },
            onClick = { state.openProfileEntry(ProfileEntry.Blacklist) }
        )
        Spacer(Modifier.height(10.dp))
        EntryCard(
            emoji = "⚙️",
            title = "设置",
            subtitle = "更多设置项后续开放",
            onClick = { state.openProfileEntry(ProfileEntry.Settings) }
        )

        // 给悬浮购物点留出空间
        Spacer(Modifier.height(140.dp))
    }
}

/** 个人页入口卡片：圆形图标底 + 标题/说明 + 右侧箭头，按下有轻微回弹。 */
@Composable
private fun EntryCard(
    emoji: String,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .clip(RoundedCornerShape(Dimens.CornerPanel))
            .clickable(interactionSource = interaction, indication = null, onClick = onClick),
        shape = RoundedCornerShape(Dimens.CornerPanel),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(Dimens.Hairline, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // 44 + 20 + 16 + 16 = 96dp，正好和上面头像行的文字左边缘对齐
            Box(
                Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Text(emoji, fontSize = 20.sp)
            }
            Spacer(Modifier.width(20.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                "›",
                fontSize = 22.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
