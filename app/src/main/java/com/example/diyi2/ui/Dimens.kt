package com.example.diyi2.ui

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * 全局尺寸常量：所有页面从这里取数，不再各写各的。
 * 页边 16、卡片间距 12/18、圆角 16/20/24、细线 0.5。
 */
object Dimens {
    val Page: Dp = 16.dp
    val CardGap: Dp = 12.dp
    val RowGap: Dp = 18.dp
    val Hairline: Dp = 0.5.dp

    val CornerCard: Dp = 16.dp
    val CornerPanel: Dp = 20.dp
    val CornerSheet: Dp = 24.dp
    val CornerControl: Dp = 14.dp

    val FabSize: Dp = 56.dp
    val TopBar: Dp = 40.dp
    val Thumb: Dp = 64.dp
}
