package fr.notepro.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.DirectionsRun
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FRL = Locale.FRENCH

/** Bouton rond « + » façon Pronote. */
@Composable
fun RoundFab(desc: String = "Ajouter", onClick: () -> Unit) {
    Box(
        Modifier.navigationBarsPadding().size(62.dp).shadow(6.dp, CircleShape).clip(CircleShape).background(Green).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(Icons.Default.Add, desc, tint = Color(0xFF1B1B1B), modifier = Modifier.size(36.dp)) }
}

/** Bornes (epochDay) d'une période de l'année scolaire ; 0 = année entière. */
fun periodRange(profile: Profile, p: Int): LongRange {
    val now = LocalDate.now()
    val y = if (now.monthValue >= 8) now.year else now.year - 1
    val start = LocalDate.of(y, 8, 15)
    val end = LocalDate.of(y + 1, 8, 14)
    if (p <= 0) return start.toEpochDay()..end.toEpochDay()
    val n = profile.periodCount.coerceAtLeast(1)
    val bounds = when (n) {
        2 -> listOf(start, LocalDate.of(y + 1, 2, 1), end.plusDays(1))
        3 -> listOf(start, LocalDate.of(y, 12, 1), LocalDate.of(y + 1, 3, 1), end.plusDays(1))
        else -> (0..n).map { start.plusDays((end.toEpochDay() - start.toEpochDay() + 1) * it / n) }
    }
    val i = p.coerceIn(1, n)
    return bounds[i - 1].toEpochDay() until bounds[i].toEpochDay()
}

private fun hhmm(min: Int) = "${min / 60}h%02d".format(min % 60)

// ================================================================ Carnet

private data class CarnetLine(val type: Int, val icon: ImageVector, val title: String, val sub: String, val count: Int)

@Composable
fun CarnetScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val events by vm.events.collectAsStateWithLifecycle()
    val profile by vm.profile.collectAsStateWithLifecycle()
    var period by rememberSaveable { mutableIntStateOf(profile.currentPeriod) }
    val range = periodRange(profile, period)
    val ev = events.filter { it.date in range }
    fun of(t: Int) = ev.filter { it.type == t }
    val abs = of(EventType.ABSENCE)
    val absMin = abs.sumOf { (it.endMin - it.startMin).coerceAtLeast(0) }
    val absNj = abs.filter { !it.justified }
    val today = LocalDate.now().toEpochDay()
    val lines = listOf(
        CarnetLine(EventType.OBSERVATION, Icons.Default.RateReview, "Observations",
            of(EventType.OBSERVATION).count { it.date >= today - 14 }.let { if (it > 0) "nouveau : $it" else "" }, of(EventType.OBSERVATION).size),
        CarnetLine(EventType.ABSENCE, Icons.Default.EventSeat, "Absences aux cours",
            "Non justifiée(s) : ${absNj.size}, ${hhmm(absMin)} de cours manquées", abs.size),
        CarnetLine(EventType.LATE, Icons.AutoMirrored.Filled.DirectionsRun, "Retards",
            "Non justifié(s) : ${of(EventType.LATE).count { !it.justified }}", of(EventType.LATE).size),
        CarnetLine(EventType.PUNISHMENT, Icons.Default.Gavel, "Punitions", "", of(EventType.PUNISHMENT).size),
        CarnetLine(EventType.ENCOURAGEMENT, Icons.Default.ThumbUp, "Encouragements", "", of(EventType.ENCOURAGEMENT).size),
        CarnetLine(EventType.DISPENSE, Icons.Default.MedicalServices, "Dispenses", "", of(EventType.DISPENSE).size),
    ).filter { it.count > 0 }
    ScreenScaffold(title = "Carnet", fab = { RoundFab { nav.push("admin/event/0?type=3") } }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).background(Gap).verticalScroll(rememberScrollState())) {
            Column(Modifier.fillMaxWidth().background(Background).padding(bottom = 10.dp)) {
                NavBox(profile.periodName(period),
                    onPrev = { period = if (period <= 0) profile.periodCount else period - 1 },
                    onNext = { period = if (period >= profile.periodCount) 0 else period + 1 })
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.End) {
                    RoundAction(Icons.Default.Search, "Rechercher") { nav.push("carnet/-1") }
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF005A4E))
                        .padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(34.dp).clip(CircleShape).background(Color(0xFF2A2A2A)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Schedule, null, tint = Color(0xFFE53935), modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(18.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Total des heures manquées", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.5.sp)
                        Text("(Absences + exclusions)", color = Color.White.copy(alpha = .9f), fontSize = 15.sp)
                    }
                    Text(hhmm(absMin), color = Color(0xFFF0A39A), fontWeight = FontWeight.Bold, fontSize = 18.sp)
                }
            }
            if (lines.isEmpty()) EmptyIllustration("Aucun événement sur la période")
            else Column(Modifier.fillMaxWidth().padding(horizontal = 4.dp).background(Background)) {
                lines.forEachIndexed { i, l ->
                    if (i > 0) HorizontalDivider(Modifier.padding(horizontal = 8.dp), color = TextMain.copy(alpha = .25f))
                    Row(
                        Modifier.fillMaxWidth().clickable { nav.push("carnet/${l.type}") }.padding(start = 18.dp, end = 26.dp, top = 18.dp, bottom = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(l.icon, null, tint = TextMain, modifier = Modifier.size(28.dp).align(Alignment.Top))
                        Spacer(Modifier.width(18.dp))
                        Column(Modifier.weight(1f)) {
                            Text(l.title, fontWeight = FontWeight.SemiBold, fontSize = 16.5.sp)
                            if (l.sub.isNotBlank()) Text(l.sub, fontSize = 15.5.sp, color = TextMain.copy(alpha = .9f))
                        }
                        Text("${l.count}", color = GreenDark, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    }
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(90.dp))
        }
    }
}

