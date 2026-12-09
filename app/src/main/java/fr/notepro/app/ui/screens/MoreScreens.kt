package fr.notepro.app.ui.screens

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.notepro.app.data.*
import fr.notepro.app.ui.LocalAppNav
import fr.notepro.app.ui.LocalVm
import fr.notepro.app.ui.admin.FormScreen
import fr.notepro.app.ui.components.*
import fr.notepro.app.ui.theme.*
import fr.notepro.app.util.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FR = Locale.FRENCH
private val capsKb = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)

/** Boîte « < libellé > » commune (semaine, jour…). */
@Composable
fun NavBox(label: String, onPrev: () -> Unit, onNext: () -> Unit, onLabel: () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 10.dp).padding(top = 10.dp)
            .clip(RoundedCornerShape(4.dp)).background(CardSurface)
            .border(1.dp, CardBorder, RoundedCornerShape(4.dp)).height(46.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onPrev) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Précédent", tint = TextMain) }
        Text(label, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = TextMain, textAlign = TextAlign.Center,
            modifier = Modifier.weight(1f).clickable(onClick = onLabel))
        IconButton(onClick = onNext) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Suivant", tint = TextMain) }
    }
}

// ================================================================ Cantine

private val MENU_PARTS = listOf("Entrée", "Plat", "Accompagnement", "Produit laitier", "Dessert")
private fun CanteenMenu.parts() = listOf(starter, main, side, dairy, dessert)

@Composable
fun CanteenScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val menus by vm.canteen.collectAsStateWithLifecycle()
    val agenda by vm.agenda.collectAsStateWithLifecycle()
    val today = LocalDate.now()
    var monday by rememberSaveable { mutableLongStateOf(mondayOf(if (today.dayOfWeek.value >= 6) today.plusDays(2) else today).toEpochDay()) }
    val start = LocalDate.ofEpochDay(monday)
    val fmt = DateTimeFormatter.ofPattern("d MMM", FR)
    val dayFmt = DateTimeFormatter.ofPattern("EEEE d MMMM", FR)
    ScreenScaffold(title = "Menu de la cantine") { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).background(Gap), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                NavBox("Du ${start.format(fmt)} au ${start.plusDays(4).format(fmt)}",
                    onPrev = { monday = start.minusWeeks(1).toEpochDay() }, onNext = { monday = start.plusWeeks(1).toEpochDay() },
                    onLabel = { monday = mondayOf(today).toEpochDay() })
            }
            items((0..4).map { start.plusDays(it.toLong()) }, key = { it.toEpochDay() }) { d ->
                val menu = menus.firstOrNull { it.date == d.toEpochDay() }
                val holiday = agenda.noClassOn(d)
                Column(
                    Modifier.fillMaxWidth().background(Background).clickable { nav.push("admin/canteen/${d.toEpochDay()}") }
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(d.format(dayFmt).replaceFirstChar { it.uppercase() }, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                            color = if (d == today) GreenDark else TextMain, modifier = Modifier.weight(1f))
                        Icon(Icons.Default.Restaurant, null, tint = TextSoft, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                    when {
                        menu != null && menu.parts().any { it.isNotBlank() } -> menu.parts().forEachIndexed { i, part ->
                            if (part.isNotBlank()) {
                                Text(MENU_PARTS[i], fontSize = 12.sp, color = GreenDark, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 4.dp))
                                part.lines().filter { it.isNotBlank() }.forEach { Text("• ${it.trim()}", fontSize = 14.sp, color = TextMain) }
                            }
                        }
                        holiday != null -> Text(holiday.title, color = TextSoft, fontStyle = FontStyle.Italic, fontSize = 14.sp)
                        else -> Text("Menu non communiqué — touche pour l'ajouter", color = TextSoft, fontStyle = FontStyle.Italic, fontSize = 14.sp)
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding().height(16.dp)) }
        }
    }
}

