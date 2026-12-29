package com.axonix.app.core

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Small in-memory cache for application icons loaded from PackageManager. */
object AppIconLoader {

    private val cache = LruCache<String, ImageBitmap>(80)

    fun cached(packageName: String): ImageBitmap? = cache.get(packageName)

    suspend fun load(context: Context, packageName: String): ImageBitmap? {
        cache.get(packageName)?.let { return it }
        return withContext(Dispatchers.IO) {
            cache.get(packageName) ?: try {
                val drawable = context.packageManager.getApplicationIcon(packageName)
                val bitmap = drawable.toBitmap(
                    width = ICON_SIZE_PX,
                    height = ICON_SIZE_PX,
                    config = Bitmap.Config.ARGB_8888,
                ).asImageBitmap()
                cache.put(packageName, bitmap)
                bitmap
            } catch (_: Throwable) {
                null
            }
        }
    }

    private const val ICON_SIZE_PX = 96
}
