package fr.notepro.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.notepro.app.data.*
import fr.notepro.app.ui.LocalAppNav
import fr.notepro.app.ui.LocalVm
import fr.notepro.app.ui.components.*
import fr.notepro.app.ui.theme.*
import fr.notepro.app.util.*

@Composable
fun PeriodChips(profile: Profile, period: Int, onSelect: (Int) -> Unit) {
    val opts = (1..profile.periodCount).map { it to (profile.periodLabel.take(1) + it) } + (0 to "Année")
    Row(Modifier.fillMaxWidth().background(Background).padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        ChipsRow(opts, period, onSelect, Modifier.weight(1f))
    }
}

@Composable
fun GradesScreen(initialTab: Int) {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val refs = rememberRefs()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val grades by vm.grades.collectAsStateWithLifecycle()
    var tab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab) }
    var period by rememberSaveable { mutableIntStateOf(-1) }
    if (period == -1) period = profile.currentPeriod
    val list = grades.filter { period == 0 || it.period == period }
    var detail by remember { mutableStateOf<Grade?>(null) }

    ScreenScaffold(
        title = "Notes", subtitle = profile.periodName(period),
        fab = { AddFab("Note") { nav.push("admin/grade/0") } },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            NpTabs(listOf("Par matière", "Par date", "Moyennes"), tab) { tab = it }
            PeriodChips(profile, period) { period = it }
            HorizontalDivider(color = CardBorder)
            if (list.isEmpty()) { EmptyState("Aucune note pour cette période.", Icons.Default.Grade); return@Column }
            when (tab) {
                0 -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val bySubject = list.groupBy { it.subjectId }.toList().sortedBy { refs.name(it.first) }
                    items(bySubject, key = { it.first }) { (sid, gs) ->
                        NpCard {
                            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).background(SurfaceAlt).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                ColorBar(refs.color(sid)); Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(refs.name(sid), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(refs.teacherOfSubject(sid), fontSize = 12.sp, color = TextSoft)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(average(gs)?.let { num(it) } ?: "—", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = GreenDark)
                                    classAverage(gs)?.let { Text("Classe : ${num(it)}", fontSize = 11.sp, color = TextSoft) }
                                }
                            }
                            gs.forEach { g -> HorizontalDivider(color = DividerColor); GradeLine(g, null) { detail = g } }
                        }
                    }
                    item { Spacer(Modifier.navigationBarsPadding().height(70.dp)) }
                }
                1 -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp)) {
                    list.groupBy { it.date }.forEach { (date, gs) ->
                        item(key = "d$date") { SectionHeader(date.day().longFr()) }
                        item(key = "g$date") { NpCard { gs.forEachIndexed { i, g -> if (i > 0) HorizontalDivider(color = DividerColor); GradeLine(g, refs) { detail = g } } } }
                    }
                    item { Spacer(Modifier.navigationBarsPadding().height(70.dp)) }
                }
                else -> AveragesTab(list, refs)
            }
        }
    }

    detail?.let { g ->
        AlertDialog(
            onDismissRequest = { detail = null },
            title = { Text(refs.name(g.subjectId), fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) { GradeValue(g, big = true); if (g.special == 0 && g.scale == 20.0) Text(" /20", color = TextSoft) }
                    Spacer(Modifier.height(8.dp))
                    if (g.title.isNotBlank()) Text(g.title, fontWeight = FontWeight.Medium)
                    Text("Le ${g.date.day().longFrYear()}", color = TextSoft, fontSize = 13.sp)
                    Text("Coefficient : ${num(g.coefficient)}", fontSize = 13.sp)
                    g.classAverage?.let { Text("Moyenne de la classe : ${num(it)}", fontSize = 13.sp) }
                    if (g.comment.isNotBlank()) { Spacer(Modifier.height(6.dp)); Text("« ${g.comment} »", fontSize = 13.5.sp) }
                }
            },
            confirmButton = { TextButton(onClick = { detail = null; nav.push("admin/grade/${g.id}") }) { Text("Modifier", color = Green) } },
            dismissButton = { TextButton(onClick = { detail = null }) { Text("Fermer") } },
        )
    }
}

