package com.kraftstudio.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kraftstudio.app.data.Clip
import com.kraftstudio.app.data.ClipFilter
import com.kraftstudio.app.data.MusicTrack
import com.kraftstudio.app.data.Project
import com.kraftstudio.app.data.TextItem
import com.kraftstudio.app.ui.theme.KraftColors
import java.io.File
import kotlin.math.roundToInt

enum class Tool(val label: String, val glyph: String) {
    MEDIA("وسائط", "+"),
    CLIP("قص", "x"),
    TEXT("نص", "T"),
    MUSIC("موسيقى", "m"),
    FILTER("فلاتر", "o"),
    EXPORT("تصدير", "v"),
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = KraftColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
}

@Composable
private fun Hint(text: String) {
    Text(text, color = KraftColors.Muted, fontSize = 11.sp, lineHeight = 18.sp)
}

@Composable
private fun PrimaryButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        colors = ButtonDefaults.buttonColors(containerColor = KraftColors.Brand, contentColor = KraftColors.Bg),
    ) {
        Text(text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
private fun GhostButton(text: String, onClick: () -> Unit) {
    OutlinedButton(onClick = onClick, modifier = Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Text(text, fontSize = 12.sp, color = KraftColors.Text)
    }
}

@Composable
private fun DangerButton(text: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = KraftColors.Danger),
    ) {
        Text(text, fontSize = 12.sp)
    }
}

