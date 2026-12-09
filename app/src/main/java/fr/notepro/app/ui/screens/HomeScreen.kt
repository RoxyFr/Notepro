package fr.notepro.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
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
import java.time.LocalDate
import java.time.temporal.IsoFields

@Composable
fun HomeScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val refs = rememberRefs()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val courses by vm.courses.collectAsStateWithLifecycle()
    val homework by vm.homework.collectAsStateWithLifecycle()
    val grades by vm.grades.collectAsStateWithLifecycle()
    val infos by vm.infos.collectAsStateWithLifecycle()
    val events by vm.events.collectAsStateWithLifecycle()
    val agenda by vm.agenda.collectAsStateWithLifecycle()
    val today = LocalDate.now()

    val banner = infos.filter { it.important && !it.read }.maxByOrNull { it.date }
    val todo = homework.filter { it.kind == HomeworkKind.HOMEWORK && it.dueDate in today.toEpochDay()..today.plusDays(7).toEpochDay() }
    var editMemo by remember { mutableStateOf(false) }

    ScreenScaffold(title = "Page d'accueil") { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).background(Gap),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            contentPadding = PaddingValues(top = 10.dp),
        ) {
            // ---------- Information importante (bandeau bleu)
            if (banner != null) item(key = "banner") {
                Box(Modifier.fillMaxWidth().background(InfoBlue).padding(14.dp)) {
                    Column {
                        Row(verticalAlignment = Alignment.Top) {
                            Icon(Icons.Default.Info, null, tint = Color.White, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(banner.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                if (banner.content.isNotBlank()) Text(banner.content, color = Color.White, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                            Icon(Icons.Default.Close, "Fermer", tint = Color.White,
                                modifier = Modifier.size(26.dp).clip(RoundedCornerShape(50)).clickable { vm.setInfoRead(banner.id, true) })
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            Modifier.align(Alignment.End).clip(RoundedCornerShape(50)).border(1.dp, Color.White, RoundedCornerShape(50))
                                .clickable { nav.push("info/${banner.id}") }.padding(horizontal = 14.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.Visibility, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Voir plus", color = Color.White, fontSize = 14.sp)
                        }
                    }
                }
            }

            // ---------- Pense-bête
            item(key = "memo") {
                HomeSection(title = "Pense-bête", decor = Icons.Default.Lightbulb, background = Yellow, titleColor = Color(0xFF6B5B2A)) {
                    Text(
                        profile.memo.ifBlank { "Touchez ici pour écrire un pense-bête." },
                        color = if (profile.memo.isBlank()) Color(0xFF6B5B2A) else Color(0xFF1E1E1E), fontSize = 15.sp,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 70.dp).clickable { editMemo = true }.padding(horizontal = 18.dp, vertical = 6.dp),
                    )
                }
            }

            // ---------- Travail à faire
            item(key = "todo") {
                HomeSection("Travail à faire pour les prochains jours", onSeeAll = { nav.goTop("homework") }, decor = Icons.AutoMirrored.Filled.Assignment) {
                    if (todo.isEmpty()) {
                        Text("Aucun travail à faire n'a été saisi pour cette semaine", color = TextMain, fontSize = 14.5.sp, textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp))
                    }
                    todo.groupBy { it.dueDate }.forEach { (date, list) ->
                        Text(dueLabel(date.day()), color = GreenDark, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.padding(start = 18.dp, top = 6.dp, bottom = 2.dp))
                        list.forEach { h -> HomeTodoRow(h, refs) { vm.setHomeworkDone(h.id, it) } }
                    }
                }
            }

            // ---------- Emploi du temps
            item(key = "edt") { HomeTimetable(courses, profile, refs) }

            // ---------- Dernières notes
            item(key = "grades") {
                HomeSection("Dernières notes", onSeeAll = { nav.goTop("grades/1") }, decor = Icons.Default.StarOutline) {
                    if (grades.isEmpty()) Text("Aucune note pour le moment", color = TextSoft, modifier = Modifier.padding(horizontal = 18.dp))
                    grades.take(7).forEachIndexed { i, g ->
                        if (i > 0) HorizontalDivider(color = DividerColor)
                        Row(
                            Modifier.fillMaxWidth().clickable { nav.goTop("grades/1") }.padding(horizontal = 18.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(refs.name(g.subjectId).uppercase(), fontWeight = FontWeight.Bold, fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(leDay(g.date.day()), fontSize = 14.sp, color = TextMain)
                            }
                            Spacer(Modifier.width(10.dp))
                            GradeBox(g)
                        }
                    }
                }
            }

            // ---------- Carnet de correspondance
            item(key = "carnet") {
                HomeSection("Carnet de correspondance", onSeeAll = { nav.goTop("absences") }, decor = Icons.Default.EventSeat) {
                    if (events.isEmpty()) Text("Aucun événement", color = TextSoft, modifier = Modifier.padding(horizontal = 18.dp))
                    events.take(4).forEachIndexed { i, e ->
                        if (i > 0) HorizontalDivider(color = DividerColor)
                        Row(
                            Modifier.fillMaxWidth().clickable { nav.goTop(if (e.type <= EventType.LATE) "absences" else "schoollife/0") }
                                .padding(horizontal = 18.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(eventIcon(e.type), null, tint = Color(0xFF2E9083), modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(eventTitle(e), fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                                Text(eventWhen(e), fontSize = 14.sp, color = TextMain)
                            }
                        }
                    }
                }
            }

            // ---------- Agenda
            item(key = "agenda") {
                val upcoming = agenda.filter { it.endDate >= today.toEpochDay() }.sortedBy { it.startDate }
                HomeSection("Agenda", onSeeAll = { nav.goTop("agenda") }, decor = Icons.Default.CalendarMonth) {
                    if (upcoming.isEmpty()) Text("Aucun événement à venir", color = TextSoft, modifier = Modifier.padding(horizontal = 18.dp))
                    upcoming.take(3).forEachIndexed { i, a -> AgendaRow(a, i) { nav.goTop("agenda") } }
                    if (upcoming.size > 3) {
                        Row(
                            Modifier.align(Alignment.End).padding(end = 16.dp, top = 8.dp).clip(RoundedCornerShape(50)).background(GradeBox)
                                .clickable { nav.goTop("agenda") }.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Default.Visibility, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("+${upcoming.size - 3}", color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // ---------- Pied de page
            item(key = "footer") {
                Column(Modifier.fillMaxWidth().background(if (IsDark) Color(0xFF4B4B4B) else Color(0xFFE4E4E4)).padding(vertical = 18.dp).navigationBarsPadding(),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Notepro — données fictives, 100 % hors ligne", fontSize = 11.sp, color = if (IsDark) Color(0xFFDDDDDD) else TextSoft)
                }
            }
        }
    }

    if (editMemo) {
        var text by remember { mutableStateOf(profile.memo) }
        AlertDialog(
            onDismissRequest = { editMemo = false },
            title = { Text("Pense-bête") },
            text = { NpTextField(text, { text = it }, "Votre texte", singleLine = false, minLines = 4) },
            confirmButton = { TextButton(onClick = { vm.setSetting("memo", text.trim()); editMemo = false }) { Text("Enregistrer") } },
            dismissButton = { TextButton(onClick = { editMemo = false }) { Text("Annuler") } },
        )
    }
}

@Composable
private fun HomeTodoRow(h: Homework, refs: Refs, onToggle: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(start = 18.dp, end = 8.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        ColorBar(refs.color(h.subjectId), width = 5.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(refs.name(h.subjectId).uppercase(), fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(h.description, fontSize = 14.sp, maxLines = 3, overflow = TextOverflow.Ellipsis,
                color = if (h.done) TextSoft else TextMain, textDecoration = if (h.done) TextDecoration.LineThrough else null)
        }
        Checkbox(checked = h.done, onCheckedChange = onToggle, colors = CheckboxDefaults.colors(checkedColor = Green))
    }
}

@Composable
private fun HomeTimetable(courses: List<Course>, profile: Profile, refs: Refs) {
    val nav = LocalAppNav.current
    val agenda by LocalVm.current.agenda.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    var offset by rememberSaveable { mutableIntStateOf(0) }
    val date = today.plusDays(offset.toLong())
    val dayCourses = remember(courses, profile, date) { courses.filter { it.occursOn(date, profile) }.sortedBy { it.startMin } }
    HomeSection(null, onSeeAll = { nav.goTop("timetable") }) {
        Row(
            Modifier.align(Alignment.CenterHorizontally).padding(top = 8.dp).width(200.dp)
                .border(1.dp, Color(0xFF2E9083), RoundedCornerShape(4.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { offset-- }, modifier = Modifier.size(40.dp)) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Jour précédent", tint = TextMain) }
            Text(
                when (offset) { 0 -> "Aujourd'hui"; -1 -> "Hier"; 1 -> "Demain"; else -> date.shortDayFr() },
                modifier = Modifier.weight(1f).clickable { offset = 0 }, textAlign = TextAlign.Center, fontSize = 16.sp, fontWeight = FontWeight.Medium,
            )
            IconButton(onClick = { offset++ }, modifier = Modifier.size(40.dp)) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Jour suivant", tint = TextMain) }
        }
        Text(
            weekLabel(date, profile), color = GreenDark, fontWeight = FontWeight.Bold, fontSize = 15.sp, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 6.dp),
        )
        val holiday = agenda.noClassOn(date)
        if (holiday != null) {
            HolidayBlock(holiday)
        } else if (dayCourses.isEmpty()) {
            Text(if (date.dayOfWeek.value >= 6) "Pas de cours (week-end)" else "Pas de cours ce jour", color = TextSoft, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp))
        } else {
            DayTimeline(dayCourses, refs, date) { nav.goTop("timetable") }
        }
    }
}

/** « Semaine S1 »/« S2 » (ou A/B selon les paramètres), sinon « Semaine 50 ». */
fun weekLabel(date: LocalDate, profile: Profile): String =
    if (profile.abEnabled) "Semaine ${profile.weekShort(profile.isWeekA(date))}"
    else "Semaine ${date.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)}"

@Composable
fun AgendaRow(a: AgendaEvent, index: Int, onClick: () -> Unit) {
    val start = a.startDate.day()
    val end = a.endDate.day()
    val bg = when (index) { 0 -> GradeBox; 1 -> if (IsDark) Color(0xFF1F3F3E) else GreenLight; else -> Color.Transparent }
    val onBg = if (index == 0) Color.White else TextMain
    Row(
        Modifier.fillMaxWidth().background(bg).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier.width(50.dp).clip(RoundedCornerShape(3.dp)).background(if (index == 0) Color(0xFF03463D) else DateTile).padding(vertical = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text("${start.dayOfMonth}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 17.sp)
            Text(start.format(java.time.format.DateTimeFormatter.ofPattern("MMM", java.util.Locale.FRENCH)), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 15.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(a.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = onBg)
            Text(if (start == end) "Le ${dayMonth(start)}" else "Du ${dayMonth(start)} au ${dayMonth(end)}", fontSize = 14.sp, color = onBg)
        }
    }
}

fun eventIcon(type: Int): ImageVector = when (type) {
    EventType.ABSENCE -> Icons.Default.EventSeat
    EventType.LATE -> Icons.AutoMirrored.Filled.DirectionsRun
    EventType.PUNISHMENT -> Icons.Default.Gavel
    EventType.ENCOURAGEMENT -> Icons.Default.ThumbUp
    else -> Icons.Default.Visibility
}

fun eventTitle(e: SchoolEvent): String = when (e.type) {
    EventType.ABSENCE -> if (e.justified) "Absence justifiée" else "Absence non justifiée"
    EventType.LATE -> if (e.justified) "Retard justifié" else "Retard non justifié"
    else -> EventType.labels[e.type] + if (e.reason.isNotBlank()) " : ${e.reason}" else ""
}

fun eventWhen(e: SchoolEvent): String {
    val d = leDay(e.date.day())
    return when (e.type) {
        EventType.ABSENCE -> "$d de ${hmP(e.startMin)} à ${hmP(e.endMin)}"
        EventType.LATE -> "$d à ${hmP(e.startMin)}"
        else -> d + if (e.author.isNotBlank()) " — ${e.author}" else ""
    }
}