@Composable
fun CanteenFormScreen(epochDay: Long) {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val menus by vm.canteen.collectAsStateWithLifecycle()
    val existing = menus.firstOrNull { it.date == epochDay }
    val k = existing?.id
    var date by remember(k) { mutableLongStateOf(epochDay) }
    val fields = remember(k) { mutableStateListOf(*(existing?.parts() ?: List(5) { "" }).toTypedArray()) }
    FormScreen(
        title = "Menu du ${dayMonth(date.day())}",
        canSave = fields.any { it.isNotBlank() }, error = if (fields.all { it.isBlank() }) "Remplis au moins un plat." else null,
        onDelete = existing?.let { { vm.deleteCanteen(it); nav.back() } },
        onSave = {
            val other = menus.firstOrNull { it.date == date && it.id != existing?.id }
            vm.saveCanteen(CanteenMenu(existing?.id ?: other?.id ?: 0, date, fields[0].trim(), fields[1].trim(), fields[2].trim(), fields[3].trim(), fields[4].trim()))
            nav.back()
        },
    ) {
        DateField("Jour", date) { date = it }
        Text("Un plat par ligne.", fontSize = 12.sp, color = TextSoft)
        MENU_PARTS.forEachIndexed { i, label ->
            NpTextField(fields[i], { fields[i] = it }, label, singleLine = false, minLines = 1, keyboardOptions = capsKb)
        }
    }
}

// ================================================================ Messagerie

private fun timeLabel(millis: Long): String {
    val dt = Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault())
    val d = dt.toLocalDate()
    val today = LocalDate.now()
    return when (d) {
        today -> dt.format(DateTimeFormatter.ofPattern("HH'h'mm", FR))
        today.minusDays(1) -> "Hier"
        else -> d.format(DateTimeFormatter.ofPattern("d MMM", FR))
    }
}

