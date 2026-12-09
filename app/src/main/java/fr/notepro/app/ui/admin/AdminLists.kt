package fr.notepro.app.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.notepro.app.data.*
import fr.notepro.app.ui.LocalAppNav
import fr.notepro.app.ui.LocalVm
import fr.notepro.app.ui.components.*
import fr.notepro.app.ui.screens.*
import fr.notepro.app.ui.theme.*
import fr.notepro.app.util.*

// ---------------------------------------------------------------- Hub

@Composable
fun AdminHubScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val teachers by vm.teachers.collectAsStateWithLifecycle()
    val courses by vm.courses.collectAsStateWithLifecycle()
    val homework by vm.homework.collectAsStateWithLifecycle()
    val grades by vm.grades.collectAsStateWithLifecycle()
    val lessons by vm.lessons.collectAsStateWithLifecycle()
    val events by vm.events.collectAsStateWithLifecycle()
    val infos by vm.infos.collectAsStateWithLifecycle()
    val agenda by vm.agenda.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    data class E(val icon: ImageVector, val title: String, val sub: String, val route: String)
    val entries = listOf(
        E(Icons.Default.Person, "Profil de l'élève", "${profile.studentName} • ${profile.className}", "admin/profile"),
        E(Icons.Default.Category, "Matières", "${subjects.size} matière(s) — nom, couleur, professeur", "admin/subjects"),
        E(Icons.Default.School, "Professeurs", "${teachers.size} professeur(s)", "admin/teachers"),
        E(Icons.Default.CalendarMonth, "Emploi du temps", "${courses.size} cours — jours, horaires, salles, semaines", "admin/courses"),
        E(Icons.AutoMirrored.Filled.Assignment, "Devoirs et évaluations", "${homework.size} élément(s)", "admin/homework"),
        E(Icons.Default.Grade, "Notes", "${grades.size} note(s)", "admin/grades"),
        E(Icons.AutoMirrored.Filled.MenuBook, "Contenu des cours", "${lessons.size} séance(s)", "admin/lessons"),
        E(Icons.Default.Groups, "Absences et vie scolaire", "${events.size} événement(s)", "admin/events"),
        E(Icons.Default.Campaign, "Informations", "${infos.size} information(s)", "admin/infos"),
        E(Icons.Default.Event, "Agenda", "${agenda.size} événement(s) — vacances, sorties…", "admin/agenda"),
        E(Icons.Default.Description, "Bulletins", "Appréciations par matière et générale", "bulletins"),
        E(Icons.Default.Restaurant, "Menu de la cantine", "Entrée, plat, dessert… par jour", "canteen"),
        E(Icons.Default.FolderOpen, "Casier numérique", "Circulaires, autorisations, documents", "documents"),
        E(Icons.Default.Handshake, "Rencontres parents-profs", "Créneaux de rendez-vous", "meetings"),
        E(Icons.Default.Forum, "Messagerie", "Discussions avec les profs et la vie scolaire", "messages"),
    )
    ScreenScaffold(title = "Personnalisation") { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                NpCard {
                    Row(Modifier.background(GreenLight).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Tune, null, tint = GreenDark)
                        Spacer(Modifier.width(12.dp))
                        Text("Modifiez ici toutes les données de votre Notepro. Les changements apparaissent immédiatement dans toutes les rubriques.",
                            fontSize = 13.5.sp, color = GreenDark)
                    }
                }
            }
            items(entries) { e ->
                NpCard(onClick = { nav.push(e.route) }) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp).clip(CircleShape).background(GreenLight), contentAlignment = Alignment.Center) { Icon(e.icon, null, tint = Green) }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(e.title, fontWeight = FontWeight.Bold)
                            Text(e.sub, fontSize = 12.5.sp, color = TextSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = TextSoft)
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding()) }
        }
    }
}

/** Ligne d'administration : contenu + menu ⋮. */
@Composable
fun AdminRow(color: Color, onClick: () -> Unit, menu: List<Pair<String, () -> Unit>>, content: @Composable ColumnScope.() -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).clickable(onClick = onClick).padding(start = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        ColorBar(color)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), content = content)
        RowMenu(menu)
    }
}

