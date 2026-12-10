package fr.notepro.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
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
import fr.notepro.app.ui.theme.*
import fr.notepro.app.util.*
import java.time.LocalDate

fun eventColor(type: Int) = when (type) {
    EventType.ABSENCE -> Danger
    EventType.LATE -> Orange
    EventType.PUNISHMENT -> Color(0xFF8E2424)
    EventType.OBSERVATION -> Color(0xFF3F7FD6)
    EventType.DISPENSE -> Color(0xFF7E57C2)
    else -> Green
}

@Composable
fun EventRow(e: SchoolEvent, onClick: () -> Unit) {
    BarRow(eventColor(e.type), onClick = onClick, trailing = {
        if (e.type == EventType.ABSENCE || e.type == EventType.LATE)
            Tag(if (e.justified) "Justifié" else "Non justifié", if (e.justified) Green else Danger)
    }) {
        Text(EventType.labels[e.type], fontWeight = FontWeight.Bold, fontSize = 14.sp, color = eventColor(e.type))
        val d = e.date.day().longFrYear()
        Text(
            when (e.type) {
                EventType.ABSENCE -> "$d de ${hm(e.startMin)} à ${hm(e.endMin)}"
                EventType.LATE -> "$d à ${hm(e.startMin)} • ${e.durationMin} min"
                EventType.DISPENSE -> if (e.endDate > e.date) "Du ${e.date.day().shortDayFr()} au ${e.endDate.day().shortDayFr()}" else d
                else -> d
            }, fontSize = 13.sp,
        )
        if (e.reason.isNotBlank()) Text((if (e.type == EventType.DISPENSE) "Matière : " else "Motif : ") + e.reason, fontSize = 13.sp, color = TextSoft)
        if (e.author.isNotBlank()) Text(e.author, fontSize = 12.5.sp, color = TextSoft)
        if (e.comment.isNotBlank()) Text(e.comment, fontSize = 12.5.sp, color = TextSoft)
    }
}

@Composable
private fun CounterBox(label: String, value: String, color: Color, modifier: Modifier) {
    NpCard(modifier) {
        Column(Modifier.fillMaxWidth().padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = color)
            Text(label, fontSize = 12.sp, color = TextSoft, maxLines = 1)
        }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun AbsencesScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val events by vm.events.collectAsStateWithLifecycle()
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var filter by rememberSaveable { mutableIntStateOf(0) } // 0 tout, 1 non justifiées, 2 justifiées
    val all = events.filter { it.type == EventType.ABSENCE || it.type == EventType.LATE }
    val abs = all.filter { it.type == EventType.ABSENCE }
    val late = all.filter { it.type == EventType.LATE }
    fun hours(l: List<SchoolEvent>) = l.sumOf { (it.endMin - it.startMin).coerceAtLeast(0) } / 60.0
    val shown = all.filter { (tab == 1 || it.type == EventType.ABSENCE) && (tab == 0 || it.type == EventType.LATE) }
        .filter { filter == 0 || (filter == 2) == it.justified }
    ScreenScaffold(title = "Absences", fab = { AddFab("Ajouter") { nav.push("admin/event/0?type=${if (tab == 1) 1 else 0}") } }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            NpTabs(listOf("Absences", "Retards", "Récapitulatif"), tab) { tab = it }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tab == 2) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CounterBox("Absences", "${abs.size}", Danger, Modifier.weight(1f))
                            CounterBox("Heures manquées", num(hours(abs), 1), Danger, Modifier.weight(1f))
                            CounterBox("Retards", "${late.size}", Orange, Modifier.weight(1f))
                        }
                    }
                    item {
                        NpCard {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Justification", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                RecapLine("Absences justifiées", "${abs.count { it.justified }}", "${num(hours(abs.filter { it.justified }), 1)} h", Green)
                                RecapLine("Absences non justifiées", "${abs.count { !it.justified }}", "${num(hours(abs.filter { !it.justified }), 1)} h", Danger)
                                RecapLine("Retards justifiés", "${late.count { it.justified }}", "${late.filter { it.justified }.sumOf { it.durationMin }} min", Green)
                                RecapLine("Retards non justifiés", "${late.count { !it.justified }}", "${late.filter { !it.justified }.sumOf { it.durationMin }} min", Danger)
                            }
                        }
                    }
                    val byReason = all.groupBy { it.reason.ifBlank { "Motif non précisé" } }.toList().sortedByDescending { it.second.size }
                    if (byReason.isNotEmpty()) item {
                        NpCard {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("Par motif", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                byReason.forEach { (r, l) ->
                                    val a = l.count { it.type == EventType.ABSENCE }; val t = l.size - a
                                    RecapLine(r, listOfNotNull(a.takeIf { it > 0 }?.let { "$it abs." }, t.takeIf { it > 0 }?.let { "$it ret." }).joinToString(" • "), null, TextSoft)
                                }
                            }
                        }
                    }
                    if (abs.any { !it.justified }) item {
                        Text("À justifier", fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp))
                    }
                    items(all.filter { !it.justified }, key = { it.id }) { e -> NpCard { EventRow(e) { nav.push("admin/event/${e.id}") } } }
                } else {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf("Toutes", "Non justifiées", "Justifiées").forEachIndexed { i, l ->
                                FilterChip(selected = filter == i, onClick = { filter = i }, label = { Text(l, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Green, selectedLabelColor = Color.White))
                            }
                        }
                    }
                    if (shown.isEmpty()) item { EmptyState(if (tab == 0) "Aucune absence." else "Aucun retard.", Icons.Default.EventAvailable) }
                    items(shown, key = { it.id }) { e ->
                        NpCard {
                            EventRow(e) { nav.push("admin/event/${e.id}") }
                            Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, bottom = 4.dp), horizontalArrangement = Arrangement.End) {
                                TextButton(onClick = { vm.saveEvent(e.copy(justified = !e.justified)) }) {
                                    Text(if (e.justified) "Marquer non justifiée" else "Justifier", color = if (e.justified) Danger else Green, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
                item { Spacer(Modifier.navigationBarsPadding().height(70.dp)) }
            }
        }
    }
}

