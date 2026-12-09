package com.kraftstudio.app.export

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.kraftstudio.app.data.ClipKind
import com.kraftstudio.app.data.Project
import com.kraftstudio.app.media.Filters
import java.io.File

@UnstableApi
class ExportJob internal constructor(
    val outputFile: File,
    private val transformer: Transformer,
) {
    fun progress(): Float {
        val holder = ProgressHolder()
        val state = transformer.getProgress(holder)
        return if (state == Transformer.PROGRESS_STATE_AVAILABLE) holder.progress / 100f else 0f
    }

    fun cancel() {
        runCatching { transformer.cancel() }
    }
}

@UnstableApi
object Exporter {

    fun start(
        context: Context,
        project: Project,
        onDone: (File) -> Unit,
        onError: (String) -> Unit,
    ): ExportJob {
        val dir = File(context.getExternalFilesDir(null), "exports").apply { mkdirs() }
        val file = File(dir, "kraft-${System.currentTimeMillis()}.mp4")

        val transformer = Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .addListener(
                object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        onDone(file)
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException,
                    ) {
                        onError(exportException.message ?: "export failed")
                    }
                }
            )
            .build()

        transformer.start(buildComposition(project), file.absolutePath)
        return ExportJob(file, transformer)
    }

    fun buildComposition(project: Project): Composition {
        val items = project.clips.map { clip ->
            val builder = MediaItem.Builder().setUri(Uri.parse(clip.uri))
            if (clip.kind == ClipKind.VIDEO) {
                builder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.trimStartMs)
                        .setEndPositionMs(clip.effectiveEndMs)
                        .build()
                )
            } else {
                builder.setImageDurationMs(clip.visibleDurationMs)
            }

            val effects = Effects(emptyList(), Filters.effectsFor(clip.filter))

            EditedMediaItem.Builder(builder.build())
                .setEffects(effects)
                .setFrameRate(30)
                .build()
        }

        val sequence = EditedMediaItemSequence.Builder(items).build()
        return Composition.Builder(sequence).build()
    }
}
