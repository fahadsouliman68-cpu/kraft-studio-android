package com.kraftstudio.app.ui

import android.content.Intent
import android.graphics.BitmapFactory
import android.media.MediaPlayer
import android.net.Uri
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.FileProvider
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.kraftstudio.app.data.Clip
import com.kraftstudio.app.data.ClipFilter
import com.kraftstudio.app.data.ClipKind
import com.kraftstudio.app.data.MusicTrack
import com.kraftstudio.app.data.PlacedClip
import com.kraftstudio.app.data.Project
import com.kraftstudio.app.data.ProjectStore
import com.kraftstudio.app.data.TextItem
import com.kraftstudio.app.data.at
import com.kraftstudio.app.data.place
import com.kraftstudio.app.export.ExportJob
import com.kraftstudio.app.export.Exporter
import com.kraftstudio.app.media.Filters
import com.kraftstudio.app.ui.theme.KraftColors
import com.kraftstudio.app.util.MediaMeta
import kotlinx.coroutines.delay
import java.io.File
import java.util.UUID

@OptIn(UnstableApi::class)
@Composable
fun EditorScreen(initial: Project, store: ProjectStore, onBack: () -> Unit) {
    val context = LocalContext.current

    var project by remember { mutableStateOf(initial) }
    var selectedClipId by remember { mutableStateOf(initial.clips.firstOrNull()?.id) }
    var selectedTextId by remember { mutableStateOf<String?>(null) }
    var tool by remember { mutableStateOf(Tool.MEDIA) }
    var timeMs by remember { mutableLongStateOf(0L) }
    var playing by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf<String?>(null) }
    var exportJob by remember { mutableStateOf<ExportJob?>(null) }
    var exportProgress by remember { mutableFloatStateOf(0f) }
    var exportFile by remember { mutableStateOf<File?>(null) }
    var exportError by remember { mutableStateOf<String?>(null) }

    val undoStack = remember { mutableStateListOf<Project>() }
    val redoStack = remember { mutableStateListOf<Project>() }

    val totalMs = project.totalDurationMs
    val placed = remember(project.clips) { project.clips.place() }
    val active: PlacedClip? = remember(placed, timeMs) { project.clips.at(timeMs) }
    val selectedClip = project.clips.firstOrNull { it.id == selectedClipId }
    val selectedText = project.texts.firstOrNull { it.id == selectedTextId }

    fun update(block: (Project) -> Project) {
        undoStack.add(project)
        if (undoStack.size > 50) undoStack.removeAt(0)
        redoStack.clear()
        project = block(project)
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        redoStack.add(project)
        project = undoStack.removeAt(undoStack.lastIndex)
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        undoStack.add(project)
        project = redoStack.removeAt(redoStack.lastIndex)
    }

    LaunchedEffect(project) {
        delay(700)
        runCatching { store.save(project) }
    }

    LaunchedEffect(playing, totalMs) {
        if (!playing || totalMs <= 0) return@LaunchedEffect
        val start = SystemClock.elapsedRealtime() - timeMs
        while (true) {
            delay(33)
            val next = SystemClock.elapsedRealtime() - start
            timeMs = next.coerceAtMost(totalMs)
            if (timeMs >= totalMs) {
                playing = false
                break
            }
        }
    }

    val player = remember { ExoPlayer.Builder(context).build() }
    DisposableEffect(Unit) {
        onDispose { player.release() }
    }

    val musicPlayer = remember { MediaPlayer() }
    DisposableEffect(Unit) {
        onDispose { runCatching { musicPlayer.release() } }
    }

    LaunchedEffect(active?.clip?.id, active?.clip?.filter) {
        runCatching {
            player.setVideoEffects(Filters.effectsFor(active?.clip?.filter ?: ClipFilter()))
        }
    }

    LaunchedEffect(active?.clip?.id) {
        val placedClip = active ?: return@LaunchedEffect
        val clip = placedClip.clip
        if (clip.kind != ClipKind.VIDEO) {
            player.stop()
            return@LaunchedEffect
        }
        val item = MediaItem.Builder()
            .setUri(Uri.parse(clip.uri))
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(clip.trimStartMs)
                    .setEndPositionMs(clip.effectiveEndMs)
                    .build()
            )
            .build()
        player.setMediaItem(item)
        player.prepare()
        player.seekTo((timeMs - placedClip.startMs).coerceAtLeast(0L))
        player.playWhenReady = playing
    }

    LaunchedEffect(playing) {
        player.playWhenReady = playing
    }

    LaunchedEffect(project.music?.uri) {
        runCatching {
            musicPlayer.reset()
            project.music?.let { music ->
                musicPlayer.setDataSource(music.uri)
                musicPlayer.isLooping = true
                musicPlayer.prepare()
                musicPlayer.setVolume(music.volume, music.volume)
            }
        }
    }

    LaunchedEffect(playing, project.music?.uri) {
        if (project.music == null) return@LaunchedEffect
        runCatching {
            if (playing) {
                if (!musicPlayer.isPlaying) musicPlayer.start()
            } else {
                musicPlayer.pause()
            }
        }
    }

    LaunchedEffect(project.music?.volume) {
        val volume = project.music?.volume ?: return@LaunchedEffect
        runCatching { musicPlayer.setVolume(volume, volume) }
    }

    LaunchedEffect(exportJob) {
        val job = exportJob ?: return@LaunchedEffect
        while (exportJob === job) {
            exportProgress = job.progress()
            delay(300)
        }
    }

    fun seekTo(value: Long) {
        timeMs = value.coerceIn(0L, totalMs)
        val current = project.clips.at(timeMs) ?: return
        if (current.clip.kind == ClipKind.VIDEO) {
            runCatching { player.seekTo((timeMs - current.startMs).coerceAtLeast(0L)) }
        }
    }

    fun split() {
        val current = project.clips.at(timeMs)
        if (current == null) {
            notice = "لا يوجد مقطع عند المؤشر."
            return
        }
        val local = timeMs - current.startMs
        if (local < 200 || current.clip.visibleDurationMs - local < 200) {
            notice = "ضع المؤشر داخل المقطع، بعيدًا عن الحواف."
            return
        }
        val cut = current.clip.trimStartMs + local
        val first = current.clip.copy(trimEndMs = cut)
        val second = current.clip.copy(
            id = UUID.randomUUID().toString(),
            trimStartMs = cut,
            trimEndMs = 0L,
        )
        update { p ->
            p.copy(
                clips = p.clips.flatMap {
                    if (it.id == current.clip.id) listOf(first, second) else listOf(it)
                }
            )
        }
        selectedClipId = second.id
        notice = "تم تقسيم المقطع."
    }

    fun moveClip(direction: Int) {
        val clip = selectedClip ?: return
        val index = project.clips.indexOfFirst { it.id == clip.id }
        val target = index + direction
        if (index < 0 || target < 0 || target >= project.clips.size) return
        update { p ->
            val clips = p.clips.toMutableList()
            val moved = clips.removeAt(index)
            clips.add(target, moved)
            p.copy(clips = clips)
        }
    }

    fun addText() {
        val item = TextItem(startMs = timeMs, endMs = timeMs + 3000)
        update { it.copy(texts = it.texts + item) }
        selectedTextId = item.id
        tool = Tool.TEXT
    }

    fun startExport() {
        if (project.clips.isEmpty()) return
        exportError = null
        exportFile = null
        exportProgress = 0f
        runCatching {
            exportJob = Exporter.start(
                context = context,
                project = project,
                onDone = { file ->
                    exportFile = file
                    exportProgress = 1f
                    exportJob = null
                },
                onError = { message ->
                    exportError = message
                    exportJob = null
                },
            )
        }.onFailure { exportError = it.message }
    }

    fun share(file: File) {
        runCatching {
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "video/mp4"
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "مشاركة الفيديو"))
        }
    }

    val pickMedia = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(10)
    ) { uris ->
        if (uris.isEmpty()) return@rememberLauncherForActivityResult
        var width = project.width
        var height = project.height
        val added = mutableListOf<Clip>()
        uris.forEach { uri ->
            val type = context.contentResolver.getType(uri) ?: ""
            val kind = if (type.startsWith("image")) ClipKind.IMAGE else ClipKind.VIDEO
            val imported = store.importMedia(uri) ?: return@forEach
            val (path, name) = imported
            val info = if (kind == ClipKind.VIDEO) MediaMeta.readVideo(path) else MediaMeta.readImage(path)
            if (project.clips.isEmpty() && added.isEmpty()) {
                val ratio = info.width.toFloat() / info.height.toFloat().coerceAtLeast(1f)
                if (ratio >= 1f) {
                    width = 1280
                    height = (1280 / ratio).toInt()
                } else {
                    height = 1280
                    width = (1280 * ratio).toInt()
                }
            }
            added.add(
                Clip(
                    uri = path,
                    kind = kind,
                    name = name,
                    durationMs = info.durationMs,
                    trimEndMs = info.durationMs,
                )
            )
        }
        if (added.isNotEmpty()) {
            update { p -> p.copy(width = width, height = height, clips = p.clips + added) }
            selectedClipId = added.first().id
            tool = Tool.CLIP
        }
    }

    val pickMusic = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val imported = store.importMedia(uri) ?: return@rememberLauncherForActivityResult
        update { p ->
            p.copy(music = MusicTrack(uri = imported.first, name = imported.second, volume = 0.7f))
        }
        tool = Tool.MUSIC
    }

    LaunchedEffect(notice) {
        if (notice != null) {
            delay(3000)
            notice = null
        }
    }

    val panelContent: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier.background(KraftColors.Panel)) {
            notice?.let {
                Text(
                    it,
                    color = KraftColors.Accent,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(12.dp),
                )
            }
            ToolPanelContent(
                tool = tool,
                project = project,
                timeMs = timeMs,
                selectedClip = selectedClip,
                selectedText = selectedText,
                exportProgress = exportProgress,
                exporting = exportJob != null,
                exportedFile = exportFile,
                exportError = exportError,
                onPickMedia = {
                    pickMedia.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                },
                onSelectClip = { selectedClipId = it },
                onUpdateClip = { updated ->
                    update { p -> p.copy(clips = p.clips.map { if (it.id == updated.id) updated else it }) }
                },
                onSplit = { split() },
                onMoveClip = { moveClip(it) },
                onDeleteClip = {
                    val target = selectedClip
                    if (target != null) {
                        update { p -> p.copy(clips = p.clips.filterNot { it.id == target.id }) }
                        selectedClipId = project.clips.firstOrNull { it.id != target.id }?.id
                    }
                },
                onAddText = { addText() },
                onSelectText = { selectedTextId = it },
                onUpdateText = { updated ->
                    update { p -> p.copy(texts = p.texts.map { if (it.id == updated.id) updated else it }) }
                },
                onDeleteText = {
                    val target = selectedText
                    if (target != null) {
                        update { p -> p.copy(texts = p.texts.filterNot { it.id == target.id }) }
                        selectedTextId = null
                    }
                },
                onPickMusic = { pickMusic.launch(arrayOf("audio/*")) },
                onMusicVolume = { volume ->
                    update { p -> p.copy(music = p.music?.copy(volume = volume)) }
                },
                onRemoveMusic = { update { p -> p.copy(music = null) } },
                onExport = { startExport() },
                onShare = { exportFile?.let { share(it) } },
                onCancelExport = {
                    exportJob?.cancel()
                    exportJob = null
                },
            )
        }
    }

    val stageContent: @Composable (Modifier) -> Unit = { modifier ->
        Column(modifier.background(KraftColors.Bg2)) {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                IconAction("<", enabled = true) { onBack() }
                IconAction("u", enabled = undoStack.isNotEmpty()) { undo() }
                IconAction("r", enabled = redoStack.isNotEmpty()) { redo() }
                Text(
                    project.name,
                    color = KraftColors.Text,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Text("حفظ تلقائي", color = KraftColors.Muted, fontSize = 10.sp)
            }

            PreviewBox(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                project = project,
                active = active,
                timeMs = timeMs,
                player = player,
            )

            Row(
                Modifier.fillMaxWidth().padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(KraftColors.Brand)
                        .clickable {
                            if (totalMs > 0) {
                                if (!playing && timeMs >= totalMs) timeMs = 0
                                playing = !playing
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(if (playing) "||" else ">", color = KraftColors.Bg, fontSize = 14.sp)
                }
                Spacer(Modifier.width(12.dp))
                Text(
                    "${formatTime(timeMs)} / ${formatTime(totalMs)}",
                    color = KraftColors.Muted,
                    fontSize = 12.sp,
                )
            }

            TimelineView(
                placed = placed,
                timeMs = timeMs,
                selectedClipId = selectedClipId,
                onSelect = { selectedClipId = it },
                onSeek = { seekTo(it) },
            )
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize().background(KraftColors.Bg)) {
        if (maxWidth > 840.dp) {
            Row(Modifier.fillMaxSize()) {
                ToolRail(tool = tool, horizontal = false) { tool = it }
                panelContent(Modifier.width(330.dp).fillMaxHeight())
                stageContent(Modifier.weight(1f).fillMaxHeight())
            }
        } else {
            Column(Modifier.fillMaxSize()) {
                stageContent(Modifier.weight(1f).fillMaxWidth())
                panelContent(Modifier.fillMaxWidth().heightIn(max = 300.dp))
                ToolRail(tool = tool, horizontal = true) { tool = it }
            }
        }
    }
}

@Composable
private fun IconAction(glyph: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(KraftColors.Panel)
            .border(1.dp, KraftColors.Line, RoundedCornerShape(9.dp))
            .clickable(enabled = enabled) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(glyph, color = if (enabled) KraftColors.Text else KraftColors.Muted, fontSize = 15.sp)
    }
}

