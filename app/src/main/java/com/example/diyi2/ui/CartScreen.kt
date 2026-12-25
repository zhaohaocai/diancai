package com.example.diyi2.ui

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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.diyi2.ui.components.DishImage
import com.example.diyi2.ui.components.EmptyState
import com.example.diyi2.ui.components.HairlineDivider
import com.example.diyi2.ui.components.PriceText
import com.example.diyi2.ui.components.SimpleTopBar
import com.example.diyi2.ui.components.Stepper
import com.example.diyi2.ui.components.TextAction

/**
 * 购物单：只放菜和钱，不放食材。
 * 食材清单藏在右上角「所需食材 ›」，点进去才看。
 */
@Composable
fun CartScreen(state: AppState) {
    val lines = state.cartLines

    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            SimpleTopBar(
                title = "购物单",
                onBack = { state.back() },
                modifier = Modifier.padding(horizontal = 12.dp),
                action = {
                    TextAction(
                        text = "所需食材 ›",
                        onClick = { state.openIngredients() },
                        enabled = lines.isNotEmpty()
                    )
                }
            )

            if (lines.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        EmptyState(
                            title = "还没点菜",
                            hint = "回菜单挑几道，价格会自动算在这里"
                        )
                        Button(
                            onClick = { state.openMenu() },
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp)
                        ) { Text("去点菜") }
                    }
                }
            } else {
                LazyColumn(
                    Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = Dimens.Page, end = Dimens.Page, bottom = 130.dp)
                ) {
                    items(lines, key = { it.dish.id }) { line ->
                        CartRow(
                            name = line.dish.name,
                            image = line.dish.image,
                            price = line.dish.price,
                            qty = line.qty,
                            onOpen = { state.openDetail(line.dish) },
                            onMinus = { state.dec(line.dish.id) },
                            onPlus = { state.inc(line.dish.id) },
                            onDelete = { state.remove(line.dish.id) }
                        )
                        HairlineDivider()
                    }
                }
            }
        }

        if (lines.isNotEmpty()) {
            BottomSummary(
                total = state.cartTotal,
                count = state.cartCount,
                onClear = { state.clearCart() },
                onContinue = { state.openMenu() },
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
private fun CartRow(
    name: String,
    image: String,
    price: Int,
    qty: Int,
    onOpen: () -> Unit,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        DishImage(
            path = image,
            contentDescription = name,
            modifier = Modifier
                .size(64.dp)
                .clickable(onClick = onOpen),
            corner = 12.dp
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1
            )
            Spacer(Modifier.height(3.dp))
            PriceText(price)
        }
        Stepper(qty = qty, onMinus = onMinus, onPlus = onPlus)
        Spacer(Modifier.width(4.dp))
        Box(
            Modifier
                .size(28.dp)
                .clip(RoundedCornerShape(8.dp))
                .clickable(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Text("×", fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun BottomSummary(
    total: Int,
    count: Int,
    onClear: () -> Unit,
    onContinue: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        shadowElevation = 14.dp
    ) {
        Column(
            Modifier
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "共 $count 道菜",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    PriceText(total, big = true)
                }
                OutlinedButton(
                    onClick = onClear,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp)
                ) { Text("清空") }
                Spacer(Modifier.width(10.dp))
                Button(
                    onClick = onContinue,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text("继续点菜", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
