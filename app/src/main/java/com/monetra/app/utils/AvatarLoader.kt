package com.monetra.app.utils

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import com.google.firebase.storage.FirebaseStorage
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.isVisible
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Loads the profile photo from Firebase Storage straight into memory. There is deliberately no disk cache
 * (no Glide/Coil): the photo is never kept as a local file.
 */
@Singleton
class AvatarLoader @Inject constructor(private val storage: FirebaseStorage) {
    private val cache = LruCache<String, Bitmap>(4)

    suspend fun load(url: String): Bitmap? {
        if (url.isBlank()) return null
        cache.get(url)?.let { return it }
        return withContext(Dispatchers.IO) {
            runCatching {
                val bytes = storage.getReferenceFromUrl(url).getBytes(MAX_BYTES).await()
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()?.also { cache.put(url, it) }
        }
    }

    fun clear() = cache.evictAll()

    /** Shows the photo in [image] once loaded; until then (or when there is none) the name's initial in [initial]. */
    fun bind(scope: CoroutineScope, url: String, name: String, image: ImageView, initial: TextView): Job {
        initial.text = name.trim().take(1).uppercase().ifEmpty { "M" }
        initial.isVisible = true; image.isVisible = false
        return scope.launch {
            val bmp = load(url) ?: return@launch
            image.setImageBitmap(bmp); image.isVisible = true; initial.isVisible = false
        }
    }

    private companion object { const val MAX_BYTES = 4L * 1024 * 1024 }
}