@Composable
fun CarnetDetailScreen(type: Int) {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val events by vm.events.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val list = events.filter { type < 0 || it.type == type }
        .filter { q -> query.isBlank() || listOf(EventType.labels[q.type], q.reason, q.author, q.comment).any { it.contains(query.trim(), true) } }
        .sortedByDescending { it.date }
    val title = if (type < 0) "Carnet" else when (type) {
        EventType.ABSENCE -> "Absences aux cours"; EventType.LATE -> "Retards"; else -> EventType.labels[type] + "s"
    }
    ScreenScaffold(title = title, top = false, fab = { RoundFab { nav.push("admin/event/0?type=${if (type < 0) 3 else type}") } }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).background(Gap), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (type < 0) item {
                OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), placeholder = { Text("Rechercher (motif, professeur…)") },
                    leadingIcon = { Icon(Icons.Default.Search, null) }, singleLine = true)
            }
            if (list.isEmpty()) item { EmptyIllustration("Aucun événement") }
            items(list, key = { it.id }) { e ->
                NpCard {
                    EventRow(e) { nav.push("admin/event/${e.id}") }
                    if (e.type == EventType.ABSENCE || e.type == EventType.LATE)
                        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, bottom = 4.dp), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { vm.saveEvent(e.copy(justified = !e.justified)) }) {
                                Text(if (e.justified) "Marquer non justifié" else "Justifier", color = if (e.justified) Danger else GreenDark, fontSize = 13.sp)
                            }
                        }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding().height(80.dp)) }
        }
    }
}

// ================================================================ Agenda

private fun cap(s: String) = s.replaceFirstChar { it.uppercase() }
private fun dm(d: LocalDate) = "${d.dayOfMonth} ${cap(d.format(DateTimeFormatter.ofPattern("MMMM", FRL)))}"