@Composable
fun GradeLine(g: Grade, refs: Refs?, onClick: () -> Unit) {
    val content: @Composable ColumnScope.() -> Unit = {
        if (refs != null) Text(refs.name(g.subjectId), fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Text(g.title.ifBlank { "Note" }, fontSize = 13.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
        val meta = listOfNotNull(
            if (refs == null) g.date.day().shortFr() else null,
            if (g.coefficient != 1.0) "Coef. ${num(g.coefficient)}" else null,
            g.classAverage?.let { "Moy. classe ${num(it)}" },
        ).joinToString(" • ")
        if (meta.isNotBlank()) Text(meta, fontSize = 12.sp, color = TextSoft)
        if (g.comment.isNotBlank()) Text(g.comment, fontSize = 12.sp, color = TextSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    if (refs != null) BarRow(refs.color(g.subjectId), onClick = onClick, trailing = { GradeBox(g) }, content = content)
    else Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f), content = content); Spacer(Modifier.width(8.dp)); GradeBox(g)
    }
}


@Composable
private fun AveragesTab(list: List<Grade>, refs: Refs) {
    val bySubject = list.groupBy { it.subjectId }.mapNotNull { (sid, gs) -> average(gs)?.let { Triple(sid, it, classAverage(gs)) } }.sortedBy { refs.name(it.first) }
    val general = bySubject.map { it.second }.takeIf { it.isNotEmpty() }?.average()
    val generalClass = bySubject.mapNotNull { it.third }.takeIf { it.isNotEmpty() }?.average()
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            NpCard {
                Row(Modifier.fillMaxWidth().background(Green).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Moyenne générale", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        generalClass?.let { Text("Classe : ${num(it)}", color = Color.White.copy(alpha = .85f), fontSize = 13.sp) }
                    }
                    Text(general?.let { num(it) } ?: "—", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 30.sp)
                }
            }
        }
        item {
            NpCard {
                bySubject.forEachIndexed { i, (sid, avg, cls) ->
                    if (i > 0) HorizontalDivider(color = DividerColor)
                    BarRow(refs.color(sid), trailing = {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(num(avg), fontWeight = FontWeight.Bold, fontSize = 16.sp)
                            cls?.let { Text(num(it), fontSize = 11.sp, color = TextSoft) }
                        }
                    }) {
                        Text(refs.name(sid), fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(4.dp))
                        Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(Track)) {
                            Box(Modifier.fillMaxWidth((avg / 20.0).toFloat().coerceIn(0f, 1f)).fillMaxHeight().clip(RoundedCornerShape(4.dp)).background(refs.color(sid)))
                        }
                    }
                }
            }
        }
        item { Text("Moyennes sur 20, pondérées par les coefficients. Élève en gras, classe en dessous.", fontSize = 11.5.sp, color = TextSoft) }
        item { Spacer(Modifier.navigationBarsPadding().height(70.dp)) }
    }
}

// ---------------------------------------------------------------- Matières

@Composable
fun SubjectsScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val refs = rememberRefs()
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val grades by vm.grades.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    ScreenScaffold(
        title = "Matières",
        actions = { IconButton(onClick = { nav.push("admin/subjects") }) { Icon(Icons.Default.Edit, "Modifier les matières") } },
    ) { padding ->
        if (subjects.isEmpty()) { Box(Modifier.padding(padding)) { EmptyState("Aucune matière. Ajoutez-en depuis Personnalisation.", Icons.Default.Category) }; return@ScreenScaffold }
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(subjects, key = { it.id }) { s ->
                val avg = average(grades.filter { it.subjectId == s.id && it.period == profile.currentPeriod })
                NpCard(onClick = { nav.push("subject/${s.id}") }) {
                    BarRow(Color(s.color), trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(avg?.let { num(it) } ?: "", fontWeight = FontWeight.Bold, color = GreenDark)
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = TextSoft)
                        }
                    }) {
                        Text(s.name, fontWeight = FontWeight.Bold)
                        Text(refs.teacherOfSubject(s.id).ifBlank { "Aucun professeur" }, fontSize = 13.sp, color = TextSoft)
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
}

