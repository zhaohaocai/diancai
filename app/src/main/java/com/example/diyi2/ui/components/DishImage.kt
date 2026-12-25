package com.example.diyi2.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * assets 里的菜品照：自己解码 + LruCache，不引 Coil 这类图片库。
 * 预合成相邻页后同时在用三页图（约 20 张），缓存给到 24MB 才不会被反复解码回收。
 */
object DishImageCache {

    private const val MAX_BYTES = 24 * 1024 * 1024

    private val cache = object : LruCache<String, Bitmap>(MAX_BYTES) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    // 卡片图实际显示宽约 570px（174dp），解到 600 就够，多余的像素只烧内存和上传带宽
    suspend fun load(context: Context, path: String, reqWidth: Int = 600): Bitmap? =
        withContext(Dispatchers.IO) {
            cache.get(path)?.let { return@withContext it }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            runCatching {
                context.assets.open(path).use { BitmapFactory.decodeStream(it, null, bounds) }
            }
            var sample = 1
            while (bounds.outWidth > 0 && bounds.outWidth / (sample * 2) >= reqWidth) sample *= 2

            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val bmp = runCatching {
                context.assets.open(path).use { BitmapFactory.decodeStream(it, null, opts) }
            }.getOrNull() ?: return@withContext null
            cache.put(path, bmp)
            bmp
        }
}

@Composable
fun DishImage(
    path: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    corner: Dp = 16.dp
) {
    val context = LocalContext.current
    var bitmap by remember(path) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }
    LaunchedEffect(path) {
        bitmap = DishImageCache.load(context, path)?.asImageBitmap()
    }
    // 淡入只留 90ms：横滑时一屏七张图同时淡入，时间越长离屏合成帧越多，手感就越沉
    val alpha by animateFloatAsState(
        targetValue = if (bitmap != null) 1f else 0f,
        animationSpec = tween(durationMillis = 90),
        label = "fade"
    )
    Box(
        modifier
            .clip(RoundedCornerShape(corner))
            .background(MaterialTheme.colorScheme.surfaceVariant)
    ) {
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { this.alpha = alpha }
            )
        }
    }
}
