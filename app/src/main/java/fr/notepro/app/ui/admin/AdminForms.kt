package fr.notepro.app.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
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

private val numberKb = KeyboardOptions(keyboardType = KeyboardType.Decimal)
private val capsKb = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)

/** Écran de formulaire commun : bouton ✓ en haut, Enregistrer / Supprimer en bas. */
@Composable
fun FormScreen(
    title: String,
    canSave: Boolean = true,
    error: String? = null,
    deleteText: String? = null,
    onDelete: (() -> Unit)? = null,
    onSave: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    var confirm by remember { mutableStateOf(false) }
    ScreenScaffold(title = title, top = false, actions = {
        IconButton(onClick = onSave, enabled = canSave) { Icon(Icons.Default.Check, "Enregistrer") }
    }) { padding ->
        FormColumn(padding) {
            content()
            if (error != null) Text(error, color = Danger, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
            SaveBar(enabled = canSave, onDelete = onDelete?.let { { confirm = true } }, onSave = onSave)
            Spacer(Modifier.navigationBarsPadding())
        }
    }
    if (confirm && onDelete != null) {
        ConfirmDialog("Supprimer ?", deleteText ?: "Cette action est définitive.", onDismiss = { confirm = false }, onConfirm = onDelete)
    }
}

@Composable
private fun subjectOptions(subjects: List<Subject>) = subjects.map { it.id to it.name }

@Composable
private fun SubjectSelect(subjects: List<Subject>, selected: Long, onSelect: (Long) -> Unit) {
    val colors = subjects.associate { it.id to Color(it.color) }
    if (subjects.isEmpty()) { NoSubjectHint(); return }
    SelectField("Matière", subjectOptions(subjects), selected, onSelect, leading = { id -> ColorDot(colors[id] ?: Color.LightGray, 14.dp) })
}

// ---------------------------------------------------------------- Matière

@Composable
fun SubjectFormScreen(id: Long) {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val teachers by vm.teachers.collectAsStateWithLifecycle()
    val existing = subjects.firstOrNull { it.id == id }
    var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var color by remember(existing?.id) { mutableIntStateOf(existing?.color ?: SUBJECT_PALETTE[(subjects.size * 5) % SUBJECT_PALETTE.size]) }
    var teacherId by remember(existing?.id) { mutableStateOf(existing?.teacherId) }
    FormScreen(
        title = if (existing == null) "Nouvelle matière" else "Modifier la matière",
        canSave = name.isNotBlank(),
        onDelete = existing?.let { { vm.deleteSubject(it); nav.back() } },
        deleteText = "Les cours, devoirs, notes et contenus liés seront aussi supprimés.",
        onSave = { vm.saveSubject(Subject(existing?.id ?: 0, name.trim(), color, teacherId)); nav.back() },
    ) {
        NpTextField(name, { name = it }, "Nom de la matière", keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters))
        SelectField("Professeur", listOf<Pair<Long?, String>>(null to "Aucun") + teachers.map { it.id to it.name }, teacherId, { teacherId = it })
        TextButton(onClick = { nav.push("admin/teacher/0") }) { Text("+ Créer un nouveau professeur", color = Green) }
        FieldLabel("Couleur")
        ColorPicker(color) { color = it }
        FieldLabel("Aperçu")
        NpCard { BarRow(Color(color)) { Text(name.ifBlank { "MATIÈRE" }, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold); Text(teachers.firstOrNull { it.id == teacherId }?.name ?: "", fontSize = 13.sp, color = TextSoft) } }
    }
}

// ---------------------------------------------------------------- Professeur