@Composable
private fun LabeledSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit,
) {
    Column(Modifier.fillMaxWidth()) {
        Text(label, color = KraftColors.Muted, fontSize = 11.sp)
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

@Composable
fun ToolPanelContent(
    tool: Tool,
    project: Project,
    timeMs: Long,
    selectedClip: Clip?,
    selectedText: TextItem?,
    exportProgress: Float,
    exporting: Boolean,
    exportedFile: File?,
    exportError: String?,
    onPickMedia: () -> Unit,
    onSelectClip: (String) -> Unit,
    onUpdateClip: (Clip) -> Unit,
    onSplit: () -> Unit,
    onMoveClip: (Int) -> Unit,
    onDeleteClip: () -> Unit,
    onAddText: () -> Unit,
    onSelectText: (String) -> Unit,
    onUpdateText: (TextItem) -> Unit,
    onDeleteText: () -> Unit,
    onPickMusic: () -> Unit,
    onMusicVolume: (Float) -> Unit,
    onRemoveMusic: () -> Unit,
    onExport: () -> Unit,
    onShare: () -> Unit,
    onCancelExport: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        when (tool) {
            Tool.MEDIA -> {
                SectionTitle("الوسائط")
                Hint("أضف فيديو أو صورًا من جهازك. الملفات تبقى داخل التطبيق.")
                PrimaryButton("استيراد فيديو أو صور", onClick = onPickMedia)
                if (project.clips.isNotEmpty()) {
                    GhostButton("تقسيم المقطع عند المؤشر", onSplit)
                }
                project.clips.forEachIndexed { index, clip ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(KraftColors.Panel2)
                            .border(
                                1.dp,
                                if (clip.id == selectedClip?.id) KraftColors.Brand else KraftColors.Line,
                                RoundedCornerShape(10.dp),
                            )
                            .clickable { onSelectClip(clip.id) }
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("${index + 1}", color = KraftColors.Muted, fontSize = 11.sp)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            clip.name,
                            color = KraftColors.Text,
                            fontSize = 12.sp,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                        )
                        Text(
                            if (clip.kind.name == "VIDEO") "فيديو" else "صورة",
                            color = KraftColors.Muted,
                            fontSize = 10.sp,
                        )
                    }
                }
            }

            Tool.CLIP -> {
                SectionTitle("القص والترتيب")
                if (selectedClip == null) {
                    Hint("اختر مقطعًا من التايملاين أولًا.")
                } else {
                    Text(selectedClip.name, color = KraftColors.Accent, fontSize = 12.sp, maxLines = 2)
                    val maxEnd = selectedClip.durationMs.toFloat().coerceAtLeast(500f)
                    LabeledSlider(
                        label = "بداية القص: ${String.format("%.1f", selectedClip.trimStartMs / 1000f)} ث",
                        value = selectedClip.trimStartMs.toFloat(),
                        range = 0f..(selectedClip.effectiveEndMs - 200f).coerceAtLeast(100f),
                    ) { value -> onUpdateClip(selectedClip.copy(trimStartMs = value.toLong())) }
                    LabeledSlider(
                        label = "نهاية القص: ${String.format("%.1f", selectedClip.effectiveEndMs / 1000f)} ث",
                        value = selectedClip.effectiveEndMs.toFloat(),
                        range = (selectedClip.trimStartMs + 200f)..maxEnd,
                    ) { value -> onUpdateClip(selectedClip.copy(trimEndMs = value.toLong())) }
                    Hint("المدة المعروضة: ${String.format("%.1f", selectedClip.visibleDurationMs / 1000f)} ث")
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedButton(onClick = { onMoveClip(-1) }, modifier = Modifier.weight(1f)) {
                            Text("تقديم", fontSize = 12.sp, color = KraftColors.Text)
                        }
                        OutlinedButton(onClick = { onMoveClip(1) }, modifier = Modifier.weight(1f)) {
                            Text("تأخير", fontSize = 12.sp, color = KraftColors.Text)
                        }
                    }
                    GhostButton("تقسيم عند المؤشر", onSplit)
                    DangerButton("حذف المقطع", onDeleteClip)
                }
            }

            Tool.TEXT -> {
                SectionTitle("النص")
                PrimaryButton("إضافة نص عند المؤشر", onClick = onAddText)
                project.texts.forEach { item ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(KraftColors.Panel2)
                            .border(
                                1.dp,
                                if (item.id == selectedText?.id) KraftColors.Violet else KraftColors.Line,
                                RoundedCornerShape(10.dp),
                            )
                            .clickable { onSelectText(item.id) }
                            .padding(10.dp),
                    ) {
                        Text(
                            item.content.ifBlank { "نص فارغ" },
                            color = KraftColors.Text,
                            fontSize = 12.sp,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            "${formatTime(item.startMs)} - ${formatTime(item.endMs)}",
                            color = KraftColors.Muted,
                            fontSize = 10.sp,
                        )
                    }
                }
                if (selectedText != null) {
                    OutlinedTextField(
                        value = selectedText.content,
                        onValueChange = { onUpdateText(selectedText.copy(content = it)) },
                        label = { Text("النص") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("#FFFFFF", "#FF7A45", "#38D6C2", "#FFE066", "#FF5D6C").forEach { hex ->
                            Box(
                                Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(parseColor(hex))
                                    .border(
                                        2.dp,
                                        if (selectedText.color == hex) KraftColors.Text else Color.Transparent,
                                        RoundedCornerShape(8.dp),
                                    )
                                    .clickable { onUpdateText(selectedText.copy(color = hex)) }
                            )
                        }
                    }
                    LabeledSlider(
                        label = "الحجم: ${selectedText.size.roundToInt()}",
                        value = selectedText.size,
                        range = 16f..110f,
                    ) { onUpdateText(selectedText.copy(size = it)) }
                    LabeledSlider(
                        label = "الموضع الأفقي",
                        value = selectedText.x,
                        range = 0.05f..0.95f,
                    ) { onUpdateText(selectedText.copy(x = it)) }
                    LabeledSlider(
                        label = "الموضع الرأسي",
                        value = selectedText.y,
                        range = 0.1f..0.9f,
                    ) { onUpdateText(selectedText.copy(y = it)) }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(onClick = { onUpdateText(selectedText.copy(y = 0.15f)) }, modifier = Modifier.weight(1f)) {
                            Text("أعلى", fontSize = 11.sp, color = KraftColors.Text)
                        }
                        OutlinedButton(onClick = { onUpdateText(selectedText.copy(y = 0.5f)) }, modifier = Modifier.weight(1f)) {
                            Text("وسط", fontSize = 11.sp, color = KraftColors.Text)
                        }
                        OutlinedButton(onClick = { onUpdateText(selectedText.copy(y = 0.82f)) }, modifier = Modifier.weight(1f)) {
                            Text("أسفل", fontSize = 11.sp, color = KraftColors.Text)
                        }
                    }
                    LabeledSlider(
                        label = "يبدأ عند ${formatTime(selectedText.startMs)}",
                        value = selectedText.startMs.toFloat(),
                        range = 0f..(project.totalDurationMs.coerceAtLeast(1000L)).toFloat(),
                    ) { onUpdateText(selectedText.copy(startMs = it.toLong())) }
                    LabeledSlider(
                        label = "ينتهي عند ${formatTime(selectedText.endMs)}",
                        value = selectedText.endMs.toFloat(),
                        range = 300f..(project.totalDurationMs.coerceAtLeast(1000L)).toFloat(),
                    ) { onUpdateText(selectedText.copy(endMs = it.toLong())) }
                    DangerButton("حذف النص", onDeleteText)
                }
            }

            Tool.MUSIC -> {
                SectionTitle("الموسيقى")
                val music: MusicTrack? = project.music
                if (music == null) {
                    Hint("اختر ملفًا صوتيًا من جهازك.")
                    PrimaryButton("اختيار ملف صوتي", onClick = onPickMusic)
                } else {
                    Text(music.name, color = KraftColors.Accent, fontSize = 12.sp)
                    LabeledSlider(
                        label = "مستوى الصوت: ${(music.volume * 100).roundToInt()}%",
                        value = music.volume,
                        range = 0f..1f,
                    ) { onMusicVolume(it) }
                    GhostButton("تغيير الملف", onPickMusic)
                    DangerButton("حذف الموسيقى", onRemoveMusic)
                }
                Hint("الموسيقى تبدأ من أول الفيديو.")
            }

            Tool.FILTER -> {
                SectionTitle("فلاتر اللون")
                if (selectedClip == null) {
                    Hint("اختر مقطعًا من التايملاين أولًا.")
                } else {
                    Text(selectedClip.name, color = KraftColors.Accent, fontSize = 12.sp, maxLines = 2)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "أصلي" to ClipFilter(),
                            "أبيض وأسود" to ClipFilter(saturation = 0f),
                            "قديم" to ClipFilter(sepia = 1f, contrast = 1.1f),
                            "دافئ" to ClipFilter(brightness = 1.05f, saturation = 1.3f, sepia = 0.4f),
                        ).forEach { pair ->
                            FilterChip(
                                selected = selectedClip.filter == pair.second,
                                onClick = { onUpdateClip(selectedClip.copy(filter = pair.second)) },
                                label = { Text(pair.first, fontSize = 10.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = KraftColors.BrandSoft,
                                    selectedLabelColor = KraftColors.Brand,
                                    labelColor = KraftColors.Muted,
                                ),
                            )
                        }
                    }
                    LabeledSlider(
                        label = "السطوع: ${(selectedClip.filter.brightness * 100).roundToInt()}%",
                        value = selectedClip.filter.brightness,
                        range = 0.4f..1.6f,
                    ) { value ->
                        onUpdateClip(selectedClip.copy(filter = selectedClip.filter.copy(brightness = value)))
                    }
                    LabeledSlider(
                        label = "التباين: ${(selectedClip.filter.contrast * 100).roundToInt()}%",
                        value = selectedClip.filter.contrast,
                        range = 0.4f..1.6f,
                    ) { value ->
                        onUpdateClip(selectedClip.copy(filter = selectedClip.filter.copy(contrast = value)))
                    }
                    LabeledSlider(
                        label = "التشبع: ${(selectedClip.filter.saturation * 100).roundToInt()}%",
                        value = selectedClip.filter.saturation,
                        range = 0f..2f,
                    ) { value ->
                        onUpdateClip(selectedClip.copy(filter = selectedClip.filter.copy(saturation = value)))
                    }
                    GhostButton("تصفير الفلتر") {
                        onUpdateClip(selectedClip.copy(filter = ClipFilter()))
                    }
                }
            }

            Tool.EXPORT -> {
                SectionTitle("التصدير")
                Hint("يدمج المقاطع في ملف MP4. المدة: ${formatTime(project.totalDurationMs)}.")
                if (exporting) {
                    LinearProgressIndicator(
                        progress = { exportProgress },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    )
                    Hint("جاري التصدير: ${(exportProgress * 100).roundToInt()}%. اترك التطبيق مفتوحًا.")
                    DangerButton("إلغاء", onCancelExport)
                } else {
                    PrimaryButton(
                        text = "تصدير الفيديو",
                        enabled = project.clips.isNotEmpty(),
                        onClick = onExport,
                    )
                }
                exportError?.let { Hint("خطأ: $it") }
                if (exportedFile != null) {
                    Hint("تم إنشاء: ${exportedFile.name}")
                    PrimaryButton("مشاركة الملف", onClick = onShare)
                }
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

fun parseColor(hex: String): Color {
    return runCatching { Color(android.graphics.Color.parseColor(hex)) }.getOrDefault(Color.White)
}
