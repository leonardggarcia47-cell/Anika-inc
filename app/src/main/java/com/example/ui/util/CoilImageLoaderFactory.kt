package com.example.ui.util

import android.content.Context
import android.os.Build.VERSION.SDK_INT
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import coil.ImageLoader
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.disk.DiskCache
import coil.memory.MemoryCache

object CoilImageLoaderFactory {
    @Volatile
    private var singletonLoader: ImageLoader? = null

    fun getLoader(context: Context): ImageLoader {
        return singletonLoader ?: synchronized(this) {
            singletonLoader ?: buildLoader(context.applicationContext).also { singletonLoader = it }
        }
    }

    private fun buildLoader(appContext: Context): ImageLoader {
        return ImageLoader.Builder(appContext)
            .components {
                if (SDK_INT >= 28) {
                    add(ImageDecoderDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .memoryCache {
                MemoryCache.Builder(appContext)
                    .maxSizePercent(0.25)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    .directory(appContext.cacheDir.resolve("anika_visual_worlds_image_cache"))
                    .maxSizeBytes(100L * 1024 * 1024) // 100 MB cache for animated visual worlds
                    .build()
            }
            .crossfade(true)
            .respectCacheHeaders(false)
            .build()
    }
}

@Composable
fun rememberAnikaImageLoader(): ImageLoader {
    val context = LocalContext.current
    return remember(context) {
        CoilImageLoaderFactory.getLoader(context)
    }
}
