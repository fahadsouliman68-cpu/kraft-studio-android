package com.kraftstudio.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kraftstudio.app.data.PlacedClip
import com.kraftstudio.app.ui.theme.KraftColors
import kotlin.math.roundToInt

val Pps = 46f

fun formatTime(ms: Long): String {
    val totalSeconds = (ms / 1000).coerceAtLeast(0)
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}

@Composable
fun TimelineView(
    placed: List<PlacedClip>,
    timeMs: Long,
    selectedClipId: String?,
    onSelect: (String) -> Unit,
    onSeek: (Long) -> Unit,
) {
    val scroll = rememberScrollState()
    val totalMs = placed.lastOrNull()?.let { it.startMs + it.clip.visibleDurationMs } ?: 0L

    Column(
        Modifier.fillMaxWidth().background(KraftColors.Panel).padding(top = 8.dp, bottom = 10.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("التايملاين", color = KraftColors.Muted, fontSize = 11.sp)
            Text("${formatTime(timeMs)} / ${formatTime(totalMs)}", color = KraftColors.Muted, fontSize = 11.sp)
        }

        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(scroll)
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .height(64.dp),
        ) {
            if (placed.isEmpty()) {
                Box(
                    Modifier.fillMaxWidth().height(56.dp).border(1.dp, KraftColors.Line, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("لا مقاطع بعد. اضغط «وسائط».", color = KraftColors.Muted, fontSize = 11.sp)
                }
            } else {
                placed.forEach { item ->
                    val width = (item.clip.visibleDurationMs / 1000f * Pps).dp
                    val selected = item.clip.id == selectedClipId
                    Column(
                        modifier = Modifier
                            .padding(end = 3.dp)
                            .width(width.coerceAtLeast(44.dp))
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(9.dp))
                            .background(if (selected) KraftColors.BrandSoft else KraftColors.Panel2)
                            .border(1.dp, if (selected) KraftColors.Brand else KraftColors.Line, RoundedCornerShape(9.dp))
                            .clickable {
                                onSelect(item.clip.id)
                                onSeek(item.startMs + 10)
                            }
                            .padding(6.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            item.clip.name,
                            color = KraftColors.Text,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            "${String.format("%.1f", item.clip.visibleDurationMs / 1000f)} ث",
                            color = KraftColors.Muted,
                            fontSize = 9.sp,
                        )
                    }
                }
            }
        }

        Box(Modifier.fillMaxWidth().height(6.dp)) {
            val x = ((timeMs / 1000f) * Pps).roundToInt()
            Box(
                Modifier
                    .offset(x = (12 + x).dp)
                    .width(2.dp)
                    .fillMaxHeight()
                    .background(KraftColors.Brand)
            )
        }
    }
}