@Composable
fun SubjectDetailScreen(id: Long) {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val refs = rememberRefs()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val courses by vm.courses.collectAsStateWithLifecycle()
    val grades by vm.grades.collectAsStateWithLifecycle()
    val s = refs.subject(id)
    ScreenScaffold(
        title = s?.name ?: "Matière", top = false,
        actions = { IconButton(onClick = { nav.push("admin/subject/$id") }) { Icon(Icons.Default.Edit, "Modifier") } },
    ) { padding ->
        if (s == null) { Box(Modifier.padding(padding)) { EmptyState("Cette matière n'existe plus.") }; return@ScreenScaffold }
        val sg = grades.filter { it.subjectId == id && it.period == profile.currentPeriod }
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(12.dp)) {
            item {
                NpCard {
                    Row(Modifier.fillMaxWidth().background(Color(s.color)).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(s.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text(refs.teacherOfSubject(id).ifBlank { "Aucun professeur" }, color = Color.White.copy(alpha = .9f))
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(average(sg)?.let { num(it) } ?: "—", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 24.sp)
                            Text(profile.periodName(profile.currentPeriod), color = Color.White.copy(alpha = .9f), fontSize = 12.sp)
                        }
                    }
                }
            }
            item { SectionHeader("Cours dans la semaine") }
            val sc = courses.filter { it.subjectId == id }
            item {
                NpCard {
                    if (sc.isEmpty()) EmptyState("Aucun cours", Icons.Default.CalendarMonth)
                    sc.forEach { c ->
                        Text("${DAY_NAMES[c.dayOfWeek - 1]} ${hm(c.startMin)} – ${hm(c.endMin)}" +
                            (if (c.room.isNotBlank()) " • ${c.room}" else "") +
                            (if (c.weekMode != WeekMode.ALL) " • ${if (c.weekMode == WeekMode.SPECIFIC) "sem. du ${c.specificWeek.day().shortFr()}" else LocalProfile.current.weekModeLabel(c.weekMode)}" else ""),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp), fontSize = 14.sp)
                    }
                }
            }
            item { SectionHeader("Notes — ${profile.periodName(profile.currentPeriod)}") }
            item {
                NpCard {
                    if (sg.isEmpty()) EmptyState("Aucune note", Icons.Default.Grade)
                    sg.forEachIndexed { i, g -> if (i > 0) HorizontalDivider(color = DividerColor); GradeLine(g, null) { nav.push("admin/grade/${g.id}") } }
                }
            }
            item { SectionHeader("Travail à faire") }
            item { Box(Modifier.heightIn(max = 2000.dp)) { SubjectHomework(id, refs) } }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
}

@Composable
private fun SubjectHomework(id: Long, refs: Refs) {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val homework by vm.homework.collectAsStateWithLifecycle()
    val today = java.time.LocalDate.now().toEpochDay()
    val list = homework.filter { it.subjectId == id && it.dueDate >= today }
    NpCard {
        if (list.isEmpty()) EmptyState("Rien à faire pour cette matière", Icons.Default.TaskAlt)
        list.forEachIndexed { i, h ->
            if (i > 0) HorizontalDivider(color = DividerColor)
            HomeworkRow(h, refs, showDate = true, onToggle = { vm.setHomeworkDone(h.id, it) }, onClick = { nav.push("admin/homework/${h.id}") })
        }
    }
}
