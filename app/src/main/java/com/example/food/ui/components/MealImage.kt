package com.example.food.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.food.core.util.MealImageEncoder
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private object MealImageBitmapCache {
    private val maxBytes = (Runtime.getRuntime().maxMemory() / 8).toInt()
    private val cache = object : LruCache<String, Bitmap>(maxBytes) {
        override fun sizeOf(key: String, bitmap: Bitmap): Int =
            bitmap.byteCount
    }

    fun get(key: String): Bitmap? = cache.get(key)

    fun put(key: String, bitmap: Bitmap) {
        if (key.isNotBlank() && !cache.snapshot().containsKey(key)) {
            cache.put(key, bitmap)
        }
    }
}

/**
 * Renders a meal photo from Firestore base64 [imageData], optional [imageUrl],
 * or a local placeholder when neither is available.
 */
@Composable
fun MealImage(
    imageData: String?,
    imageUrl: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val decodedBitmap by produceState<Bitmap?>(initialValue = null, imageData) {
        value = null
        value = imageData?.let { data ->
            MealImageBitmapCache.get(data) ?: withContext(Dispatchers.IO) {
                MealImageEncoder.decodeBase64Bitmap(data)?.also {
                    MealImageBitmapCache.put(data, it)
                }
            }
        }
    }

    val bitmap = decodedBitmap
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
        return
    }

    var urlFailed by remember(imageUrl) { mutableStateOf(false) }
    if (!imageUrl.isNullOrBlank() && !urlFailed) {
        AsyncImage(
            model = imageUrl,
            contentDescription = contentDescription,
            contentScale = contentScale,
            onError = { urlFailed = true },
            modifier = modifier
        )
        return
    }

    MealImagePlaceholder(modifier = modifier)
}

@Composable
fun MealImagePlaceholder(modifier: Modifier = Modifier) {
    val colorScheme = MaterialTheme.colorScheme
    Box(
        modifier = modifier.background(colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Restaurant,
            contentDescription = null,
            tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(32.dp)
        )
    }
}
