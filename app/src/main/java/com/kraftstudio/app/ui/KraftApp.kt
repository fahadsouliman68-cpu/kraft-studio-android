package com.kraftstudio.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kraftstudio.app.data.Project
import com.kraftstudio.app.data.ProjectStore
import com.kraftstudio.app.ui.theme.KraftColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun KraftApp() {
    val context = LocalContext.current
    val store = remember { ProjectStore(context.applicationContext) }
    var openProject by remember { mutableStateOf<Project?>(null) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(Modifier.fillMaxSize().background(KraftColors.Bg)) {
            val current = openProject
            if (current == null) {
                HomeScreen(store = store, onOpen = { openProject = it })
            } else {
                EditorScreen(initial = current, store = store, onBack = { openProject = null })
            }
        }
    }
}

@Composable
fun HomeScreen(store: ProjectStore, onOpen: (Project) -> Unit) {
    var projects by remember { mutableStateOf(store.list()) }

    Column(
        modifier = Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .width(42.dp)
                    .height(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(KraftColors.Panel)
                    .border(1.dp, KraftColors.Line, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier
                        .width(20.dp)
                        .height(20.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(KraftColors.Brand)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text("كرافت ستوديو", color = KraftColors.Text, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("محرر فيديو أصلي للأندرويد", color = KraftColors.Muted, fontSize = 12.sp)
            }
        }

        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(KraftColors.Panel)
                .border(1.dp, KraftColors.Line, RoundedCornerShape(14.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("ابدأ مشروعًا", color = KraftColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Text("كل الملفات تبقى في جهازك.", color = KraftColors.Muted, fontSize = 12.sp)
            Button(
                onClick = {
                    val project = Project()
                    store.save(project)
                    projects = store.list()
                    onOpen(project)
                },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = KraftColors.Brand,
                    contentColor = KraftColors.Bg,
                ),
            ) {
                Text("مشروع جديد", fontWeight = FontWeight.Bold)
            }
        }

        Text("مشاريعي", color = KraftColors.Text, fontSize = 15.sp, fontWeight = FontWeight.Bold)

        if (projects.isEmpty()) {
            Text("لا توجد مشاريع محفوظة بعد.", color = KraftColors.Muted, fontSize = 12.sp)
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(projects, key = { it.id }) { project ->
                    ProjectRow(
                        project = project,
                        onOpen = { onOpen(project) },
                        onDelete = {
                            store.delete(project.id)
                            projects = store.list()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ProjectRow(project: Project, onOpen: () -> Unit, onDelete: () -> Unit) {
    val date = remember(project.updatedAt) {
        SimpleDateFormat("yyyy/MM/dd", Locale.US).format(Date(project.updatedAt))
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(KraftColors.Panel)
            .border(1.dp, KraftColors.Line, RoundedCornerShape(12.dp))
            .clickable { onOpen() }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .width(44.dp)
                .height(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(KraftColors.Panel2)
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(project.name, color = KraftColors.Text, fontSize = 14.sp)
            Text("${project.clips.size} مقطع · $date", color = KraftColors.Muted, fontSize = 11.sp)
        }
        Text(
            "حذف",
            color = KraftColors.Danger,
            fontSize = 12.sp,
            modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable { onDelete() }.padding(8.dp),
        )
    }
}