@Composable
fun AgendaScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val agenda by vm.agenda.collectAsStateWithLifecycle()
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf<String?>(null) }
    var menu by remember { mutableStateOf(false) }
    val today = LocalDate.now().toEpochDay()
    val list = agenda.filter {
        when (filter) { 1 -> it.endDate >= today; 2 -> it.endDate < today; 3 -> it.noClass; 4 -> !it.noClass; else -> true }
    }.filter { q -> query.isNullOrBlank() || q.title.contains(query!!.trim(), true) || q.description.contains(query!!.trim(), true) }
        .sortedBy { it.startDate }
    val filters = listOf("Tous les événements", "À venir", "Passés", "Vacances ou jours fériés", "Autres événements")
    ScreenScaffold(title = "Agenda", fab = { RoundFab { nav.push("admin/agenda/0") } }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).background(Gap)) {
            ToolArea {
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (filter != 0) Text(filters[filter], color = TextSoft, fontSize = 14.sp, modifier = Modifier.padding(start = 6.dp))
                    Spacer(Modifier.weight(1f))
                    Box {
                        RoundAction(Icons.Default.FilterAlt, "Filtrer") { menu = true }
                        DropdownMenu(menu, { menu = false }) {
                            filters.forEachIndexed { i, l ->
                                DropdownMenuItem(text = { Text(l, fontWeight = if (i == filter) FontWeight.Bold else FontWeight.Normal) }, onClick = { filter = i; menu = false })
                            }
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    RoundAction(Icons.Default.Search, "Rechercher") { query = if (query == null) "" else null }
                    Spacer(Modifier.width(6.dp))
                }
                if (query != null) OutlinedTextField(query!!, { query = it }, Modifier.fillMaxWidth(), placeholder = { Text("Rechercher un événement") }, singleLine = true)
            }
            if (list.isEmpty()) { EmptyIllustration("Aucun événement"); return@Column }
            LazyColumn(Modifier.fillMaxSize()) {
                items(list, key = { it.id }) { a ->
                    val s = a.startDate.day(); val e = a.endDate.day()
                    Row(
                        Modifier.fillMaxWidth().clickable { nav.push("admin/agenda/${a.id}") }.padding(start = 14.dp, end = 16.dp, top = 22.dp, bottom = 22.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(Modifier.padding(top = 2.dp).width(4.dp).height(32.dp).clip(RoundedCornerShape(2.dp)).background(if (a.noClass) Pink else Green))
                        Spacer(Modifier.width(8.dp))
                        Column(
                            Modifier.width(36.dp).border(1.dp, TextSoft, RoundedCornerShape(4.dp)).padding(vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("${s.dayOfMonth}", fontSize = 12.sp, lineHeight = 13.sp, color = TextMain)
                            Text(s.format(DateTimeFormatter.ofPattern("MMM", FRL)), fontSize = 11.sp, lineHeight = 12.sp, color = TextMain, maxLines = 1)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text(a.title, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                            Text(if (s == e) "Le ${dm(s)}" else "Du ${dm(s)} Au ${dm(e)}", fontSize = 15.5.sp, color = TextMain.copy(alpha = .85f))
                            Text(if (a.noClass) "Vacances ou jours fériés" else a.description.ifBlank { "Événement" },
                                fontSize = 15.5.sp, color = TextMain.copy(alpha = .85f), maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 8.dp), color = Color.Black.copy(alpha = if (IsDark) .8f else .15f))
                }
                item { Spacer(Modifier.navigationBarsPadding().height(90.dp)) }
            }
        }
    }
}

// ================================================================ Discussions

@Composable
fun MessagesScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val conversations by vm.conversations.collectAsStateWithLifecycle()
    val messages by vm.chat.collectAsStateWithLifecycle()
    var folder by rememberSaveable { mutableIntStateOf(0) }
    var unreadOnly by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf<String?>(null) }
    val last = remember(messages) { messages.groupBy { it.conversationId }.mapValues { (_, l) -> l.maxBy { it.sentAt } } }
    val folders = listOf("Toutes", "Reçues", "Envoyées")
    val sorted = conversations
        .filter { c -> when (folder) { 1 -> last[c.id]?.fromMe != true; 2 -> last[c.id]?.fromMe == true; else -> true } }
        .filter { !unreadOnly || !it.read }
        .filter { c -> query.isNullOrBlank() || c.subject.contains(query!!.trim(), true) || c.participant.contains(query!!.trim(), true) }
        .sortedByDescending { last[it.id]?.sentAt ?: 0L }
    ScreenScaffold(title = "Discussions", fab = { RoundFab("Nouvelle discussion") { nav.push("messages/new") } }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).background(Gap)) {
            ToolArea {
                DropBox(folders[folder], folders.mapIndexed { i, l -> i to l }, { folder = it }, trailing = Icons.Default.Inbox, trailingTint = Green)
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.End) {
                    NpCheck(unreadOnly, "Non lues") { unreadOnly = it }
                    Spacer(Modifier.width(18.dp))
                    RoundAction(Icons.Default.Search, "Rechercher", active = query != null) { query = if (query == null) "" else null }
                    Spacer(Modifier.width(6.dp))
                }
                if (query != null) OutlinedTextField(query!!, { query = it }, Modifier.fillMaxWidth(), placeholder = { Text("Objet ou destinataire") }, singleLine = true)
            }
            if (sorted.isEmpty()) { EmptyIllustration("Aucun message"); return@Column }
            LazyColumn(Modifier.fillMaxSize()) {
                items(sorted, key = { it.id }) { c ->
                    val m = last[c.id]
                    Row(
                        Modifier.fillMaxWidth().clickable { nav.push("conversation/${c.id}") }.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!c.read) { Box(Modifier.size(10.dp).clip(CircleShape).background(Green)); Spacer(Modifier.width(10.dp)) }
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(c.participant, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (m != null) Text(messageTime(m.sentAt), fontSize = 13.sp, color = if (!c.read) GreenDark else TextSoft)
                            }
                            Text(c.subject, fontSize = 15.sp, fontWeight = if (!c.read) FontWeight.Bold else FontWeight.Normal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (m != null) Text((if (m.fromMe) "Moi : " else "") + m.text, fontSize = 14.sp, color = TextSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    HorizontalDivider(Modifier.padding(horizontal = 8.dp), color = TextMain.copy(alpha = .2f))
                }
                item { Spacer(Modifier.navigationBarsPadding().height(90.dp)) }
            }
        }
    }
}