@Composable
fun NoSubjectHint() {
    val nav = LocalAppNav.current
    NpCard {
        Column(Modifier.padding(14.dp)) {
            Text("Créez d'abord une matière pour pouvoir ajouter des éléments.", color = TextSoft)
            TextButton(onClick = { nav.push("admin/subject/0") }) { Text("Créer une matière", color = Green) }
        }
    }
}

// ---------------------------------------------------------------- Matières

@Composable
fun AdminSubjectsScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val refs = rememberRefs()
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    var toDelete by remember { mutableStateOf<Subject?>(null) }
    ScreenScaffold(title = "Matières", top = false, fab = { AddFab("Matière") { nav.push("admin/subject/0") } }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(12.dp)) {
            if (subjects.isEmpty()) item { EmptyState("Aucune matière. Appuyez sur « Matière » pour en créer une.", Icons.Default.Category) }
            else item {
                NpCard {
                    subjects.forEachIndexed { i, s ->
                        if (i > 0) HorizontalDivider(color = DividerColor)
                        AdminRow(Color(s.color), { nav.push("admin/subject/${s.id}") },
                            listOf("Modifier" to { nav.push("admin/subject/${s.id}") }, "Supprimer" to { toDelete = s })) {
                            Text(s.name, fontWeight = FontWeight.Bold)
                            Text(refs.teacherOfSubject(s.id).ifBlank { "Aucun professeur associé" }, fontSize = 13.sp, color = TextSoft)
                        }
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding().height(80.dp)) }
        }
    }
    toDelete?.let { s ->
        ConfirmDialog("Supprimer « ${s.name} » ?", "Les cours, devoirs, notes et contenus liés à cette matière seront aussi supprimés.",
            onDismiss = { toDelete = null }, onConfirm = { vm.deleteSubject(s) })
    }
}

// ---------------------------------------------------------------- Professeurs

@Composable
fun AdminTeachersScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val teachers by vm.teachers.collectAsStateWithLifecycle()
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    var toDelete by remember { mutableStateOf<Teacher?>(null) }
    ScreenScaffold(title = "Professeurs", top = false, fab = { AddFab("Professeur") { nav.push("admin/teacher/0") } }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(12.dp)) {
            if (teachers.isEmpty()) item { EmptyState("Aucun professeur.", Icons.Default.School) }
            else item {
                NpCard {
                    teachers.forEachIndexed { i, t ->
                        if (i > 0) HorizontalDivider(color = DividerColor)
                        val subs = subjects.filter { it.teacherId == t.id }
                        AdminRow(subs.firstOrNull()?.let { Color(it.color) } ?: Color.LightGray, { nav.push("admin/teacher/${t.id}") },
                            listOf("Modifier" to { nav.push("admin/teacher/${t.id}") }, "Supprimer" to { toDelete = t })) {
                            Text(t.name, fontWeight = FontWeight.Bold)
                            Text(subs.joinToString { it.name }.ifBlank { "Aucune matière" }, fontSize = 13.sp, color = TextSoft)
                        }
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding().height(80.dp)) }
        }
    }
    toDelete?.let { t ->
        ConfirmDialog("Supprimer « ${t.name} » ?", "Le professeur sera retiré des matières et des cours associés.",
            onDismiss = { toDelete = null }, onConfirm = { vm.deleteTeacher(t) })
    }
}