@Composable
fun TeacherFormScreen(id: Long) {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val teachers by vm.teachers.collectAsStateWithLifecycle()
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val existing = teachers.firstOrNull { it.id == id }
    var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var selected by remember(existing?.id) { mutableStateOf(subjects.filter { existing != null && it.teacherId == existing.id }.map { it.id }.toSet()) }
    FormScreen(
        title = if (existing == null) "Nouveau professeur" else "Modifier le professeur",
        canSave = name.isNotBlank(),
        onDelete = existing?.let { { vm.deleteTeacher(it); nav.back() } },
        onSave = { vm.saveTeacher(Teacher(existing?.id ?: 0, name.trim()), selected); nav.back() },
    ) {
        NpTextField(name, { name = it }, "Nom (ex. : M. DUPONT J.)", keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
        FieldLabel("Matières enseignées")
        if (subjects.isEmpty()) Text("Aucune matière pour l'instant.", color = TextSoft)
        subjects.forEach { s ->
            val other = s.teacherId != null && s.teacherId != existing?.id && s.id !in selected
            Row(Modifier.fillMaxWidth().clickable { selected = if (s.id in selected) selected - s.id else selected + s.id }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                Checkbox(checked = s.id in selected, onCheckedChange = { selected = if (it) selected + s.id else selected - s.id }, colors = CheckboxDefaults.colors(checkedColor = Green))
                ColorDot(Color(s.color)); Spacer(Modifier.width(8.dp))
                Column {
                    Text(s.name)
                    if (other) Text("Actuellement : ${teachers.firstOrNull { it.id == s.teacherId }?.name}", fontSize = 11.sp, color = TextSoft)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Cours

@Composable
fun CourseFormScreen(id: Long, defaultDay: Int) {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val teachers by vm.teachers.collectAsStateWithLifecycle()
    val courses by vm.courses.collectAsStateWithLifecycle()
    val existing = courses.firstOrNull { it.id == id }
    val k = existing?.id
    var subjectId by remember(k) { mutableLongStateOf(existing?.subjectId ?: subjects.firstOrNull()?.id ?: 0L) }
    LaunchedEffect(subjects) { if (subjectId == 0L && subjects.isNotEmpty()) subjectId = subjects.first().id }
    var teacherId by remember(k) { mutableStateOf(existing?.teacherId) }
    var room by remember(k) { mutableStateOf(existing?.room ?: "") }
    var days by remember(k) { mutableStateOf(setOf(existing?.dayOfWeek ?: defaultDay.coerceIn(1, 7))) }
    var start by remember(k) { mutableIntStateOf(existing?.startMin ?: (8 * 60)) }
    var end by remember(k) { mutableIntStateOf(existing?.endMin ?: (9 * 60)) }
    var weekMode by remember(k) { mutableIntStateOf(existing?.weekMode ?: WeekMode.ALL) }
    var specific by remember(k) { mutableLongStateOf(existing?.specificWeek?.takeIf { it > 0 } ?: mondayOf(LocalDate.now()).toEpochDay()) }
    var status by remember(k) { mutableIntStateOf(existing?.status ?: 0) }
    var memo by remember(k) { mutableStateOf(existing?.memo ?: "") }
    var groupName by remember(k) { mutableStateOf(existing?.groupName ?: "") }
    var tag by remember(k) { mutableStateOf(existing?.tag ?: "") }
    val subjectTeacher = subjects.firstOrNull { it.id == subjectId }?.teacherId?.let { tid -> teachers.firstOrNull { it.id == tid }?.name }

    val error = when {
        subjectId == 0L -> "Choisissez une matière."
        end <= start -> "L'heure de fin doit être après l'heure de début."
        days.isEmpty() -> "Choisissez au moins un jour."
        else -> null
    }
    FormScreen(
        title = if (existing == null) "Nouveau cours" else "Modifier le cours",
        canSave = error == null, error = error,
        onDelete = existing?.let { { vm.deleteCourse(it); nav.back() } },
        onSave = {
            val base = Course(existing?.id ?: 0, subjectId, teacherId, room.trim(), days.min(), start, end, weekMode,
                if (weekMode == WeekMode.SPECIFIC) mondayOf(LocalDate.ofEpochDay(specific)).toEpochDay() else 0, status, memo.trim(),
                groupName = groupName.trim(), tag = tag.trim())
            val sorted = days.sorted()
            vm.saveCourses(listOf(base.copy(dayOfWeek = sorted.first())) + sorted.drop(1).map { base.copy(id = 0, dayOfWeek = it) })
            if (sorted.size > 1) vm.toast("${sorted.size} cours enregistrés")
            nav.back()
        },
    ) {
        SubjectSelect(subjects, subjectId) { subjectId = it }
        SelectField(
            "Professeur",
            listOf<Pair<Long?, String>>(null to "Professeur de la matière${subjectTeacher?.let { " ($it)" } ?: ""}") + teachers.map { it.id to it.name },
            teacherId, { teacherId = it },
        )
        NpTextField(room, { room = it }, "Salle (ex. : B209 INFO)", keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters))
        NpTextField(groupName, { groupName = it }, "Groupe (affiché entre crochets, ex. : 3B.1)", keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters))
        FieldLabel(if (existing == null) "Jour(s) — plusieurs possibles" else "Jour(s) — choisir plusieurs jours crée des copies")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            (1..7).forEach { d ->
                val sel = d in days
                Box(
                    Modifier.weight(1f).height(42.dp)
                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(6.dp))
                        .background(if (sel) Green else CardSurface)
                        .border(1.dp, if (sel) Green else CardBorder, androidx.compose.foundation.shape.RoundedCornerShape(6.dp))
                        .clickable { days = if (sel) days - d else days + d },
                    contentAlignment = Alignment.Center,
                ) { Text(DAY_NAMES[d - 1].take(3), fontSize = 13.sp, color = if (sel) Color.White else TextMain, maxLines = 1) }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TimeField("Début", start, Modifier.weight(1f)) { start = it; if (end <= it) end = it + 60 }
            TimeField("Fin", end, Modifier.weight(1f)) { end = it }
        }
        Text("Durée : ${(end - start).coerceAtLeast(0)} min", fontSize = 12.sp, color = TextSoft)
        FieldLabel("Semaines")
        SelectField("Le cours a lieu", WeekMode.labels.indices.map { it to LocalProfile.current.weekModeLabel(it) }, weekMode, { weekMode = it })
        if (weekMode == WeekMode.SPECIFIC) {
            DateField("Semaine (choisir un jour de la semaine)", specific) { specific = it }
            Text("Semaine du ${mondayOf(LocalDate.ofEpochDay(specific)).longFrYear()}", fontSize = 12.sp, color = TextSoft)
        }
        SelectField("Statut", CourseStatus.labels.mapIndexed { i, l -> i to l }, status, { status = it })
        NpTextField(memo, { memo = it }, "Ligne d'info (facultatif, ex. : Site Rabelais)", singleLine = false, keyboardOptions = capsKb)
        NpTextField(tag, { tag = it }, "Étiquette rose (facultatif, ex. : Conseil de classe)", keyboardOptions = capsKb)
    }
}

// ---------------------------------------------------------------- Devoir / évaluation

@Composable
fun HomeworkFormScreen(id: Long, defaultKind: Int) {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val homework by vm.homework.collectAsStateWithLifecycle()
    val existing = homework.firstOrNull { it.id == id }
    val k = existing?.id
    val today = LocalDate.now()
    var kind by remember(k) { mutableIntStateOf(existing?.kind ?: defaultKind) }
    var subjectId by remember(k) { mutableLongStateOf(existing?.subjectId ?: subjects.firstOrNull()?.id ?: 0L) }
    LaunchedEffect(subjects) { if (subjectId == 0L && subjects.isNotEmpty()) subjectId = subjects.first().id }
    var title by remember(k) { mutableStateOf(existing?.title ?: "") }
    var description by remember(k) { mutableStateOf(existing?.description ?: "") }
    var given by remember(k) { mutableLongStateOf(existing?.givenDate ?: today.toEpochDay()) }
    var due by remember(k) { mutableLongStateOf(existing?.dueDate ?: today.plusDays(1).toEpochDay()) }
    var difficulty by remember(k) { mutableIntStateOf(existing?.difficulty ?: 0) }
    var duration by remember(k) { mutableStateOf(existing?.durationMin?.takeIf { it > 0 }?.toString() ?: "") }
    var done by remember(k) { mutableStateOf(existing?.done ?: false) }
    val allAtts by vm.attachments.collectAsStateWithLifecycle()
    val atts = remember(k) { mutableStateListOf(*allAtts.filter { k != null && it.ownerType == Attachment.HOMEWORK && it.ownerId == k }.toTypedArray()) }
    val error = when {
        subjectId == 0L -> "Choisissez une matière."
        kind == 0 && description.isBlank() -> "Ajoutez une description."
        kind == 1 && title.isBlank() && description.isBlank() -> "Ajoutez un intitulé."
        else -> null
    }
    FormScreen(
        title = when { existing != null -> "Modifier"; kind == 1 -> "Nouvelle évaluation"; else -> "Nouveau devoir" },
        canSave = error == null, error = error,
        onDelete = existing?.let { { vm.deleteHomework(it); nav.back() } },
        onSave = {
            vm.saveHomework(Homework(existing?.id ?: 0, subjectId, kind, title.trim(), description.trim(), given, due, difficulty,
                duration.toIntOrNull() ?: 0, done && kind == 0), atts.toList())
            nav.back()
        },
    ) {
        ChipsRow(listOf(0 to "Devoir", 1 to "Évaluation / contrôle"), kind, { kind = it })
        SubjectSelect(subjects, subjectId) { subjectId = it }
        if (kind == 1) NpTextField(title, { title = it }, "Intitulé (ex. : Contrôle chapitre 3)", keyboardOptions = capsKb)
        NpTextField(description, { description = it }, if (kind == 0) "Travail à faire" else "Description / à réviser", singleLine = false, minLines = 3, keyboardOptions = capsKb)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DateField("Donné le", given, Modifier.weight(1f)) { given = it }
            DateField(if (kind == 0) "Pour le" else "Date", due, Modifier.weight(1f)) { due = it }
        }
        SelectField("Difficulté", DIFFICULTY.mapIndexed { i, l -> i to l }, difficulty, { difficulty = it }, leading = { DifficultyDots(it.coerceAtLeast(0)) })
        if (kind == 0) {
            NpTextField(duration, { duration = it.filter(Char::isDigit).take(3) }, "Durée estimée", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), suffix = "min")
            SwitchRow("Devoir fait", done) { done = it }
        }
        fr.notepro.app.ui.screens.AttachmentEditor(atts)
    }
}

// ---------------------------------------------------------------- Note

@Composable
fun GradeFormScreen(id: Long) {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val grades by vm.grades.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val existing = grades.firstOrNull { it.id == id }
    val k = existing?.id
    var subjectId by remember(k) { mutableLongStateOf(existing?.subjectId ?: subjects.firstOrNull()?.id ?: 0L) }
    LaunchedEffect(subjects) { if (subjectId == 0L && subjects.isNotEmpty()) subjectId = subjects.first().id }
    var title by remember(k) { mutableStateOf(existing?.title ?: "") }
    var date by remember(k) { mutableLongStateOf(existing?.date ?: LocalDate.now().toEpochDay()) }
    var period by remember(k) { mutableIntStateOf(existing?.period ?: profile.currentPeriod) }
    var special by remember(k) { mutableIntStateOf(existing?.special ?: 0) }
    var value by remember(k) { mutableStateOf(existing?.let { num(it.value) } ?: "") }
    var scale by remember(k) { mutableStateOf(existing?.let { num(it.scale) } ?: "20") }
    var coef by remember(k) { mutableStateOf(existing?.let { num(it.coefficient) } ?: "1") }
    var classAvg by remember(k) { mutableStateOf(existing?.classAverage?.let { num(it) } ?: "") }
    var comment by remember(k) { mutableStateOf(existing?.comment ?: "") }
    var cMin by remember(k) { mutableStateOf(existing?.classMin?.let { num(it) } ?: "") }
    var cMax by remember(k) { mutableStateOf(existing?.classMax?.let { num(it) } ?: "") }
    val v = parseNum(value); val s = parseNum(scale); val c = parseNum(coef); val ca = parseNum(classAvg)
    val mn = parseNum(cMin); val mx = parseNum(cMax)
    val error = when {
        subjectId == 0L -> "Choisissez une matière."
        s == null || s <= 0 -> "Le barème doit être un nombre positif."
        special == 0 && (v == null || v < 0) -> "Saisissez une note valide."
        special == 0 && v != null && v > s -> "La note ne peut pas dépasser le barème."
        c == null || c < 0 -> "Coefficient invalide."
        classAvg.isNotBlank() && (ca == null || ca < 0 || ca > s) -> "Moyenne de classe invalide."
        cMin.isNotBlank() && (mn == null || mn < 0 || mn > s) -> "Note la plus basse invalide."
        cMax.isNotBlank() && (mx == null || mx < 0 || mx > s) -> "Note la plus haute invalide."
        mn != null && mx != null && mn > mx -> "La note la plus basse dépasse la plus haute."
        else -> null
    }
    FormScreen(
        title = if (existing == null) "Nouvelle note" else "Modifier la note",
        canSave = error == null, error = error,
        onDelete = existing?.let { { vm.deleteGrade(it); nav.back() } },
        onSave = {
            vm.saveGrade(Grade(existing?.id ?: 0, subjectId, title.trim(), date, if (special == 0) v ?: 0.0 else 0.0, s ?: 20.0, c ?: 1.0,
                if (classAvg.isBlank()) null else ca, comment.trim(), period, special,
                if (cMin.isBlank()) null else mn, if (cMax.isBlank()) null else mx))
            nav.back()
        },
    ) {
        SubjectSelect(subjects, subjectId) { subjectId = it }
        NpTextField(title, { title = it }, "Intitulé du devoir (ex. : Contrôle n°2)", keyboardOptions = capsKb)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DateField("Date", date, Modifier.weight(1f)) { date = it }
            SelectField("Période", (1..profile.periodCount).map { it to profile.periodName(it) }, period, { period = it }, Modifier.weight(1f))
        }
        SelectField("Type de note", GradeSpecial.labels.mapIndexed { i, l -> i to l }, special, { special = it })
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (special == 0) NpTextField(value, { value = it }, "Note", Modifier.weight(1f), keyboardOptions = numberKb, isError = special == 0 && v == null && value.isNotEmpty())
            NpTextField(scale, { scale = it }, "Barème (sur)", Modifier.weight(1f), keyboardOptions = numberKb)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NpTextField(coef, { coef = it }, "Coefficient", Modifier.weight(1f), keyboardOptions = numberKb)
            NpTextField(classAvg, { classAvg = it }, "Moy. de classe", Modifier.weight(1f), keyboardOptions = numberKb)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NpTextField(cMin, { cMin = it }, "Note la + basse", Modifier.weight(1f), keyboardOptions = numberKb)
            NpTextField(cMax, { cMax = it }, "Note la + haute", Modifier.weight(1f), keyboardOptions = numberKb)
        }
        if (special == 0 && v != null && s != null && s > 0 && s != 20.0) Text("Soit ${num(v / s * 20)} / 20", fontSize = 12.sp, color = TextSoft)
        NpTextField(comment, { comment = it }, "Commentaire / appréciation", singleLine = false, minLines = 2, keyboardOptions = capsKb)
    }
}

