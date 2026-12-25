package com.example.diyi2.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.diyi2.domain.MergedIngredient
import com.example.diyi2.ui.components.EmptyState
import com.example.diyi2.ui.components.HairlineDivider
import com.example.diyi2.ui.components.SimpleTopBar
import com.example.diyi2.ui.components.TextAction

/**
 * 所需食材：从购物单二级进来。
 * 同名食材合并，买一样勾一样，勾过的整行灰掉。
 */
@Composable
fun IngredientScreen(state: AppState) {
    val merged = state.mergedIngredients
    val names = merged.map { it.name }
    val allBought = names.isNotEmpty() && names.all { it in state.bought }

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
    ) {
        SimpleTopBar(
            title = "所需食材",
            onBack = { state.back() },
            modifier = Modifier.padding(horizontal = 12.dp),
            action = {
                if (names.isNotEmpty()) {
                    TextAction(
                        text = if (allBought) "全部取消" else "全部勾选",
                        onClick = { state.setAllBought(names, !allBought) }
                    )
                }
            }
        )

        if (merged.isEmpty()) {
            EmptyState(
                title = "还没有要买的",
                hint = "购物单里点了菜，这里会自动列出所有食材"
            )
            return@Column
        }

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Dimens.Page, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "${state.cartCount} 道菜 · ${merged.size} 样食材",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                "已买 ${names.count { it in state.bought }} / ${names.size}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        LazyColumn(
            Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 12.dp, end = Dimens.Page, bottom = 32.dp)
        ) {
            items(merged, key = { it.name }) { ing ->
                IngredientRow(
                    ing = ing,
                    checked = ing.name in state.bought,
                    onToggle = { state.toggleBought(ing.name) }
                )
                HairlineDivider(Modifier.padding(start = 44.dp))
            }
        }
    }
}

@Composable
private fun IngredientRow(
    ing: MergedIngredient,
    checked: Boolean,
    onToggle: () -> Unit
) {
    // 已买只降低文字存在感，不再用删除线把中文和用量切开。
    val nameColor = if (checked) {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val amountColor = if (checked) {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.58f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = checked,
            onCheckedChange = { onToggle() },
            colors = CheckboxDefaults.colors(
                checkedColor = MaterialTheme.colorScheme.primary,
                uncheckedColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
            )
        )
        Column(Modifier.weight(1f)) {
            Text(
                ing.name,
                style = MaterialTheme.typography.bodyLarge,
                color = nameColor
            )
            Spacer(Modifier.height(1.dp))
            Text(
                ing.amountText,
                style = MaterialTheme.typography.labelSmall,
                color = amountColor
            )
        }
        Spacer(Modifier.height(0.dp))
    }
}