// ---------------------------------------------------------------- Emploi du temps

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminCoursesScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val refs = rememberRefs()
    val courses by vm.courses.collectAsStateWithLifecycle()
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    var toDelete by remember { mutableStateOf<Course?>(null) }
    var toMove by remember { mutableStateOf<Course?>(null) }
    var filter by rememberSaveable { mutableIntStateOf(-1) }
    val shown = courses.filter { filter == -1 || it.weekMode == WeekMode.ALL || it.weekMode == filter }
    ScreenScaffold(title = "Emploi du temps", subtitle = "${courses.size} cours", top = false, fab = { AddFab("Cours") { nav.push("admin/course/0") } }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(12.dp)) {
            if (subjects.isEmpty()) item { NoSubjectHint() }
            item {
                ChipsRow(listOf(-1 to "Toutes", WeekMode.A to "Sem. A", WeekMode.B to "Sem. B", WeekMode.SPECIFIC to "Précises"), filter, { filter = it })
            }
            (1..7).forEach { day ->
                val dayCourses = shown.filter { it.dayOfWeek == day }.sortedBy { it.startMin }
                if (day >= 6 && dayCourses.isEmpty()) return@forEach
                item(key = "h$day") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SectionHeader(DAY_NAMES[day - 1], Modifier.weight(1f), trailing = "${dayCourses.size} cours")
                        IconButton(onClick = { nav.push("admin/course/0?day=$day") }) { Icon(Icons.Default.AddCircleOutline, "Ajouter un cours le ${DAY_NAMES[day - 1]}", tint = Green) }
                    }
                }
                item(key = "c$day") {
                    NpCard {
                        if (dayCourses.isEmpty()) Text("Aucun cours", color = TextSoft, modifier = Modifier.padding(14.dp))
                        dayCourses.forEachIndexed { i, c ->
                            if (i > 0) HorizontalDivider(color = DividerColor)
                            AdminRow(refs.color(c.subjectId), { nav.push("admin/course/${c.id}") }, listOf(
                                "Modifier" to { nav.push("admin/course/${c.id}") },
                                "Déplacer" to { toMove = c },
                                "Dupliquer" to { vm.saveCourse(c.copy(id = 0)); vm.toast("Cours dupliqué") },
                                "Supprimer" to { toDelete = c },
                            )) {
                                Text("${hm(c.startMin)} – ${hm(c.endMin)}", fontSize = 12.5.sp, color = GreenDark, fontWeight = FontWeight.Bold)
                                Text(refs.name(c.subjectId), fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(listOf(refs.teacherOf(c), c.room).filter { it.isNotBlank() }.joinToString(" • "), fontSize = 12.5.sp, color = TextSoft)
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (c.weekMode != WeekMode.ALL) Tag(if (c.weekMode == WeekMode.SPECIFIC) "Sem. du ${c.specificWeek.day().shortFr()}" else LocalProfile.current.weekModeLabel(c.weekMode), Color(0xFF3F7FD6))
                                    if (c.status != 0) Tag(CourseStatus.labels[c.status], statusColor(c.status))
                                }
                            }
                        }
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding().height(80.dp)) }
        }
    }
    toDelete?.let { c ->
        ConfirmDialog("Supprimer ce cours ?", "${refs.name(c.subjectId)} — ${DAY_NAMES[c.dayOfWeek - 1]} ${hm(c.startMin)}",
            onDismiss = { toDelete = null }, onConfirm = { vm.deleteCourse(c) })
    }
    toMove?.let { c -> MoveCourseDialog(c, onDismiss = { toMove = null }) { vm.saveCourse(it); vm.toast("Cours déplacé") } }
}