// ---------------------------------------------------------------- Contenu de cours

@Composable
fun LessonFormScreen(id: Long) {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val lessons by vm.lessons.collectAsStateWithLifecycle()
    val existing = lessons.firstOrNull { it.id == id }
    val k = existing?.id
    var subjectId by remember(k) { mutableLongStateOf(existing?.subjectId ?: subjects.firstOrNull()?.id ?: 0L) }
    LaunchedEffect(subjects) { if (subjectId == 0L && subjects.isNotEmpty()) subjectId = subjects.first().id }
    var date by remember(k) { mutableLongStateOf(existing?.date ?: LocalDate.now().toEpochDay()) }
    var title by remember(k) { mutableStateOf(existing?.title ?: "") }
    var content by remember(k) { mutableStateOf(existing?.content ?: "") }
    val allAtts by vm.attachments.collectAsStateWithLifecycle()
    val atts = remember(k) { mutableStateListOf(*allAtts.filter { k != null && it.ownerType == Attachment.LESSON && it.ownerId == k }.toTypedArray()) }
    val error = if (subjectId == 0L) "Choisissez une matière." else if (title.isBlank()) "Ajoutez un titre." else null
    FormScreen(
        title = if (existing == null) "Nouveau contenu" else "Modifier le contenu",
        canSave = error == null, error = error,
        onDelete = existing?.let { { vm.deleteLesson(it); nav.back() } },
        onSave = { vm.saveLesson(Lesson(existing?.id ?: 0, subjectId, date, title.trim(), content.trim()), atts.toList()); nav.back() },
    ) {
        SubjectSelect(subjects, subjectId) { subjectId = it }
        DateField("Date de la séance", date) { date = it }
        NpTextField(title, { title = it }, "Titre", keyboardOptions = capsKb)
        NpTextField(content, { content = it }, "Contenu de la séance", singleLine = false, minLines = 4, keyboardOptions = capsKb)
        fr.notepro.app.ui.screens.AttachmentEditor(atts)
    }
}