@Composable
private fun RecapLine(label: String, value: String, extra: String?, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(color))
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 14.sp, modifier = Modifier.weight(1f))
        Text(value, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        if (extra != null) Text("  ($extra)", fontSize = 12.5.sp, color = TextSoft)
    }
}

@Composable
fun SchoolLifeScreen(initialTab: Int) {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val events by vm.events.collectAsStateWithLifecycle()
    var tab by rememberSaveable(initialTab) { mutableIntStateOf(initialTab) }
    val types = listOf(null, EventType.PUNISHMENT, EventType.OBSERVATION, EventType.ENCOURAGEMENT, EventType.DISPENSE)
    val list = events.filter { types[tab] == null || it.type == types[tab] }
    ScreenScaffold(title = "Vie scolaire", fab = { AddFab("Ajouter") { nav.push("admin/event/0?type=${types[tab] ?: 3}") } }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            NpTabs(listOf("Récapitulatif", "Punitions", "Observations", "Encouragements", "Dispenses"), tab) { tab = it }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (tab == 0) item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            EventType.labels.take(3).forEachIndexed { i, l -> CounterBox(l + "s", "${events.count { it.type == i }}", eventColor(i), Modifier.weight(1f)) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            (3..5).forEach { i -> CounterBox(EventType.labels[i] + "s", "${events.count { it.type == i }}", eventColor(i), Modifier.weight(1f)) }
                        }
                    }
                }
                if (list.isEmpty()) item { EmptyState("Rien à signaler.", Icons.Default.SentimentSatisfied) }
                items(list, key = { it.id }) { e -> NpCard { EventRow(e) { nav.push("admin/event/${e.id}") } } }
                item { Spacer(Modifier.navigationBarsPadding().height(70.dp)) }
            }
        }
    }
}

// ---------------------------------------------------------------- Informations

