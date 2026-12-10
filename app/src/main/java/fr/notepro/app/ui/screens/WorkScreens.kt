package fr.notepro.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
    // Onglets façon Pronote : texte menthe et gros trait sous l'onglet choisi
    if (tabs.size <= 3) { Box(Modifier.background(Background)) { UnderlineTabs(tabs, selected, onSelect) }; return }
    PrimaryScrollableTabRow(
        selectedTabIndex = selected, containerColor = Background, contentColor = GreenDark, edgePadding = 8.dp,
        indicator = { TabRowDefaults.PrimaryIndicator(Modifier.tabIndicatorOffset(selected, matchContentSize = false), width = androidx.compose.ui.unit.Dp.Unspecified, height = 4.dp, color = GreenDark, shape = RoundedCornerShape(0.dp)) },
        divider = {},
    ) {
        tabs.forEachIndexed { i, t ->
            Tab(selected = i == selected, onClick = { onSelect(i) },
                text = { Text(t, fontSize = 15.5.sp, fontWeight = if (i == selected) FontWeight.SemiBold else FontWeight.Normal) },
                selectedContentColor = GreenDark, unselectedContentColor = TextMain)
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
            LaunchedEffect(tab) { if (tab == 1) nav.goTop("homework") }
            NpTabs(listOf("Contenu des cours", "Travail à faire"), tab) { tab = it }
            LessonList()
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
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val atts by vm.attachments.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var week by rememberSaveable { mutableLongStateOf(mondayOf(LocalDate.now()).toEpochDay()) }
    var subject by rememberSaveable { mutableStateOf<Long?>(subjectId) }
    var theme by rememberSaveable { mutableStateOf<String?>(null) }
    var showTodo by rememberSaveable { mutableStateOf(true) }
    var showDone by rememberSaveable { mutableStateOf(true) }
    val today = LocalDate.now().toEpochDay()
    val base = homework.filter { it.kind == HomeworkKind.HOMEWORK }
    val themes = base.map { it.title.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    val list = base
        .filter { if (tab == 0) it.dueDate >= today else it.dueDate in week until week + 7 }
        .filter { subject == null || it.subjectId == subject }
        .filter { theme == null || it.title.trim() == theme }
        .filter { (it.done && showDone) || (!it.done && showTodo) }
        .sortedWith(compareBy<Homework> { it.dueDate }.thenBy { it.subjectId })
    val fr = java.util.Locale.FRENCH
    Column(Modifier.fillMaxSize().background(Gap)) {
        Column(Modifier.fillMaxWidth().shadow(6.dp).background(Background)) {
            UnderlineTabs(listOf("A venir", "Hebdomadaire"), tab) { tab = it }
            Column(Modifier.padding(horizontal = 10.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (tab == 1) {
                    val m = LocalDate.ofEpochDay(week)
                    val f = m.plusDays(4)
                    val label = if (m.month == f.month) "du ${m.dayOfMonth} au ${f.dayOfMonth} ${f.format(java.time.format.DateTimeFormatter.ofPattern("MMM", fr))}"
                        else "du ${m.dayOfMonth} ${m.format(java.time.format.DateTimeFormatter.ofPattern("MMM", fr))} au ${f.dayOfMonth} ${f.format(java.time.format.DateTimeFormatter.ofPattern("MMM", fr))}"
                    Row(
                        Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(4.dp)).border(1.dp, FieldBorder, RoundedCornerShape(4.dp)),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { week -= 7 }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Semaine précédente", tint = TextMain) }
                        Text(label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextMain.copy(alpha = .85f),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                            modifier = Modifier.weight(1f).clickable { week = mondayOf(LocalDate.now()).toEpochDay() })
                        IconButton(onClick = { week += 7 }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Semaine suivante", tint = TextMain) }
                    }
                }
                if (subjectId == null) DropBox(
                    subject?.let { refs.name(it) } ?: "Toutes les matières",
                    listOf<Pair<Long?, String>>(null to "Toutes les matières") + subjects.map { it.id to it.name },
                    { subject = it },
                )
                DropBox(theme ?: "Tous les thèmes", listOf<Pair<String?, String>>(null to "Tous les thèmes") + themes.map { it to it }, { theme = it })
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)) {
                    PillToggle("A faire", Icons.Default.Schedule, showTodo) { showTodo = !showTodo }
                    PillToggle("Fait", Icons.Default.Check, showDone) { showDone = !showDone }
                }
            }
        }
        if (list.isEmpty()) {
            Box(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) { EmptyIllustration("Aucun travail à faire selon les critères choisis") }
            return@Column
        }
        LazyColumn(Modifier.fillMaxSize().background(Gap), contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 90.dp)) {
            list.groupBy { it.dueDate }.forEach { (date, items) ->
                item(key = "d$date") {
                    DueHeader(date)
                }
                items.forEachIndexed { i, h ->
                    item(key = h.id) {
                        HomeworkCard(h, refs)
                        if (i < items.size - 1) HorizontalDivider(color = FieldBorder)
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
}

/** En-tête « Pour mardi 08 décembre ». */
@Composable
fun DueHeader(date: Long) {
    val fr = java.util.Locale.FRENCH
    val d = LocalDate.ofEpochDay(date)
    Column(Modifier.padding(top = 18.dp, bottom = 4.dp)) {
        Text(
            androidx.compose.ui.text.buildAnnotatedString {
                append("Pour ")
                withStyle(androidx.compose.ui.text.SpanStyle(fontWeight = FontWeight.Bold, color = GreenDark)) {
                    append(d.format(java.time.format.DateTimeFormatter.ofPattern("EEEE dd MMMM", fr)))
                }
            }, fontSize = 22.sp, color = GreenDark.copy(alpha = .9f),
        )
        Spacer(Modifier.height(8.dp))
        HorizontalDivider(color = TextMain.copy(alpha = .8f))
    }
}

/** Devoir façon Pronote : matière, « Donné le … [n Jours] », badge Fait / Non Fait, « Voir le cours », « J'ai terminé ». */
@Composable
fun HomeworkCard(h: Homework, refs: Refs, modifier: Modifier = Modifier, collapseDone: Boolean = false) {
    val folded = collapseDone && h.done
    var showCourse by remember { mutableStateOf(false) }
    if (showCourse) CourseContentSheet(h, refs) { showCourse = false }
    val vm = LocalVm.current
    val allLessons by vm.lessons.collectAsStateWithLifecycle()
    val hasCourse = lessonFor(allLessons, h) != null
    val nav = LocalAppNav.current
    val atts by vm.attachments.collectAsStateWithLifecycle()
    val fr = java.util.Locale.FRENCH
    Column(modifier.fillMaxWidth().padding(vertical = 14.dp)) {
        Row(Modifier.fillMaxWidth().clickable { nav.push("admin/homework/${h.id}") }, verticalAlignment = Alignment.Top) {
            Box(Modifier.padding(top = 2.dp).width(4.dp).height(38.dp).clip(RoundedCornerShape(2.dp)).background(refs.color(h.subjectId)))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(refs.name(h.subjectId).uppercase(), fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = if (h.done) TextMain.copy(alpha = .62f) else TextMain, maxLines = 1)
                val given = LocalDate.ofEpochDay(h.givenDate)
                Text("Donné le ${given.format(java.time.format.DateTimeFormatter.ofPattern("EEE dd MMM", fr))} [${(h.dueDate - h.givenDate).coerceAtLeast(0)} Jours]",
                    fontSize = 14.5.sp, color = TextSoft)
            }
            Box(Modifier.background(InfoBlue).padding(horizontal = 10.dp, vertical = 5.dp)) {
                Text(if (h.done) "Fait" else "Non Fait", color = Color(0xFFCFE6FF), fontSize = 14.sp)
            }
        }
        if (folded) Text("Travail terminé", fontSize = 15.sp, color = TextMain.copy(alpha = .55f), modifier = Modifier.padding(top = 10.dp))
        if (!folded && h.title.isNotBlank()) Text(h.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = if (h.done) TextMain.copy(alpha = .62f) else TextMain, modifier = Modifier.padding(top = 10.dp))
        if (!folded) Text(h.description, fontSize = 15.5.sp, color = TextMain.copy(alpha = if (h.done) .62f else .92f), modifier = Modifier.padding(top = if (h.title.isBlank()) 10.dp else 4.dp))
        if (!folded && h.durationMin > 0) Text("Durée estimée : ${h.durationMin} min", fontSize = 13.sp, color = TextSoft, modifier = Modifier.padding(top = 4.dp))
        if (!folded) AttachmentChips(atts.filter { it.ownerType == Attachment.HOMEWORK && it.ownerId == h.id })
        Spacer(Modifier.height(if (folded) 4.dp else 10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!folded && hasCourse) Text("Voir le cours", fontSize = 15.sp, color = TextMain,
                modifier = Modifier.clip(RoundedCornerShape(50)).border(1.dp, Green, RoundedCornerShape(50))
                    .clickable { showCourse = true }.padding(horizontal = 18.dp, vertical = 6.dp))
            Spacer(Modifier.weight(1f))
            NpCheck(h.done, "J'ai terminé") { vm.setHomeworkDone(h.id, it) }
        }
    }
}

/** Séance de la matière liée au devoir (la plus proche de la date où il a été donné), avec du contenu. */
fun lessonFor(lessons: List<Lesson>, h: Homework): Lesson? =
    lessons.filter { it.subjectId == h.subjectId && it.date <= h.dueDate && (it.title.isNotBlank() || it.content.isNotBlank()) }
        .minByOrNull { kotlin.math.abs(it.date - h.givenDate) }

/** Fenêtre « Contenu du cours » de la séance où le devoir a été donné. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CourseContentSheet(h: Homework, refs: Refs, onClose: () -> Unit) {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val lessons by vm.lessons.collectAsStateWithLifecycle()
    val courses by vm.courses.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val given = LocalDate.ofEpochDay(h.givenDate)
    val lesson = lessonFor(lessons, h)
    val day = lesson?.let { LocalDate.ofEpochDay(it.date) } ?: given
    val course = courses.filter { it.subjectId == h.subjectId && it.occursOn(day, profile) }.minByOrNull { it.startMin }
    val teacher = course?.let { refs.teacherOf(it) }?.ifBlank { null } ?: refs.teacherOfSubject(h.subjectId)
    val fr = java.util.Locale.FRENCH
    val state = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onClose, sheetState = state, dragHandle = null,
        containerColor = Background, shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
    ) {
        Column(Modifier.fillMaxWidth().fillMaxHeight(.9f).padding(horizontal = 16.dp)) {
            Text("Contenu du cours", color = GreenDark, fontWeight = FontWeight.SemiBold, fontSize = 17.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 28.dp))
            Row(verticalAlignment = Alignment.Top) {
                Box(Modifier.padding(top = 2.dp).width(4.dp).height(40.dp).clip(RoundedCornerShape(2.dp)).background(refs.color(h.subjectId)))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(refs.name(h.subjectId).uppercase(), fontWeight = FontWeight.SemiBold, fontSize = 15.5.sp)
                    if (teacher.isNotBlank()) Text(teacher, fontSize = 15.5.sp, color = TextMain.copy(alpha = .8f))
                    Text(day.format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM", fr)) +
                        (course?.let { " de ${hmP(it.startMin)} à ${hmP(it.endMin)}" } ?: ""), fontSize = 13.sp, color = TextMain.copy(alpha = .85f))
                }
            }
            Spacer(Modifier.height(20.dp))
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                if (lesson == null) {
                    Text("Aucun contenu de cours n'a été saisi pour cette séance.", fontSize = 15.sp, color = TextSoft)
                    Text("Ajouter le contenu", color = GreenDark, fontSize = 15.sp, fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(top = 12.dp).clickable { onClose(); nav.push("admin/lesson/0") })
                } else {
                    if (lesson.title.isNotBlank()) Text(lesson.title, fontSize = 15.5.sp)
                    if (lesson.content.isNotBlank()) Text(lesson.content, fontSize = 15.5.sp)
                    val atts by vm.attachments.collectAsStateWithLifecycle()
                    AttachmentChips(atts.filter { it.ownerType == Attachment.LESSON && it.ownerId == lesson.id })
                }
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 16.dp).navigationBarsPadding(), horizontalArrangement = Arrangement.End) {
                Text("Fermer", color = GreenDark, fontWeight = FontWeight.SemiBold, fontSize = 17.sp,
                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFF00584D)).clickable(onClick = onClose)
                        .padding(horizontal = 24.dp, vertical = 9.dp))
            }
        }
    }
}

@Composable
fun HomeworkScreen() {
    val nav = LocalAppNav.current
    ScreenScaffold(
        title = "Travail à faire",
        fab = { RoundFab("Ajouter un devoir") { nav.push("admin/homework/0") } },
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