// ---------------------------------------------------------------- Vie scolaire

@Composable
fun EventFormScreen(id: Long, defaultType: Int) {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val events by vm.events.collectAsStateWithLifecycle()
    val existing = events.firstOrNull { it.id == id }
    val k = existing?.id
    var type by remember(k) { mutableIntStateOf(existing?.type ?: defaultType.coerceIn(0, 5)) }
    var date by remember(k) { mutableLongStateOf(existing?.date ?: LocalDate.now().toEpochDay()) }
    var start by remember(k) { mutableIntStateOf(existing?.startMin ?: (8 * 60)) }
    var end by remember(k) { mutableIntStateOf(existing?.endMin ?: (9 * 60)) }
    var duration by remember(k) { mutableStateOf(existing?.durationMin?.toString() ?: "5") }
    var reason by remember(k) { mutableStateOf(existing?.reason ?: "") }
    var justified by remember(k) { mutableStateOf(existing?.justified ?: false) }
    var author by remember(k) { mutableStateOf(existing?.author ?: "") }
    var comment by remember(k) { mutableStateOf(existing?.comment ?: "") }
    var endDate by remember(k) { mutableLongStateOf(existing?.endDate?.takeIf { it > 0 } ?: date) }
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val error = when {
        type == EventType.ABSENCE && end <= start -> "L'heure de fin doit être après l'heure de début."
        type == EventType.DISPENSE && endDate < date -> "La fin de la dispense doit être après le début."
        type == EventType.DISPENSE && reason.isBlank() -> "Indiquez la matière concernée."
        else -> null
    }
    FormScreen(
        title = if (existing == null) "Nouvel événement" else "Modifier l'événement",
        canSave = error == null, error = error,
        onDelete = existing?.let { { vm.deleteEvent(it); nav.back() } },
        onSave = {
            vm.saveEvent(SchoolEvent(existing?.id ?: 0, type, date, start, end, duration.toIntOrNull() ?: 0, reason.trim(), justified, author.trim(), comment.trim(),
                if (type == EventType.DISPENSE) endDate else 0))
            nav.back()
        },
    ) {
        SelectField("Type", EventType.labels.mapIndexed { i, l -> i to l }, type, { type = it })
        if (type == EventType.DISPENSE) Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DateField("Du", date, Modifier.weight(1f)) { date = it; if (endDate < it) endDate = it }
            DateField("Au", endDate, Modifier.weight(1f)) { endDate = it }
        } else DateField("Date", date) { date = it }
        when (type) {
            EventType.ABSENCE -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TimeField("De", start, Modifier.weight(1f)) { start = it; if (end <= it) end = it + 60 }
                TimeField("À", end, Modifier.weight(1f)) { end = it }
            }
            EventType.LATE -> Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                TimeField("Heure", start, Modifier.weight(1f)) { start = it }
                NpTextField(duration, { duration = it.filter(Char::isDigit).take(3) }, "Retard", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), suffix = "min")
            }
            EventType.DISPENSE -> NpTextField(author, { author = it }, "Certificat de (médecin, infirmerie…)", keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
            else -> NpTextField(author, { author = it }, "Donné par (professeur, CPE…)", keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
        }
        NpTextField(reason, { reason = it }, if (type == EventType.DISPENSE) "Matière (ex. : EPS)" else "Motif", keyboardOptions = capsKb)
        if (type == EventType.DISPENSE) {
            @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (listOf("EPS", "Natation") + subjects.map { it.name }).distinct().take(10).forEach { r ->
                    FilterChip(selected = reason == r, onClick = { reason = r }, label = { Text(r, fontSize = 12.sp) })
                }
            }
        }
        if (type == EventType.ABSENCE || type == EventType.LATE) {
            @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
            androidx.compose.foundation.layout.FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("Maladie", "Rendez-vous médical", "Raison familiale", "Transport", "Panne de réveil", "Convocation", "Non communiqué").forEach { r ->
                    FilterChip(selected = reason == r, onClick = { reason = r }, label = { Text(r, fontSize = 12.sp) })
                }
            }
        }
        if (type == EventType.ABSENCE || type == EventType.LATE) SwitchRow("Justifié", justified) { justified = it }
        NpTextField(comment, { comment = it }, "Commentaire", singleLine = false, minLines = 2, keyboardOptions = capsKb)
    }
}

