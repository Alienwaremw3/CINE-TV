package com.cinetv.app.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.widget.ImageView
import com.cinetv.app.R
import com.cinetv.app.data.ArchiveClient
import java.lang.ref.WeakReference
import java.util.concurrent.Executors

/** Cargador mínimo de carátulas con caché en memoria y sin retener vistas. */
object ImageLoader {
    private val executor = Executors.newFixedThreadPool(3)
    private val main = Handler(Looper.getMainLooper())
    private val cache = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 1024 / 8).toInt()
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount / 1024
    }

    fun load(url: String, view: ImageView) {
        view.tag = url
        val cached = cache.get(url)
        if (cached != null) {
            view.setImageBitmap(cached)
            return
        }
        view.setImageResource(R.drawable.logo_mark)
        val target = WeakReference(view)
        executor.execute {
            // Si la carátula falla, queda el logotipo como reemplazo.
            val bitmap = runCatching { download(url) }.getOrNull() ?: return@execute
            cache.put(url, bitmap)
            main.post {
                val current = target.get()
                if (current != null && current.tag == url) current.setImageBitmap(bitmap)
            }
        }
    }

    private fun download(url: String): Bitmap? {
        val connection = ArchiveClient.open(url)
        return try {
            val bytes = connection.inputStream.use { it.readBytes() }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= 400) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
        } finally {
            connection.disconnect()
        }
    }
}
