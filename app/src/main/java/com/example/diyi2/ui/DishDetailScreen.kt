package com.example.diyi2.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.diyi2.model.MenuDish
import com.example.diyi2.ui.components.DishImage
import com.example.diyi2.ui.components.HairlineDivider
import com.example.diyi2.ui.components.PriceText
import com.example.diyi2.ui.components.Stepper
import com.example.diyi2.ui.components.TagChip

/**
 * 详情页：大图通栏 + 浮层返回，内容卡向上盖住图片底边。
 * 底部固定加购条，已在购物单里就变成数量加减。
 */
@Composable
fun DishDetailScreen(state: AppState, dishId: String, onBack: () -> Unit) {
    val dish: MenuDish = state.byId[dishId] ?: return
    val qty = state.qtyOf(dish.id)

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Box {
                DishImage(
                    path = dish.image,
                    contentDescription = dish.name,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 11f),
                    corner = 0.dp
                )
                Box(
                    Modifier
                        .statusBarsPadding()
                        .padding(start = 12.dp, top = 8.dp)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.32f))
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Text("←", color = Color.White, fontSize = 21.sp)
                }
            }

            Column(
                Modifier
                    .offset(y = (-24).dp)
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(MaterialTheme.colorScheme.background)
                    .padding(horizontal = 20.dp)
            ) {
                Spacer(Modifier.height(22.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        dish.name,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    PriceText(dish.price, big = true)
                }
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    dish.tags.forEach { TagChip(it) }
                    Text(
                        "${dish.cookMinutes} 分钟",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (dish.intro.isNotBlank()) {
                    Spacer(Modifier.height(14.dp))
                    Text(
                        dish.intro,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(Modifier.height(26.dp))
                SectionTitle("需要这些")
                Spacer(Modifier.height(4.dp))
                dish.ingredients.forEach { ing ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            ing.name,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            ing.amount,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    HairlineDivider()
                }

                if (dish.steps.isNotEmpty()) {
                    Spacer(Modifier.height(26.dp))
                    SectionTitle("做法")
                    Spacer(Modifier.height(12.dp))
                    dish.steps.forEachIndexed { index, step ->
                        Row(Modifier.padding(bottom = 12.dp)) {
                            Box(
                                Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.10f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    "${index + 1}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Text(
                                step,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(Modifier.height(140.dp))
            }
        }

        AddBar(
            dish = dish,
            qty = qty,
            onAdd = { state.add(dish.id) },
            onMinus = { state.dec(dish.id) },
            onPlus = { state.inc(dish.id) },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold
    )
}

@Composable
private fun AddBar(
    dish: MenuDish,
    qty: Int,
    onAdd: () -> Unit,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 14.dp
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    if (qty > 0) "已选 $qty 份" else "单价",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                PriceText(dish.price * maxOf(qty, 1), big = true)
            }
            Spacer(Modifier.weight(1f))
            if (qty == 0) {
                Button(
                    onClick = onAdd,
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 26.dp, vertical = 14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("+ 加入购物单", style = MaterialTheme.typography.labelLarge)
                }
            } else {
                Stepper(qty = qty, onMinus = onMinus, onPlus = onPlus)
            }
        }
    }
}