@Composable
fun MoveCourseDialog(c: Course, onDismiss: () -> Unit, onMove: (Course) -> Unit) {
    var day by remember { mutableIntStateOf(c.dayOfWeek) }
    var start by remember { mutableIntStateOf(c.startMin) }
    val duration = c.endMin - c.startMin
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Déplacer le cours") },
        text = {
            Column {
                SelectField("Jour", (1..7).map { it to DAY_NAMES[it - 1] }, day, { day = it })
                TimeField("Nouvelle heure de début", start) { start = it }
                Text("Fin : ${hm((start + duration).coerceAtMost(24 * 60 - 1))} (durée conservée : ${duration} min)", fontSize = 13.sp, color = TextSoft)
            }
        },
        confirmButton = { TextButton(onClick = { onMove(c.copy(dayOfWeek = day, startMin = start, endMin = (start + duration).coerceAtMost(24 * 60 - 1))); onDismiss() }) { Text("Déplacer", color = Green) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
    )
}

// ---------------------------------------------------------------- Devoirs

@Composable
fun AdminHomeworkScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val refs = rememberRefs()
    val homework by vm.homework.collectAsStateWithLifecycle()
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var toDelete by remember { mutableStateOf<Homework?>(null) }
    val list = homework.filter { it.kind == tab }.sortedByDescending { it.dueDate }
    ScreenScaffold(title = "Devoirs et évaluations", top = false,
        fab = { AddFab(if (tab == 0) "Devoir" else "Évaluation") { nav.push("admin/homework/0?kind=$tab") } }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            NpTabs(listOf("Devoirs", "Évaluations"), tab) { tab = it }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp)) {
                if (subjects.isEmpty()) item { NoSubjectHint() }
                if (list.isEmpty()) item { EmptyState("Aucun élément.", Icons.AutoMirrored.Filled.Assignment) }
                else item {
                    NpCard {
                        list.forEachIndexed { i, h ->
                            if (i > 0) HorizontalDivider(color = DividerColor)
                            AdminRow(refs.color(h.subjectId), { nav.push("admin/homework/${h.id}") }, listOfNotNull(
                                "Modifier" to { nav.push("admin/homework/${h.id}") },
                                if (h.kind == 0) (if (h.done) "Marquer non fait" else "Marquer fait") to { vm.setHomeworkDone(h.id, !h.done) } else null,
                                "Dupliquer" to { vm.saveHomework(h.copy(id = 0, done = false)); vm.toast("Élément dupliqué") },
                                "Supprimer" to { toDelete = h },
                            )) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(refs.name(h.subjectId), fontWeight = FontWeight.Bold, fontSize = 13.5.sp, modifier = Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    if (h.kind == 0 && h.done) { Spacer(Modifier.width(6.dp)); Tag("Fait", Green) }
                                }
                                Text(h.title.ifBlank { h.description }, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Text(dueLabel(h.dueDate.day()), fontSize = 12.sp, color = GreenDark)
                            }
                        }
                    }
                }
                item { Spacer(Modifier.navigationBarsPadding().height(80.dp)) }
            }
        }
    }
    toDelete?.let { h -> ConfirmDialog("Supprimer cet élément ?", h.title.ifBlank { h.description }.take(120), onDismiss = { toDelete = null }, onConfirm = { vm.deleteHomework(h) }) }
}

// ---------------------------------------------------------------- Notes

@Composable
fun AdminGradesScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val refs = rememberRefs()
    val grades by vm.grades.collectAsStateWithLifecycle()
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    var period by rememberSaveable { mutableIntStateOf(0) }
    var toDelete by remember { mutableStateOf<Grade?>(null) }
    val list = grades.filter { period == 0 || it.period == period }
    ScreenScaffold(title = "Notes", subtitle = "${grades.size} note(s)", top = false, fab = { AddFab("Note") { nav.push("admin/grade/0") } }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            PeriodChips(profile, period) { period = it }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp)) {
                if (subjects.isEmpty()) item { NoSubjectHint() }
                if (list.isEmpty()) item { EmptyState("Aucune note.", Icons.Default.Grade) }
                else item {
                    NpCard {
                        list.forEachIndexed { i, g ->
                            if (i > 0) HorizontalDivider(color = DividerColor)
                            AdminRow(refs.color(g.subjectId), { nav.push("admin/grade/${g.id}") }, listOf(
                                "Modifier" to { nav.push("admin/grade/${g.id}") },
                                "Dupliquer" to { vm.saveGrade(g.copy(id = 0)); vm.toast("Note dupliquée") },
                                "Supprimer" to { toDelete = g },
                            )) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(refs.name(g.subjectId), fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(g.title.ifBlank { "Note" }, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${g.date.day().shortFr()} • Coef. ${num(g.coefficient)} • ${profile.periodName(g.period)}", fontSize = 12.sp, color = TextSoft)
                                    }
                                    GradeValue(g)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.navigationBarsPadding().height(80.dp)) }
            }
        }
    }
    toDelete?.let { g -> ConfirmDialog("Supprimer cette note ?", "${refs.name(g.subjectId)} : ${gradeText(g)}", onDismiss = { toDelete = null }, onConfirm = { vm.deleteGrade(g) }) }
}

// ---------------------------------------------------------------- Contenu des cours