@Composable
fun MessagesScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val conversations by vm.conversations.collectAsStateWithLifecycle()
    val messages by vm.chat.collectAsStateWithLifecycle()
    val last = remember(messages) { messages.groupBy { it.conversationId }.mapValues { (_, l) -> l.maxBy { it.sentAt } } }
    val sorted = conversations.sortedByDescending { last[it.id]?.sentAt ?: 0L }
    ScreenScaffold(title = "Messagerie", fab = { AddFab("Nouvelle discussion") { nav.push("messages/new") } }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).background(Gap)) {
            if (sorted.isEmpty()) item { EmptyState("Aucune discussion.\nTouche « Nouvelle discussion » pour en créer une.", Icons.Default.Forum) }
            items(sorted, key = { it.id }) { c ->
                val m = last[c.id]
                Row(
                    Modifier.fillMaxWidth().background(Background).clickable { nav.push("conversation/${c.id}") }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(42.dp).clip(CircleShape).background(GreenLight), contentAlignment = Alignment.Center) {
                        Text(c.participant.split(" ", "(").filter { it.isNotBlank() }.take(2).joinToString("") { it.take(1).uppercase() },
                            color = GreenDark, fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(c.participant, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                            if (m != null) Text(timeLabel(m.sentAt), fontSize = 12.sp, color = if (!c.read) GreenDark else TextSoft)
                        }
                        Text(c.subject, fontSize = 13.5.sp, fontWeight = if (!c.read) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        if (m != null) Text((if (m.fromMe) "Moi : " else "") + m.text, fontSize = 13.sp, color = TextSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (!c.read) { Spacer(Modifier.width(8.dp)); Box(Modifier.size(10.dp).clip(CircleShape).background(Green)) }
                }
                HorizontalDivider(color = DividerColor)
            }
            item { Spacer(Modifier.navigationBarsPadding().height(80.dp)) }
        }
    }
}

@Composable
fun NewConversationScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val teachers by vm.teachers.collectAsStateWithLifecycle()
    var participant by remember { mutableStateOf("") }
    var subject by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    val error = when { participant.isBlank() -> "Choisis un destinataire."; subject.isBlank() -> "Ajoute un objet."; else -> null }
    FormScreen(title = "Nouvelle discussion", canSave = error == null, error = error, onSave = {
        vm.saveConversation(Conversation(subject = subject.trim(), participant = participant.trim()), text.trim())
        nav.back()
    }) {
        NpTextField(participant, { participant = it }, "Destinataire", keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
        val suggestions = listOf("Vie scolaire", "CPE", "Professeur principal") + teachers.map { it.name }
        @OptIn(ExperimentalLayoutApi::class)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            suggestions.forEach { s ->
                FilterChip(selected = participant == s, onClick = { participant = s }, label = { Text(s, fontSize = 12.sp) })
            }
        }
        NpTextField(subject, { subject = it }, "Objet", keyboardOptions = capsKb)
        NpTextField(text, { text = it }, "Message (facultatif)", singleLine = false, minLines = 3, keyboardOptions = capsKb)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConversationScreen(id: Long) {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val conversations by vm.conversations.collectAsStateWithLifecycle()
    val all by vm.chat.collectAsStateWithLifecycle()
    val conv = conversations.firstOrNull { it.id == id }
    val messages = all.filter { it.conversationId == id }
    var text by rememberSaveable { mutableStateOf("") }
    var asMe by rememberSaveable { mutableStateOf(true) }
    var confirmDelete by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<ChatMessage?>(null) }
    val listState = rememberLazyListState()
    LaunchedEffect(conv?.read) { if (conv != null && !conv.read) vm.markConversationRead(id) }
    LaunchedEffect(messages.size) { if (messages.isNotEmpty()) listState.animateScrollToItem(messages.size - 1) }
    if (conv == null) { ScreenScaffold(title = "Discussion", top = false) { p -> EmptyState("Discussion introuvable.", Icons.Default.Forum, Modifier.padding(p)) }; return }

    ScreenScaffold(title = conv.subject, top = false, actions = {
        IconButton(onClick = { confirmDelete = true }) { Icon(Icons.Default.Delete, "Supprimer la discussion", tint = Color.White) }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).background(Gap).imePadding()) {
            Text("Avec ${conv.participant}", fontSize = 13.sp, color = TextSoft, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            LazyColumn(Modifier.weight(1f).fillMaxWidth(), state = listState, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items(messages, key = { it.id }) { m ->
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = if (m.fromMe) Alignment.End else Alignment.Start) {
                        Box(
                            Modifier.widthIn(max = 290.dp)
                                .clip(RoundedCornerShape(topStart = 14.dp, topEnd = 14.dp, bottomStart = if (m.fromMe) 14.dp else 2.dp, bottomEnd = if (m.fromMe) 2.dp else 14.dp))
                                .background(if (m.fromMe) Green else CardSurface)
                                .combinedClickable(onClick = {}, onLongClick = { toDelete = m })
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) { Text(m.text, color = if (m.fromMe) Color.White else TextMain, fontSize = 14.5.sp) }
                        Text((if (m.fromMe) "Moi" else conv.participant) + " • " + timeLabel(m.sentAt), fontSize = 11.sp, color = TextSoft,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp))
                    }
                }
            }
            Column(Modifier.fillMaxWidth().background(Background).padding(8.dp).navigationBarsPadding()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("Écrire en tant que :", fontSize = 12.sp, color = TextSoft)
                    FilterChip(selected = asMe, onClick = { asMe = true }, label = { Text("Moi", fontSize = 12.sp) })
                    FilterChip(selected = !asMe, onClick = { asMe = false }, label = { Text(conv.participant, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(text, { text = it }, Modifier.weight(1f), placeholder = { Text("Écrire un message…") }, maxLines = 4,
                        keyboardOptions = capsKb,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Green, cursorColor = Green))
                    IconButton(onClick = { if (text.isNotBlank()) { vm.sendMessage(id, text.trim(), asMe); text = "" } }, enabled = text.isNotBlank()) {
                        Icon(Icons.AutoMirrored.Filled.Send, "Envoyer", tint = if (text.isNotBlank()) Green else TextSoft)
                    }
                }
            }
        }
    }
    if (confirmDelete) ConfirmDialog("Supprimer la discussion ?", "Tous les messages seront effacés.", onDismiss = { confirmDelete = false },
        onConfirm = { vm.deleteConversation(conv); nav.back() })
    toDelete?.let { m -> ConfirmDialog("Supprimer ce message ?", m.text.take(80), onDismiss = { toDelete = null }, onConfirm = { vm.deleteMessage(m) }) }
}

// ================================================================ Bulletins