@Composable
private fun ToolRail(tool: Tool, horizontal: Boolean, onSelect: (Tool) -> Unit) {
    if (horizontal) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(KraftColors.Panel)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Tool.entries.forEach { entry ->
                ToolButton(entry, entry == tool) { onSelect(entry) }
            }
        }
    } else {
        Column(
            Modifier
                .width(80.dp)
                .fillMaxHeight()
                .background(KraftColors.Panel)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Tool.entries.forEach { entry ->
                ToolButton(entry, entry == tool) { onSelect(entry) }
            }
        }
    }
}

@Composable
private fun ToolButton(entry: Tool, selected: Boolean, onClick: () -> Unit) {
    Column(
        Modifier
            .width(62.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) KraftColors.BrandSoft else Color.Transparent)
            .border(
                1.dp,
                if (selected) KraftColors.Brand.copy(alpha = 0.35f) else Color.Transparent,
                RoundedCornerShape(12.dp),
            )
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            entry.glyph,
            color = if (selected) KraftColors.Brand else KraftColors.Muted,
            fontSize = 18.sp,
        )
        Text(
            entry.label,
            color = if (selected) KraftColors.Brand else KraftColors.Muted,
            fontSize = 11.sp,
        )
    }
}

@Composable
private fun PreviewBox(
    modifier: Modifier,
    project: Project,
    active: PlacedClip?,
    timeMs: Long,
    player: ExoPlayer,
) {
    val bitmap = remember(active?.clip?.id) {
        active?.clip?.takeIf { it.kind == ClipKind.IMAGE }?.let { BitmapFactory.decodeFile(it.uri) }
    }

    Box(modifier.padding(10.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(project.width.toFloat() / project.height.toFloat().coerceAtLeast(1f))
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            when {
                active?.clip?.kind == ClipKind.VIDEO -> AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = false
                            this.player = player
                        }
                    },
                    modifier = Modifier.fillMaxSize(),
                )

                bitmap != null -> Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                )

                else -> Text("أضف مقطعًا للبدء", color = KraftColors.Muted, fontSize = 12.sp)
            }

            val visibleTexts = project.texts.filter { timeMs in it.startMs..it.endMs }
            if (visibleTexts.isNotEmpty()) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    visibleTexts.forEach { item ->
                        Text(
                            text = item.content,
                            color = parseColor(item.color),
                            fontSize = item.size.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .offset(
                                    x = maxWidth * (item.x - 0.5f),
                                    y = maxHeight * (item.y - 0.5f),
                                ),
                        )
                    }
                }
            }
        }
    }
}
