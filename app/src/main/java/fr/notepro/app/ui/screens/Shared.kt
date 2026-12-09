package fr.notepro.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.material.icons.filled.BeachAccess
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.notepro.app.data.*
import fr.notepro.app.ui.LocalVm
import fr.notepro.app.ui.components.*
import fr.notepro.app.ui.theme.*
import fr.notepro.app.util.*

/** Accès pratique aux données de référence. */
class Refs(val subjects: Map<Long, Subject>, val teachers: Map<Long, Teacher>) {
    fun subject(id: Long) = subjects[id]
    fun color(id: Long) = subjects[id]?.let { Color(it.color) } ?: Color.Gray
    fun name(id: Long) = subjects[id]?.name ?: "Matière supprimée"
    fun teacherOf(c: Course): String =
        (c.teacherId ?: subjects[c.subjectId]?.teacherId)?.let { teachers[it]?.name } ?: ""
    fun teacherOfSubject(subjectId: Long) = subjects[subjectId]?.teacherId?.let { teachers[it]?.name } ?: ""
}

@Composable
fun rememberRefs(): Refs {
    val vm = LocalVm.current
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val teachers by vm.teachers.collectAsStateWithLifecycle()
    return remember(subjects, teachers) { Refs(subjects.associateBy { it.id }, teachers.associateBy { it.id }) }
}

fun statusColor(status: Int) = when (status) {
    1, 2 -> Danger
    3, 4 -> Orange
    5, 6 -> Color(0xFF3F7FD6)
    else -> Green
}

@Composable
fun CourseRow(c: Course, refs: Refs, onClick: (() -> Unit)? = null) {
    val cancelled = c.status == 1 || c.status == 2
    BarRow(refs.color(c.subjectId), onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                refs.name(c.subjectId), fontWeight = FontWeight.Bold, fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                textDecoration = if (cancelled) TextDecoration.LineThrough else null, modifier = Modifier.weight(1f, fill = false),
            )
        }
        val teacher = refs.teacherOf(c)
        if (teacher.isNotBlank()) Text(teacher, fontSize = 13.sp, color = TextSoft)
        if (c.room.isNotBlank()) Text(c.room, fontSize = 13.sp, color = TextSoft)
        if (c.status != CourseStatus.NORMAL) {
            Spacer(Modifier.height(3.dp)); Tag(CourseStatus.labels[c.status], statusColor(c.status), filled = true)
        }
        if (c.memo.isNotBlank()) Text(c.memo, fontSize = 12.sp, color = TextSoft)
    }
}

@Composable
fun TimedCourseRow(c: Course, refs: Refs, onClick: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(start = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        TimeColumn(c.startMin, c.endMin)
        Box(Modifier.weight(1f)) { CourseRow(c, refs, onClick) }
    }
}

@Composable
fun GradeValue(g: Grade, big: Boolean = false) {
    val color = when {
        g.special != GradeSpecial.NORMAL -> TextSoft
        else -> TextMain
    }
    Row(verticalAlignment = Alignment.Bottom) {
        Text(gradeText(g), fontWeight = FontWeight.Bold, fontSize = if (big) 22.sp else 17.sp, color = color)
        if (g.special == GradeSpecial.NORMAL && g.scale != 20.0) Text("/${num(g.scale)}", fontSize = 12.sp, color = TextSoft, modifier = Modifier.padding(bottom = 2.dp))
    }
}

@Composable
fun HomeworkRow(h: Homework, refs: Refs, showDate: Boolean = false, onToggle: ((Boolean) -> Unit)?, onClick: (() -> Unit)? = null) {
    BarRow(refs.color(h.subjectId), onClick = onClick, trailing = if (onToggle != null && h.kind == HomeworkKind.HOMEWORK) ({
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            androidx.compose.material3.Checkbox(
                checked = h.done, onCheckedChange = onToggle,
                colors = androidx.compose.material3.CheckboxDefaults.colors(checkedColor = Green),
            )
            Text(if (h.done) "Fait" else "Non fait", fontSize = 10.sp, color = if (h.done) Green else TextSoft)
        }
    }) else null) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(refs.name(h.subjectId), fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f, fill = false), maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.width(6.dp))
            DifficultyDots(h.difficulty)
        }
        if (h.kind == HomeworkKind.EVALUATION && h.title.isNotBlank()) Text(h.title, fontWeight = FontWeight.Medium, fontSize = 13.5.sp)
        if (showDate) Text(dueLabel(h.dueDate.day()), fontSize = 12.sp, color = GreenDark, fontWeight = FontWeight.Medium)
        Text(
            h.description, fontSize = 13.5.sp, color = if (h.done) TextSoft else TextMain, maxLines = 3, overflow = TextOverflow.Ellipsis,
            textDecoration = if (h.done) TextDecoration.LineThrough else null,
        )
        val extra = listOfNotNull(
            if (h.durationMin > 0) "Durée estimée : ${h.durationMin} min" else null,
            "Donné le ${h.givenDate.day().shortFr()}",
        ).joinToString(" • ")
        Text(extra, fontSize = 11.5.sp, color = TextSoft)
        val atts by fr.notepro.app.ui.LocalVm.current.attachments.collectAsStateWithLifecycle()
        AttachmentChips(atts.filter { it.ownerType == Attachment.HOMEWORK && it.ownerId == h.id })
    }
}

/** Heure façon Pronote : « 9h00 », « 14h50 ». */
fun hmP(min: Int): String = "${min / 60}h%02d".format(min % 60)

