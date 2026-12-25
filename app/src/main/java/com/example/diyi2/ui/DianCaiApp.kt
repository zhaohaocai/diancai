package com.example.diyi2.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

/**
 * 路由就用一个 when，页面数量还没多到需要导航库。
 */
@Composable
fun DianCaiApp() {
    val context = LocalContext.current
    val state = remember { AppState(context) }
    val snackbar = remember { SnackbarHostState() }

    val message = state.message
    LaunchedEffect(message) {
        if (message == null) return@LaunchedEffect
        // 先显示完再清空，否则 key 变了协程被取消，提示永远不出现
        snackbar.showSnackbar(message)
        state.messageShown()
    }

    BackHandler(enabled = state.screen != Screen.Menu) { state.back() }

    // 根 Surface 同时提供背景色和默认内容色。只用 Box.background 时，
    // 未显式指定 color 的 Text 会回退为默认黑色，深色模式下就看不见。
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground
    ) {
        Box(Modifier.fillMaxSize()) {
            when (val screen = state.screen) {
                Screen.Menu -> MenuScreen(state)
                is Screen.Detail -> DishDetailScreen(state, screen.dishId) { state.back() }
                is Screen.Similar -> SimilarScreen(state, screen.targetId) { state.back() }
                is Screen.ProfilePage -> ProfileSectionScreen(state, screen.entry)
                Screen.Cart -> CartScreen(state)
                Screen.Ingredients -> IngredientScreen(state)
            }

            SnackbarHost(
                hostState = snackbar,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 20.dp, start = 16.dp, end = 16.dp)
            )
        }
    }
}