@Composable
fun AdminLessonsScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val refs = rememberRefs()
    val lessons by vm.lessons.collectAsStateWithLifecycle()
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    var toDelete by remember { mutableStateOf<Lesson?>(null) }
    ScreenScaffold(title = "Contenu des cours", top = false, fab = { AddFab("Séance") { nav.push("admin/lesson/0") } }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(12.dp)) {
            if (subjects.isEmpty()) item { NoSubjectHint() }
            if (lessons.isEmpty()) item { EmptyState("Aucun contenu.", Icons.AutoMirrored.Filled.MenuBook) }
            else item {
                NpCard {
                    lessons.forEachIndexed { i, l ->
                        if (i > 0) HorizontalDivider(color = DividerColor)
                        AdminRow(refs.color(l.subjectId), { nav.push("admin/lesson/${l.id}") },
                            listOf("Modifier" to { nav.push("admin/lesson/${l.id}") }, "Supprimer" to { toDelete = l })) {
                            Text(refs.name(l.subjectId), fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            Text(l.title, fontSize = 13.sp)
                            Text(l.date.day().shortDayFr(), fontSize = 12.sp, color = TextSoft)
                        }
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding().height(80.dp)) }
        }
    }
    toDelete?.let { l -> ConfirmDialog("Supprimer ce contenu ?", l.title, onDismiss = { toDelete = null }, onConfirm = { vm.deleteLesson(l) }) }
}

// ---------------------------------------------------------------- Vie scolaire

@Composable
fun AdminEventsScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val events by vm.events.collectAsStateWithLifecycle()
    var toDelete by remember { mutableStateOf<SchoolEvent?>(null) }
    ScreenScaffold(title = "Absences et vie scolaire", top = false, fab = { AddFab("Événement") { nav.push("admin/event/0") } }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(12.dp)) {
            if (events.isEmpty()) item { EmptyState("Aucun événement.", Icons.Default.Groups) }
            else item {
                NpCard {
                    events.forEachIndexed { i, e ->
                        if (i > 0) HorizontalDivider(color = DividerColor)
                        AdminRow(eventColor(e.type), { nav.push("admin/event/${e.id}") },
                            listOf("Modifier" to { nav.push("admin/event/${e.id}") }, "Supprimer" to { toDelete = e })) {
                            Text(EventType.labels[e.type], fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = eventColor(e.type))
                            Text(e.date.day().shortDayFr() + (if (e.reason.isNotBlank()) " • ${e.reason}" else ""), fontSize = 13.sp)
                        }
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding().height(80.dp)) }
        }
    }
    toDelete?.let { e -> ConfirmDialog("Supprimer cet événement ?", EventType.labels[e.type] + " du " + e.date.day().shortFr(), onDismiss = { toDelete = null }, onConfirm = { vm.deleteEvent(e) }) }
}

// ---------------------------------------------------------------- Informations

@Composable
fun AdminInfosScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val infos by vm.infos.collectAsStateWithLifecycle()
    var toDelete by remember { mutableStateOf<Info?>(null) }
    ScreenScaffold(title = "Informations", top = false, fab = { AddFab("Information") { nav.push("admin/info/0") } }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(12.dp)) {
            if (infos.isEmpty()) item { EmptyState("Aucune information.", Icons.Default.Campaign) }
            else item {
                NpCard {
                    infos.forEachIndexed { i, info ->
                        if (i > 0) HorizontalDivider(color = DividerColor)
                        AdminRow(if (info.important) Danger else Green, { nav.push("admin/info/${info.id}") }, listOf(
                            "Modifier" to { nav.push("admin/info/${info.id}") },
                            (if (info.read) "Marquer non lue" else "Marquer lue") to { vm.setInfoRead(info.id, !info.read) },
                            "Supprimer" to { toDelete = info },
                        )) {
                            Text(info.title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${info.author} • ${info.date.day().shortFr()}", fontSize = 12.sp, color = TextSoft)
                        }
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding().height(80.dp)) }
        }
    }
    toDelete?.let { i -> ConfirmDialog("Supprimer cette information ?", i.title, onDismiss = { toDelete = null }, onConfirm = { vm.deleteInfo(i) }) }
}