private fun messageTime(millis: Long): String {
    val t = java.time.Instant.ofEpochMilli(millis).atZone(java.time.ZoneId.systemDefault())
    return if (t.toLocalDate() == LocalDate.now()) t.format(DateTimeFormatter.ofPattern("HH'h'mm"))
    else t.format(DateTimeFormatter.ofPattern("d MMM", FRL))
}

@Composable
private fun FormLabel(text: String) = Text(text, fontSize = 15.sp, color = TextMain, modifier = Modifier.padding(top = 14.dp, bottom = 8.dp))

@Composable
private fun PField(value: String, onChange: (String) -> Unit, placeholder: String, minLines: Int = 1) {
    OutlinedTextField(
        value, onChange, Modifier.fillMaxWidth(), minLines = minLines, singleLine = minLines == 1,
        placeholder = { Text(placeholder, fontStyle = FontStyle.Italic, fontSize = 16.sp) },
        shape = RoundedCornerShape(4.dp),
        colors = OutlinedTextFieldDefaults.colors(unfocusedBorderColor = Green, focusedBorderColor = GreenDark, unfocusedContainerColor = Background, focusedContainerColor = Background),
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Sentences),
    )
}

@Composable
fun NewConversationScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val teachers by vm.teachers.collectAsStateWithLifecycle()
    var to by rememberSaveable { mutableStateOf(listOf<String>()) }
    var subject by rememberSaveable { mutableStateOf("") }
    var text by rememberSaveable { mutableStateOf("") }
    var picker by remember { mutableStateOf(false) }
    ScreenScaffold(title = "Discussions") { padding ->
        Column(Modifier.fillMaxSize().padding(padding).background(Gap).verticalScroll(rememberScrollState())) {
            Box(Modifier.fillMaxWidth().shadow(6.dp).background(Background).height(64.dp)) {
                IconButton(onClick = { nav.back() }, modifier = Modifier.align(Alignment.CenterStart).padding(start = 8.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour", tint = GreenDark, modifier = Modifier.size(30.dp))
                }
                Text("Nouvelle discussion", fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.align(Alignment.Center))
            }
            Column(Modifier.fillMaxWidth().background(Background).padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp)) {
                FormLabel("Destinataires")
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 52.dp).clip(RoundedCornerShape(4.dp)).border(1.dp, Green, RoundedCornerShape(4.dp))
                        .clickable { picker = true }.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (to.isEmpty()) Text("Choisir le(s) destinataire(s)", fontStyle = FontStyle.Italic, fontSize = 16.sp, color = TextSoft, modifier = Modifier.weight(1f))
                    else Text(to.joinToString(", "), fontSize = 16.sp, modifier = Modifier.weight(1f).padding(vertical = 8.dp))
                    Icon(Icons.Default.Add, "Ajouter un destinataire", tint = Green, modifier = Modifier.size(30.dp))
                }
                FormLabel("Objet")
                PField(subject, { subject = it }, "")
                FormLabel("Contenu")
                PField(text, { text = it }, "Rédiger votre message", minLines = 3)
                Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.End) {
                    Box(
                        Modifier.size(48.dp).clip(CircleShape).background(Green).clickable {
                            when {
                                to.isEmpty() -> vm.toast("Choisis au moins un destinataire.")
                                subject.isBlank() -> vm.toast("Ajoute un objet.")
                                else -> {
                                    vm.saveConversation(Conversation(subject = subject.trim(), participant = to.joinToString(", ")), text.trim())
                                    nav.back()
                                }
                            }
                        },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.AutoMirrored.Filled.Send, "Envoyer", tint = Color(0xFF1B1B1B), modifier = Modifier.size(24.dp)) }
                }
            }
        }
    }
    if (picker) {
        val options = listOf("Vie scolaire", "CPE", "Professeur principal") + teachers.map { it.name }
        var sel by remember { mutableStateOf(to.toSet()) }
        var other by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { picker = false },
            title = { Text("Destinataires") },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState())) {
                    options.forEach { o ->
                        Row(Modifier.fillMaxWidth().clickable { sel = if (o in sel) sel - o else sel + o }.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(o in sel, { sel = if (it) sel + o else sel - o })
                            Text(o)
                        }
                    }
                    OutlinedTextField(other, { other = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Autre destinataire") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    to = (options.filter { it in sel } + sel.filter { it !in options } + listOfNotNull(other.trim().ifBlank { null })).distinct()
                    picker = false
                }) { Text("Valider") }
            },
            dismissButton = { TextButton(onClick = { picker = false }) { Text("Annuler") } },
        )
    }
}