@Composable
fun BulletinScreen() {
    val vm = LocalVm.current
    val refs = rememberRefs()
    val profile by vm.profile.collectAsStateWithLifecycle()
    val subjects by vm.subjects.collectAsStateWithLifecycle()
    val grades by vm.grades.collectAsStateWithLifecycle()
    val appraisals by vm.appraisals.collectAsStateWithLifecycle()
    var period by rememberSaveable { mutableIntStateOf(profile.currentPeriod) }
    var editing by remember { mutableStateOf<Pair<Long, String>?>(null) }
    val pGrades = grades.filter { it.period == period }
    fun appraisal(sid: Long) = appraisals.firstOrNull { it.period == period && it.subjectId == sid }?.text ?: ""
    val rows = subjects.map { s -> Triple(s, average(pGrades.filter { it.subjectId == s.id }), classAverage(pGrades.filter { it.subjectId == s.id })) }
    val general = rows.mapNotNull { it.second }.takeIf { it.isNotEmpty() }?.average()
    val generalClass = rows.mapNotNull { it.third }.takeIf { it.isNotEmpty() }?.average()

    ScreenScaffold(title = "Bulletins") { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).background(Gap), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                NavBox(profile.periodName(period),
                    onPrev = { period = if (period <= 1) profile.periodCount else period - 1 },
                    onNext = { period = if (period >= profile.periodCount) 1 else period + 1 })
            }
            item {
                Row(Modifier.fillMaxWidth().background(Green).padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Moyenne générale", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        generalClass?.let { Text("Classe : ${num(it)}", color = Color.White.copy(alpha = .85f), fontSize = 13.sp) }
                    }
                    Text(general?.let { num(it) } ?: "—", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 28.sp)
                }
            }
            item {
                Column(Modifier.fillMaxWidth().background(Background)) {
                    if (rows.isEmpty()) EmptyState("Aucune matière.", Icons.Default.Description)
                    rows.forEachIndexed { i, (s, avg, cls) ->
                        if (i > 0) HorizontalDivider(color = DividerColor)
                        val text = appraisal(s.id)
                        BarRow(Color(s.color), onClick = { editing = s.id to text }, trailing = {
                            Column(horizontalAlignment = Alignment.End) {
                                Box(Modifier.background(GradeBox).padding(horizontal = 10.dp, vertical = 4.dp)) {
                                    Text(avg?.let { num(it) } ?: "—", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                cls?.let { Text("Classe ${num(it)}", fontSize = 11.sp, color = TextSoft) }
                            }
                        }) {
                            Text(s.name.uppercase(), fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                            refs.teacherOfSubject(s.id).takeIf { it.isNotBlank() }?.let { Text(it, fontSize = 12.5.sp, color = TextSoft) }
                            Text(text.ifBlank { "Aucune appréciation — touche pour en écrire une" }, fontSize = 13.5.sp,
                                color = if (text.isBlank()) TextSoft else TextMain, fontStyle = if (text.isBlank()) FontStyle.Italic else FontStyle.Normal,
                                modifier = Modifier.padding(top = 2.dp))
                        }
                    }
                }
            }
            item {
                val g = appraisal(AppraisalKind.GENERAL)
                HomeSection("Appréciation générale") {
                    Text(g.ifBlank { "Touche pour écrire l'appréciation générale du professeur principal." },
                        color = if (g.isBlank()) TextSoft else TextMain, fontStyle = if (g.isBlank()) FontStyle.Italic else FontStyle.Normal,
                        modifier = Modifier.fillMaxWidth().clickable { editing = AppraisalKind.GENERAL to g }.padding(horizontal = 16.dp, vertical = 8.dp))
                }
            }
            item {
                val mention = appraisal(AppraisalKind.COUNCIL)
                HomeSection("Mention du conseil de classe") {
                    @OptIn(ExperimentalLayoutApi::class)
                    FlowRow(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AppraisalKind.mentions.forEach { m ->
                            FilterChip(selected = mention == m, onClick = { vm.saveAppraisal(period, AppraisalKind.COUNCIL, m) },
                                label = { Text(m.ifBlank { "Aucune" }, fontSize = 12.sp) })
                        }
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding().height(16.dp)) }
        }
    }

    editing?.let { (sid, initial) ->
        var value by remember(sid) { mutableStateOf(initial) }
        val title = when (sid) { AppraisalKind.GENERAL -> "Appréciation générale"; else -> refs.name(sid) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(title) },
            text = { NpTextField(value, { value = it }, "Appréciation", singleLine = false, minLines = 4, keyboardOptions = capsKb) },
            confirmButton = { TextButton(onClick = { vm.saveAppraisal(period, sid, value); editing = null }) { Text("Enregistrer", color = Green) } },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Annuler") } },
        )
    }
}