@Composable
fun InfosScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val infos by vm.infos.collectAsStateWithLifecycle()
    ScreenScaffold(title = "Informations", fab = { AddFab("Information") { nav.push("admin/info/0") } }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (infos.isEmpty()) item { EmptyState("Aucune information.", Icons.Default.Campaign) }
            items(infos, key = { it.id }) { info ->
                NpCard(onClick = { nav.push("info/${info.id}") }) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(38.dp).clip(CircleShape).background(if (info.important) Danger.copy(alpha = .12f) else GreenLight), contentAlignment = Alignment.Center) {
                            Icon(if (info.important) Icons.Default.PriorityHigh else Icons.Default.Campaign, null, tint = if (info.important) Danger else Green)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(info.title, fontWeight = if (info.read) FontWeight.Normal else FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("${info.author} • ${info.date.day().shortDayFr()}", fontSize = 12.sp, color = TextSoft)
                            Text(info.content, fontSize = 13.sp, color = TextSoft, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        }
                        if (!info.read) Box(Modifier.size(10.dp).clip(CircleShape).background(Green))
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding().height(70.dp)) }
        }
    }
}

@Composable
fun InfoDetailScreen(id: Long) {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val infos by vm.infos.collectAsStateWithLifecycle()
    val info = infos.firstOrNull { it.id == id }
    LaunchedEffect(info?.id) { if (info != null && !info.read) vm.setInfoRead(info.id, true) }
    ScreenScaffold(
        title = "Information", top = false,
        actions = {
            if (info != null) {
                IconButton(onClick = { vm.setInfoRead(info.id, false); nav.back() }) { Icon(Icons.Default.MarkEmailUnread, "Marquer non lue") }
                IconButton(onClick = { nav.push("admin/info/${info.id}") }) { Icon(Icons.Default.Edit, "Modifier") }
            }
        },
    ) { padding ->
        if (info == null) { Box(Modifier.padding(padding)) { EmptyState("Information introuvable.") }; return@ScreenScaffold }
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(12.dp)) {
            NpCard {
                Column(Modifier.padding(16.dp)) {
                    if (info.important) { Tag("IMPORTANT", Danger, filled = true); Spacer(Modifier.height(8.dp)) }
                    Text(info.title, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("${info.author} — ${info.date.day().longFrYear()}", color = TextSoft, fontSize = 13.sp)
                    HorizontalDivider(Modifier.padding(vertical = 12.dp), color = CardBorder)
                    Text(info.content, fontSize = 15.sp, lineHeight = 22.sp)
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Paramètres

@Composable
fun SettingsRow(icon: ImageVector, title: String, sub: String? = null, color: Color = TextMain, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 14.dp, vertical = 13.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = if (color == TextMain) Green else color)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = color, fontSize = 15.sp)
            if (sub != null) Text(sub, color = TextSoft, fontSize = 12.5.sp)
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = TextSoft)
    }
}

@Composable
fun SettingsScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val profile by vm.profile.collectAsStateWithLifecycle()
    var confirm by remember { mutableStateOf<Int?>(null) }
    var pendingRestore by remember { mutableStateOf<android.net.Uri?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri -> uri?.let { vm.exportTo(it) } }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> pendingRestore = uri }

    ScreenScaffold(title = "Paramètres") { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(12.dp)) {
            SectionHeader("Mon compte")
            NpCard {
                SettingsRow(Icons.Default.Person, profile.studentName, listOf(profile.className, profile.schoolName, profile.schoolYear).filter { it.isNotBlank() }.joinToString(" • ")) { nav.push("admin/profile") }
                HorizontalDivider(color = DividerColor)
                SettingsRow(Icons.Default.DateRange, "Période en cours", profile.periodName(profile.currentPeriod)) { nav.push("admin/profile") }
                HorizontalDivider(color = DividerColor)
                SettingsRow(Icons.Default.SwapHoriz, "Semaines ${profile.weekShort(true)} / ${profile.weekShort(false)}",
                    if (profile.abEnabled) "Activées — cette semaine : ${profile.weekShort(profile.isWeekA(LocalDate.now()))}" else "Désactivées") { nav.push("admin/profile") }
                HorizontalDivider(color = DividerColor)
                Column(Modifier.padding(14.dp)) {
                    Text("Nom des semaines", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    ChipsRow(listOf("S" to "Semaine S1 / S2", "AB" to "Semaine A / B"), profile.weekNaming, { vm.setSetting("weekNaming", it) })
                }
                HorizontalDivider(color = DividerColor)
                SettingsRow(Icons.Default.SwitchAccount, "Changer de compte", "Créer un compte vide ou un modèle d'élève") { vm.openRoute.value = "login" }
                HorizontalDivider(color = DividerColor)
                SettingsRow(Icons.Default.Tune, "Personnalisation", "Modifier l'emploi du temps, les matières, les notes…") { nav.goTop("admin") }
            }
            SectionHeader("Connexion et notifications")
            NpCard {
                Column(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                    SwitchRow("Écran de connexion au lancement", profile.loginScreen, "Purement visuel, aucun mot de passe vérifié") { vm.setSetting("loginScreen", it.toString()) }
                    SwitchRow("Nouvelle note", profile.notifGrades) { vm.setSetting("notifGrades", it.toString()) }
                    SwitchRow("Devoirs pour demain", profile.notifHomework, "Rappel chaque soir à 18h") { vm.setSetting("notifHomework", it.toString()) }
                    SwitchRow("Nouveau message", profile.notifMessages) { vm.setSetting("notifMessages", it.toString()) }
                }
            }
            SectionHeader("Apparence")
            NpCard {
                Column(Modifier.padding(14.dp)) {
                    Text("Thème", fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    ChipsRow(listOf("system" to "Auto", "dark" to "Sombre", "light" to "Clair"), profile.themeMode, { vm.setSetting("themeMode", it) })
                    Text("« Auto » suit le mode sombre du téléphone.", fontSize = 12.sp, color = TextSoft, modifier = Modifier.padding(top = 6.dp))
                }
            }
            SectionHeader("Données")
            NpCard {
                SettingsRow(Icons.Default.Save, "Sauvegarder les données", "Exporter un fichier .json") {
                    exportLauncher.launch("notepro-sauvegarde-${LocalDate.now()}.json")
                }
                HorizontalDivider(color = DividerColor)
                SettingsRow(Icons.Default.Restore, "Restaurer une sauvegarde", "Remplace toutes les données actuelles") {
                    importLauncher.launch(arrayOf("application/json", "application/octet-stream", "text/plain", "*/*"))
                }
                HorizontalDivider(color = DividerColor)
                SettingsRow(Icons.Default.Refresh, "Recharger les données d'exemple", "Efface tout puis remet la démonstration", Orange) { confirm = 1 }
                HorizontalDivider(color = DividerColor)
                SettingsRow(Icons.Default.DeleteForever, "Réinitialiser toutes les données", "Repartir d'un Notepro vide", Danger) { confirm = 0 }
            }
            SectionHeader("À propos")
            NpCard {
                Column(Modifier.padding(14.dp)) {
                    Text("Notepro 1.10", fontWeight = FontWeight.Bold)
                    Text("Application de vie scolaire fictive et personnalisable. Fonctionne entièrement hors ligne : aucune connexion à un établissement, aucun compte. Toutes les données sont stockées uniquement sur cet appareil.", fontSize = 13.sp, color = TextSoft)
                }
            }
            Spacer(Modifier.navigationBarsPadding().height(16.dp))
        }
    }

    confirm?.let { c ->
        ConfirmDialog(
            title = if (c == 0) "Tout réinitialiser ?" else "Recharger l'exemple ?",
            text = "Toutes vos données actuelles (emploi du temps, matières, notes, devoirs…) seront définitivement effacées. Pensez à faire une sauvegarde avant.",
            confirm = if (c == 0) "Tout effacer" else "Recharger",
            onDismiss = { confirm = null },
            onConfirm = { vm.resetAll(withDemo = c == 1) },
        )
    }
    pendingRestore?.let { uri ->
        ConfirmDialog(
            title = "Restaurer cette sauvegarde ?",
            text = "Les données actuelles seront remplacées par celles du fichier choisi.",
            confirm = "Restaurer",
            onDismiss = { pendingRestore = null },
            onConfirm = { vm.importFrom(uri) },
        )
    }
}
