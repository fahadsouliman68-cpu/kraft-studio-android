package com.kraftstudio.app.util

import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever

object MediaMeta {

    data class Info(
        val durationMs: Long,
        val width: Int,
        val height: Int,
    )

    fun readVideo(path: String): Info {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(path)
            val duration = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 3000L
            val width = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull() ?: 720
            val height = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull() ?: 1280
            Info(duration.coerceAtLeast(500L), width, height)
        } catch (err: Exception) {
            Info(3000L, 720, 1280)
        } finally {
            runCatching { retriever.release() }
        }
    }

    fun readImage(path: String): Info {
        val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, options)
        val width = if (options.outWidth > 0) options.outWidth else 720
        val height = if (options.outHeight > 0) options.outHeight else 1280
        return Info(3000L, width, height)
    }
}