/** Journée façon Pronote : heures à gauche, barre de couleur, « Pas de cours » dans les trous. */
/** Un trou plus long que ça affiche « Pas de cours » (comme Pronote : 15 min de pause ne compte pas). */
private const val GAP_MIN = 15

@Composable
fun DayTimeline(dayCourses: List<Course>, refs: Refs, date: java.time.LocalDate, onClick: ((Course) -> Unit)? = null) {
    val now = java.time.LocalTime.now().let { it.hour * 60 + it.minute }
    val isToday = date == java.time.LocalDate.now()
    Column(Modifier.fillMaxWidth()) {
        dayCourses.forEachIndexed { i, c ->
            if (i > 0) {
                val prevEnd = dayCourses[i - 1].endMin
                if (c.startMin - prevEnd > GAP_MIN) GapRow(prevEnd)
            }
            val next = dayCourses.getOrNull(i + 1)
            // Comme Pronote : l'heure de fin n'apparaît que si rien d'autre ne l'affiche juste en dessous
            val showEnd = next == null || (next.startMin > c.endMin && next.startMin - c.endMin <= GAP_MIN)
            CourseTimelineRow(c, refs, current = isToday && now in c.startMin until c.endMin, past = isToday && c.endMin <= now, showEnd = showEnd, onClick = onClick?.let { { it(c) } })
        }
    }
}

@Composable
private fun GapRow(start: Int) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(IntrinsicSize.Min).padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(hmP(start), color = TextSoft, fontSize = 14.sp, textAlign = androidx.compose.ui.text.style.TextAlign.End, modifier = Modifier.width(50.dp))
        Spacer(Modifier.width(8.dp))
        ColorBar(Color(0xFF7A7A7A), height = 40.dp, width = 6.dp)
        Spacer(Modifier.width(10.dp))
        Text("Pas de cours", color = TextSoft, fontSize = 14.5.sp, fontWeight = FontWeight.Medium, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
    }
}

@Composable
fun CourseTimelineRow(c: Course, refs: Refs, current: Boolean = false, past: Boolean = false, showEnd: Boolean = true, onClick: (() -> Unit)? = null) {
    val cancelled = c.status == 1 || c.status == 2
    val lines = listOfNotNull(
        c.memo.takeIf { it.isNotBlank() },
        refs.teacherOf(c).takeIf { it.isNotBlank() },
        c.groupName.takeIf { it.isNotBlank() }?.let { "[$it]" },
        c.room.takeIf { it.isNotBlank() },
    )
    val statusLabel = if (c.status != CourseStatus.NORMAL) CourseStatus.labels.getOrElse(c.status) { "" } else ""
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 8.dp).height(IntrinsicSize.Min)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(4.dp))
            .then(if (current) Modifier.background(Highlight) else Modifier)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(vertical = 8.dp),
    ) {
        Column(Modifier.width(50.dp).fillMaxHeight(), horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.SpaceBetween) {
            // Cours déjà terminé aujourd'hui : tout passe en gris, comme Pronote
            val timeColor = if (past) TextSoft else TextMain
            Text(hmP(c.startMin), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = timeColor)
            if (showEnd) Text(hmP(c.endMin), fontSize = 15.sp, color = timeColor, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.width(8.dp))
        ColorBar(if (past) Color(0xFF8A8A8A) else refs.color(c.subjectId), width = 6.dp)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f).heightIn(min = 62.dp).padding(end = 12.dp)) {
            Text(
                refs.name(c.subjectId).uppercase(), fontWeight = FontWeight.Bold, fontSize = 15.sp, color = if (past) TextSoft else TextMain,
                maxLines = 1, overflow = TextOverflow.Ellipsis, textDecoration = if (cancelled) TextDecoration.LineThrough else null,
            )
            lines.forEach { Text(it, fontSize = 14.5.sp, color = if (past) TextSoft else TextMain, lineHeight = 19.sp) }
            if (statusLabel.isNotBlank() || c.tag.isNotBlank()) {
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End)) {
                    if (c.tag.isNotBlank()) PinkBadge(c.tag)
                    if (statusLabel.isNotBlank()) StatusBadge(c.status, statusLabel)
                }
            }
        }
    }
}

/** Badge d'état du cours, coloré comme sur Pronote (rose = absence/annulation, bleu = modification). */
@Composable
fun StatusBadge(status: Int, text: String) {
    val blue = status >= 3
    Box(Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(2.dp)).background(if (blue) Color(0xFF1173D4) else Pink).padding(horizontal = 8.dp, vertical = 3.dp)) {
        Text(text, color = if (blue) Color.White else Color(0xFF2A1A1A), fontSize = 12.5.sp)
    }
}

/** Jour de vacances (ou férié) : remplace la liste des cours. */
@Composable
fun HolidayBlock(ev: AgendaEvent) {
    val s = ev.startDate.day(); val e = ev.endDate.day()
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        androidx.compose.material3.Icon(androidx.compose.material.icons.Icons.Filled.BeachAccess, null, tint = GreenDark, modifier = Modifier.size(44.dp))
        Spacer(Modifier.height(10.dp))
        Text(ev.title, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = TextMain, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Text(if (s == e) "Le ${dayMonth(s)}" else "Du ${dayMonth(s)} au ${dayMonth(e)}", color = TextSoft, fontSize = 14.sp)
        Spacer(Modifier.height(4.dp))
        Text("Pas de cours", color = TextSoft, fontSize = 14.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
    }
}
