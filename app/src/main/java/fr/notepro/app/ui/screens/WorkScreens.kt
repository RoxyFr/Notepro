package fr.notepro.app.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.notepro.app.data.*
import fr.notepro.app.ui.LocalAppNav
import fr.notepro.app.ui.LocalVm
import fr.notepro.app.ui.components.*
import fr.notepro.app.ui.theme.*
import fr.notepro.app.util.*
import java.time.LocalDate

@Composable
fun NpTabs(tabs: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    PrimaryScrollableTabRow(
        selectedTabIndex = selected, containerColor = Background, contentColor = GreenDark, edgePadding = 8.dp,
    ) {
        tabs.forEachIndexed { i, t ->
            Tab(selected = i == selected, onClick = { onSelect(i) },
                text = { Text(t, fontWeight = if (i == selected) FontWeight.Bold else FontWeight.Normal) },
                selectedContentColor = Green, unselectedContentColor = TextSoft)
        }
    }
}

@Composable
fun TextbookScreen(initialTab: Int) {
    var tab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab) }
    val nav = LocalAppNav.current
    ScreenScaffold(
        title = "Cahier de textes",
        actions = { IconButton(onClick = { nav.push(if (tab == 0) "admin/lessons" else "admin/homework") }) { Icon(Icons.Default.Edit, "Modifier") } },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            NpTabs(listOf("Contenu des cours", "Travail à faire"), tab) { tab = it }
            if (tab == 0) LessonList() else HomeworkList(showFilter = true)
        }
    }
}

@Composable
private fun LessonList() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val refs = rememberRefs()
    val lessons by vm.lessons.collectAsStateWithLifecycle()
    val atts by vm.attachments.collectAsStateWithLifecycle()
    if (lessons.isEmpty()) { EmptyState("Aucun contenu de cours saisi.", Icons.AutoMirrored.Filled.MenuBook); return }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp)) {
        lessons.groupBy { it.date }.forEach { (date, list) ->
            item(key = "d$date") { SectionHeader(relativeDay(date.day())) }
            items(list, key = { it.id }) { l ->
                NpCard(Modifier.padding(bottom = 8.dp), onClick = { nav.push("admin/lesson/${l.id}") }) {
                    BarRow(refs.color(l.subjectId)) {
                        Text(refs.name(l.subjectId), fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Text(l.title, fontWeight = FontWeight.Medium)
                        if (l.content.isNotBlank()) Text(l.content, fontSize = 13.5.sp, color = TextSoft)
                        AttachmentChips(atts.filter { it.ownerType == Attachment.LESSON && it.ownerId == l.id })
                    }
                }
            }
        }
        item { Spacer(Modifier.navigationBarsPadding()) }
    }
}

@Composable
fun HomeworkList(showFilter: Boolean, subjectId: Long? = null) {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val refs = rememberRefs()
    val homework by vm.homework.collectAsStateWithLifecycle()
    var all by rememberSaveable { mutableStateOf(false) }
    val today = LocalDate.now().toEpochDay()
    val list = homework.filter { it.kind == HomeworkKind.HOMEWORK && (subjectId == null || it.subjectId == subjectId) }
        .filter { all || (it.dueDate >= today) }
        .sortedWith(compareBy<Homework> { it.dueDate }.thenBy { it.subjectId })
    Column {
        if (showFilter) {
            val left = homework.count { it.kind == HomeworkKind.HOMEWORK && !it.done && it.dueDate >= today }
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                ChipsRow(listOf(false to "À venir", true to "Tout l'historique"), all, { all = it }, Modifier.weight(1f))
                Text("$left restant(s)", color = TextSoft, fontSize = 12.sp)
            }
        }
        if (list.isEmpty()) { EmptyState("Aucun travail à faire.", Icons.AutoMirrored.Filled.Assignment); return }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 12.dp)) {
            list.groupBy { it.dueDate }.forEach { (date, items) ->
                item(key = "d$date") {
                    SectionHeader(dueLabel(date.day()), trailing = "${items.count { it.done }}/${items.size} fait(s)")
                }
                item(key = "c$date") {
                    NpCard {
                        items.forEachIndexed { i, h ->
                            if (i > 0) HorizontalDivider(color = DividerColor)
                            HomeworkRow(h, refs, onToggle = { vm.setHomeworkDone(h.id, it) }, onClick = { nav.push("admin/homework/${h.id}") })
                        }
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
}

@Composable
fun HomeworkScreen() {
    val nav = LocalAppNav.current
    ScreenScaffold(
        title = "Travail à faire",
        fab = { AddFab("Devoir") { nav.push("admin/homework/0") } },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) { HomeworkList(showFilter = true) }
    }
}

@Composable
fun EvaluationsScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val refs = rememberRefs()
    val homework by vm.homework.collectAsStateWithLifecycle()
    val today = LocalDate.now().toEpochDay()
    var past by rememberSaveable { mutableStateOf(false) }
    val evals = homework.filter { it.kind == HomeworkKind.EVALUATION && (past || it.dueDate >= today) }.sortedBy { it.dueDate }
    ScreenScaffold(
        title = "Évaluations à venir",
        fab = { AddFab("Évaluation") { nav.push("admin/homework/0?kind=1") } },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            ChipsRow(listOf(false to "À venir", true to "Toutes"), past, { past = it }, Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
            if (evals.isEmpty()) EmptyState("Aucune évaluation prévue.", Icons.Default.Quiz)
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(evals, key = { it.id }) { h ->
                    NpCard(onClick = { nav.push("admin/homework/${h.id}") }) {
                        BarRow(refs.color(h.subjectId), trailing = { DifficultyDots(h.difficulty) }) {
                            Text(relativeDay(h.dueDate.day()), color = GreenDark, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text(refs.name(h.subjectId), fontWeight = FontWeight.Bold)
                            if (h.title.isNotBlank()) Text(h.title, fontWeight = FontWeight.Medium)
                            if (h.description.isNotBlank()) Text(h.description, fontSize = 13.5.sp, color = TextSoft)
                        }
                    }
                }
                item { Spacer(Modifier.navigationBarsPadding().height(70.dp)) }
            }
        }
    }
}
