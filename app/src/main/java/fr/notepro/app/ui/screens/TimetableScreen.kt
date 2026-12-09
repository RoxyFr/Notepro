package fr.notepro.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import kotlinx.coroutines.launch
import java.time.LocalDate

private const val CENTER = 5000

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimetableScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val refs = rememberRefs()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val courses by vm.courses.collectAsStateWithLifecycle()
    val agenda by vm.agenda.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() }
    val pager = rememberPagerState(initialPage = CENTER) { CENTER * 2 }
    val scope = rememberCoroutineScope()
    val date = today.plusDays((pager.currentPage - CENTER).toLong())
    var selected by remember { mutableStateOf<Course?>(null) }
    var weekView by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var weekStart by androidx.compose.runtime.saveable.rememberSaveable { mutableLongStateOf(mondayOf(today).toEpochDay()) }

    fun goTo(d: LocalDate) = scope.launch { pager.animateScrollToPage(CENTER + (d.toEpochDay() - today.toEpochDay()).toInt()) }

    val pdfLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.CreateDocument("application/pdf")
    ) { uri -> uri?.let { vm.exportWeekPdf(it, if (weekView) LocalDate.ofEpochDay(weekStart) else mondayOf(date)) } }

    ScreenScaffold(
        title = "Emploi du temps",
        actions = {
            IconButton(onClick = {
                if (!weekView) weekStart = mondayOf(date).toEpochDay()
                weekView = !weekView
            }) {
                Icon(if (weekView) Icons.Default.ViewDay else Icons.Default.CalendarViewWeek,
                    if (weekView) "Vue jour" else "Vue semaine", tint = Color.White)
            }
        },
        fab = {
            FloatingActionButton(
                onClick = { pdfLauncher.launch("emploi-du-temps-${if (weekView) LocalDate.ofEpochDay(weekStart) else mondayOf(date)}.pdf") },
                containerColor = Green, contentColor = Color.White, shape = CircleShape,
            ) { Icon(Icons.Default.PictureAsPdf, "Exporter la semaine en PDF") }
        },
    ) { padding ->
        if (weekView) {
            WeekView(LocalDate.ofEpochDay(weekStart), courses, agenda, profile, refs, Modifier.padding(padding),
                onWeek = { weekStart = it.toEpochDay() }, onCourse = { selected = it })
        } else Column(Modifier.fillMaxSize().padding(padding).background(Gap)) {
            // Navigation par jour, façon Pronote : « <  Demain  > »
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp).padding(top = 10.dp)
                    .clip(RoundedCornerShape(4.dp)).background(CardSurface)
                    .border(1.dp, CardBorder, RoundedCornerShape(4.dp)).height(46.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage - 1) } }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Jour précédent", tint = TextMain)
                }
                Text(
                    dayNavLabel(date, today), fontWeight = FontWeight.Bold, fontSize = 17.sp, color = TextMain,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    modifier = Modifier.weight(1f).clickable { goTo(today) },
                )
                IconButton(onClick = { scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Jour suivant", tint = TextMain)
                }
            }
            Text(
                weekLabel(date, profile), color = GreenDark, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
            )
            HorizontalPager(state = pager, modifier = Modifier.fillMaxSize(), beyondViewportPageCount = 1) { page ->
                val d = today.plusDays((page - CENTER).toLong())
                val dayCourses = remember(courses, profile, d) { courses.filter { it.occursOn(d, profile) }.sortedBy { it.startMin } }
                val holiday = agenda.noClassOn(d)
                if (holiday != null) {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) { HolidayBlock(holiday) }
                } else if (dayCourses.isEmpty()) {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                        EmptyState(if (d.dayOfWeek.value >= 6) "Pas de cours ce jour (week-end)" else "Pas de cours ce jour", Icons.Default.EventAvailable)
                        TextButton(onClick = { nav.push("admin/course/0?day=${d.dayOfWeek.value}") }, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                            Icon(Icons.Default.Add, null, tint = Green); Text(" Ajouter un cours", color = Green)
                        }
                    }
                } else {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        DayTimeline(dayCourses, refs, d) { selected = it }
                        Spacer(Modifier.navigationBarsPadding().height(90.dp))
                    }
                }
            }
        }
    }

    selected?.let { c ->
        ModalBottomSheet(onDismissRequest = { selected = null }, containerColor = CardSurface) {
            Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ColorDot(refs.color(c.subjectId), 16.dp); Spacer(Modifier.width(10.dp))
                    Text(refs.name(c.subjectId), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
                Spacer(Modifier.height(10.dp))
                DetailLine(Icons.Default.Schedule, "${DAY_NAMES[c.dayOfWeek - 1]} de ${hm(c.startMin)} à ${hm(c.endMin)}")
                refs.teacherOf(c).takeIf { it.isNotBlank() }?.let { DetailLine(Icons.Default.Person, it) }
                if (c.room.isNotBlank()) DetailLine(Icons.Default.MeetingRoom, "Salle ${c.room}")
                if (c.groupName.isNotBlank()) DetailLine(Icons.Default.Groups, "Groupe [${c.groupName}]")
                if (c.tag.isNotBlank()) DetailLine(Icons.Default.Label, c.tag)
                DetailLine(Icons.Default.DateRange, if (c.weekMode == WeekMode.SPECIFIC) "Semaine du ${c.specificWeek.day().shortFr()}" else LocalProfile.current.weekModeLabel(c.weekMode))
                if (c.status != 0) DetailLine(Icons.Default.Warning, CourseStatus.labels.getOrElse(c.status) { "" }, statusColor(c.status))
                if (c.memo.isNotBlank()) DetailLine(Icons.Default.Notes, c.memo)
                Spacer(Modifier.height(12.dp))
                Button(onClick = { selected = null; nav.push("admin/course/${c.id}") }, colors = ButtonDefaults.buttonColors(containerColor = Green), modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Default.Edit, null); Spacer(Modifier.width(6.dp)); Text("Modifier ce cours")
                }
            }
        }
    }
}

