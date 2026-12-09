package com.kraftstudio.app.data

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class ClipKind { VIDEO, IMAGE }

@Serializable
data class ClipFilter(
    val brightness: Float = 1f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val sepia: Float = 0f,
)

@Serializable
data class Clip(
    val id: String = UUID.randomUUID().toString(),
    val uri: String,
    val kind: ClipKind,
    val name: String,
    val durationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val filter: ClipFilter = ClipFilter(),
) {
    val effectiveEndMs: Long
        get() = if (trimEndMs <= trimStartMs) durationMs else trimEndMs

    val visibleDurationMs: Long
        get() = (effectiveEndMs - trimStartMs).coerceAtLeast(300L)
}

@Serializable
data class TextItem(
    val id: String = UUID.randomUUID().toString(),
    val content: String = "نص جديد",
    val color: String = "#FFFFFF",
    val size: Float = 42f,
    val x: Float = 0.5f,
    val y: Float = 0.5f,
    val startMs: Long = 0L,
    val endMs: Long = 3000L,
)

@Serializable
data class MusicTrack(
    val uri: String,
    val name: String,
    val volume: Float = 0.7f,
)

@Serializable
data class Project(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "مشروعي",
    val updatedAt: Long = System.currentTimeMillis(),
    val width: Int = 720,
    val height: Int = 1280,
    val clips: List<Clip> = emptyList(),
    val texts: List<TextItem> = emptyList(),
    val music: MusicTrack? = null,
) {
    val totalDurationMs: Long
        get() = clips.sumOf { it.visibleDurationMs }
}

data class PlacedClip(val clip: Clip, val startMs: Long, val index: Int)

fun List<Clip>.place(): List<PlacedClip> {
    var acc = 0L
    return mapIndexed { index, clip ->
        val placed = PlacedClip(clip, acc, index)
        acc += clip.visibleDurationMs
        placed
    }
}

fun List<Clip>.at(timeMs: Long): PlacedClip? {
    val placed = place()
    if (placed.isEmpty()) return null
    return placed.firstOrNull { timeMs < it.startMs + it.clip.visibleDurationMs } ?: placed.last()
}