// ================================================================ Pied de page

@Composable
fun NoteproFooter() {
    var dialog by remember { mutableStateOf<String?>(null) }
    val bg = if (IsDark) Color(0xFF4B4B4B) else Color(0xFFE4E4E4)
    val fg = if (IsDark) Color(0xFFEFEFEF) else Color(0xFF333333)
    Column(Modifier.fillMaxWidth().background(bg).padding(vertical = 18.dp, horizontal = 12.dp).navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.size(width = 74.dp, height = 50.dp).clip(RoundedCornerShape(50)).border(1.5.dp, fg.copy(alpha = .8f), RoundedCornerShape(50))
                .clickable { dialog = "Astuce : appuie longuement sur un élément ou passe par « Mes données » pour tout personnaliser." },
            contentAlignment = Alignment.Center,
        ) { Icon(Icons.Default.Lightbulb, "Astuce", tint = fg, modifier = Modifier.size(26.dp)) }
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            listOf(
                "Mentions légales" to "Notepro est une application personnelle, hors ligne, sans lien avec un établissement scolaire. Toutes les données sont fictives et saisies par l'utilisateur.",
                "Confidentialité" to "Aucune donnée ne quitte ton téléphone : pas de compte en ligne, pas de serveur, pas de statistiques.",
                "Plan du site" to "Ouvre le menu ☰ en haut à droite pour accéder à toutes les rubriques.",
            ).forEachIndexed { i, (l, t) ->
                if (i > 0) Box(Modifier.padding(horizontal = 8.dp).width(1.dp).height(26.dp).background(fg.copy(alpha = .5f)))
                Text(l, color = fg, fontSize = 12.5.sp, modifier = Modifier.clickable { dialog = t })
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Hors ligne", color = fg, fontSize = 12.sp, modifier = Modifier.border(1.dp, fg.copy(alpha = .7f), RoundedCornerShape(4.dp)).padding(horizontal = 8.dp, vertical = 3.dp))
            Spacer(Modifier.width(8.dp))
            Text("Toutes vos données sont stockées\nsur votre téléphone", color = fg, fontSize = 12.sp, lineHeight = 14.sp)
        }
        Spacer(Modifier.height(18.dp))
        Text("NOTEPRO", color = fg, fontWeight = FontWeight.Bold, fontSize = 30.sp, letterSpacing = 2.sp)
        Text("APPLICATION 100 % HORS LIGNE", color = fg, fontWeight = FontWeight.SemiBold, fontSize = 10.sp, letterSpacing = 1.sp)
    }
    dialog?.let { t ->
        AlertDialog(onDismissRequest = { dialog = null }, text = { Text(t) }, confirmButton = { TextButton(onClick = { dialog = null }) { Text("OK") } })
    }
}