// ---------------------------------------------------------------- Information

@Composable
fun InfoFormScreen(id: Long) {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val infos by vm.infos.collectAsStateWithLifecycle()
    val existing = infos.firstOrNull { it.id == id }
    val k = existing?.id
    var title by remember(k) { mutableStateOf(existing?.title ?: "") }
    var author by remember(k) { mutableStateOf(existing?.author ?: "Direction") }
    var date by remember(k) { mutableLongStateOf(existing?.date ?: LocalDate.now().toEpochDay()) }
    var content by remember(k) { mutableStateOf(existing?.content ?: "") }
    var important by remember(k) { mutableStateOf(existing?.important ?: false) }
    var read by remember(k) { mutableStateOf(existing?.read ?: false) }
    FormScreen(
        title = if (existing == null) "Nouvelle information" else "Modifier l'information",
        canSave = title.isNotBlank(), error = if (title.isBlank()) "Ajoutez un titre." else null,
        onDelete = existing?.let { { vm.deleteInfo(it); nav.back() } },
        onSave = { vm.saveInfo(Info(existing?.id ?: 0, title.trim(), author.trim(), date, content.trim(), important, read)); nav.back() },
    ) {
        NpTextField(title, { title = it }, "Titre", keyboardOptions = capsKb)
        NpTextField(author, { author = it }, "Auteur", keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
        DateField("Date", date) { date = it }
        NpTextField(content, { content = it }, "Message", singleLine = false, minLines = 5, keyboardOptions = capsKb)
        SwitchRow("Information importante", important, "Mise en avant en rouge") { important = it }
        SwitchRow("Déjà lue", read) { read = it }
    }
}

// ---------------------------------------------------------------- Profil

@Composable
fun AdminProfileScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val profile by vm.profile.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    var name by remember(profile) { mutableStateOf(profile.studentName) }
    var cls by remember(profile) { mutableStateOf(profile.className) }
    var school by remember(profile) { mutableStateOf(profile.schoolName) }
    var year by remember(profile) { mutableStateOf(profile.schoolYear) }
    var label by remember(profile) { mutableStateOf(profile.periodLabel) }
    var count by remember(profile) { mutableIntStateOf(profile.periodCount) }
    var current by remember(profile) { mutableIntStateOf(profile.currentPeriod) }
    var ab by remember(profile) { mutableStateOf(profile.abEnabled) }
    var thisWeekA by remember(profile) { mutableStateOf(profile.isWeekA(today)) }
    FormScreen(
        title = "Profil de l'élève",
        canSave = name.isNotBlank(),
        onSave = {
            val monday = mondayOf(today)
            vm.saveProfile(profile.copy(
                studentName = name.trim(), className = cls.trim(), schoolName = school.trim(), schoolYear = year.trim(),
                periodLabel = label, periodCount = count, currentPeriod = current.coerceIn(1, count), abEnabled = ab,
                weekARef = (if (thisWeekA) monday else monday.minusWeeks(1)).toEpochDay(),
            ))
            vm.toast("Profil enregistré")
            nav.back()
        },
    ) {
        val picker = androidx.activity.compose.rememberLauncherForActivityResult(
            androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia()
        ) { uri -> if (uri != null) vm.setPhoto(uri) }
        FieldLabel("Photo")
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(72.dp)
            Spacer(Modifier.width(14.dp))
            Column {
                Button(onClick = {
                    picker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly))
                }, colors = ButtonDefaults.buttonColors(containerColor = Green)) { Text("Choisir une photo") }
                if (profile.photoVersion != 0L) TextButton(onClick = { vm.setPhoto(null) }) { Text("Retirer la photo", color = Danger) }
            }
        }
        FieldLabel("Élève")
        NpTextField(name, { name = it }, "Nom et prénom", keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
        NpTextField(cls, { cls = it }, "Classe (ex. : 3ème B)")
        NpTextField(school, { school = it }, "Établissement (fictif)", keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
        NpTextField(year, { year = it }, "Année scolaire (ex. : 2026-2027)")
        FieldLabel("Périodes de notation")
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SelectField("Découpage", listOf("Trimestre" to "Trimestres", "Semestre" to "Semestres"), label, {
                label = it; count = if (it == "Semestre") 2 else 3; current = current.coerceIn(1, count)
            }, Modifier.weight(1f))
            SelectField("Période en cours", (1..count).map { it to "$label $it" }, current, { current = it }, Modifier.weight(1f))
        }
        FieldLabel("Semaines ${profile.weekShort(true)} / ${profile.weekShort(false)}")
        SwitchRow("Utiliser les semaines ${profile.weekShort(true)} et ${profile.weekShort(false)}", ab, "Permet des cours une semaine sur deux") { ab = it }
        if (ab) ChipsRow(listOf(true to "Cette semaine = ${profile.weekShort(true)}", false to "Cette semaine = ${profile.weekShort(false)}"), thisWeekA, { thisWeekA = it })
    }
}