@Composable
fun DetailLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, color: Color = TextMain) {
    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Green, modifier = Modifier.size(20.dp)); Spacer(Modifier.width(12.dp)); Text(text, color = color)
    }
}

/** « Aujourd'hui », « Demain », « Hier », sinon « lundi 15 déc. ». */
fun dayNavLabel(d: LocalDate, today: LocalDate): String = when (d) {
    today -> "Aujourd'hui"
    today.plusDays(1) -> "Demain"
    today.minusDays(1) -> "Hier"
    else -> d.format(java.time.format.DateTimeFormatter.ofPattern("EEEE d MMM", java.util.Locale.FRENCH))
}

/** Vue semaine : grille lundi → vendredi (samedi s'il y a cours), comme la vue « Semaine » de Pronote. */
@Composable
private fun WeekView(
    monday: LocalDate, courses: List<Course>, agenda: List<AgendaEvent>, profile: Profile, refs: Refs,
    modifier: Modifier, onWeek: (LocalDate) -> Unit, onCourse: (Course) -> Unit,
) {
    val today = LocalDate.now()
    val nowMin = java.time.LocalTime.now().let { it.hour * 60 + it.minute }
    val allDays = (0..6).map { monday.plusDays(it.toLong()) }
    val perDay = allDays.map { d -> if (agenda.noClassOn(d) != null) emptyList() else courses.filter { it.occursOn(d, profile) } }
    val shown = when { perDay[6].isNotEmpty() -> 7; perDay[5].isNotEmpty() -> 6; else -> 5 }
    val all = perDay.take(shown).flatten()
    val startMin = ((all.minOfOrNull { it.startMin } ?: (8 * 60)) / 60) * 60
    val endMin = (((all.maxOfOrNull { it.endMin } ?: (17 * 60)) + 59) / 60) * 60
    val perMin = 1.15f // dp par minute
    val gridH = ((endMin - startMin) * perMin).dp
    val fmt = java.time.format.DateTimeFormatter.ofPattern("d MMM", java.util.Locale.FRENCH)

    Column(modifier.fillMaxSize().background(Gap)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 10.dp).padding(top = 10.dp)
                .clip(RoundedCornerShape(4.dp)).background(CardSurface)
                .border(1.dp, CardBorder, RoundedCornerShape(4.dp)).height(46.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = { onWeek(monday.minusWeeks(1)) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Semaine précédente", tint = TextMain) }
            Text(
                "Du ${monday.format(fmt)} au ${allDays[shown - 1].format(fmt)}", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextMain,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.weight(1f).clickable { onWeek(mondayOf(today)) },
            )
            IconButton(onClick = { onWeek(monday.plusWeeks(1)) }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Semaine suivante", tint = TextMain) }
        }
        Text(
            weekLabel(monday, profile), color = GreenDark, fontWeight = FontWeight.Bold, fontSize = 16.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        )
        // En-têtes des jours
        Row(Modifier.fillMaxWidth().padding(start = 40.dp, end = 4.dp)) {
            (0 until shown).forEach { i ->
                val d = allDays[i]
                val isToday = d == today
                Column(Modifier.weight(1f).padding(horizontal = 1.dp).clip(RoundedCornerShape(4.dp))
                    .background(if (isToday) Green else Color.Transparent).padding(vertical = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(DAY_SHORT[i], fontSize = 11.sp, color = if (isToday) Color.White else TextSoft)
                    Text("${d.dayOfMonth}", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = if (isToday) Color.White else TextMain)
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Row(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(end = 4.dp, bottom = 90.dp)) {
            // Colonne des heures
            Box(Modifier.width(40.dp).height(gridH)) {
                var m = startMin
                while (m < endMin) {
                    Text("${m / 60}h", fontSize = 11.sp, color = TextSoft,
                        modifier = Modifier.offset(y = ((m - startMin) * perMin).dp - 1.dp).padding(start = 6.dp))
                    m += 60
                }
            }
            (0 until shown).forEach { i ->
                val d = allDays[i]
                val holiday = agenda.noClassOn(d)
                Box(Modifier.weight(1f).height(gridH).padding(horizontal = 1.dp)) {
                    // Lignes des heures
                    var m = startMin
                    while (m <= endMin) {
                        Box(Modifier.fillMaxWidth().height(1.dp).offset(y = ((m - startMin) * perMin).dp).background(DividerColor))
                        m += 60
                    }
                    if (holiday != null) {
                        Box(Modifier.fillMaxSize().clip(RoundedCornerShape(4.dp)).background(Track.copy(alpha = .5f)), contentAlignment = Alignment.Center) {
                            Text(holiday.title, fontSize = 10.sp, color = TextSoft, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(2.dp))
                        }
                    }
                    perDay[i].forEach { c ->
                        val past = d == today && c.endMin <= nowMin
                        val col = if (past) Color(0xFF8A8A8A) else refs.color(c.subjectId)
                        val cancelled = c.status == 1 || c.status == 2
                        Column(
                            Modifier.fillMaxWidth()
                                .offset(y = ((c.startMin - startMin) * perMin).dp + 1.dp)
                                .height(((c.endMin - c.startMin) * perMin).dp - 2.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(col.copy(alpha = if (IsDark) .28f else .18f))
                                .clickable { onCourse(c) }
                                .padding(start = 0.dp),
                        ) {
                            Row(Modifier.fillMaxSize()) {
                                Box(Modifier.width(3.dp).fillMaxHeight().background(col))
                                Column(Modifier.padding(horizontal = 3.dp, vertical = 2.dp)) {
                                    Text(refs.name(c.subjectId).uppercase(), fontSize = 9.5.sp, lineHeight = 11.sp, fontWeight = FontWeight.Bold,
                                        color = if (past) TextSoft else TextMain, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                        textDecoration = if (cancelled) androidx.compose.ui.text.style.TextDecoration.LineThrough else null)
                                    if (c.room.isNotBlank()) Text(c.room, fontSize = 9.sp, lineHeight = 10.sp, color = TextSoft, maxLines = 1)
                                    if (c.status != 0 || c.tag.isNotBlank()) Box(Modifier.padding(top = 1.dp).size(6.dp).clip(CircleShape)
                                        .background(if (c.tag.isNotBlank() || c.status in 1..2) Pink else Color(0xFF1173D4)))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
