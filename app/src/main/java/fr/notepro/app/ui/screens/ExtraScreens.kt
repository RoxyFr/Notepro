package fr.notepro.app.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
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
import java.time.LocalDate

private val capsKb = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)

// ================================================================ Fichiers et liens

/** Ouvre un fichier joint ou un lien dans l'application adaptée du téléphone. */
fun openUri(context: Context, uri: String, isLink: Boolean) {
    if (uri.isBlank()) return
    val target = if (isLink && !uri.contains("://")) "https://$uri" else uri
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(target)).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    try { context.startActivity(intent) } catch (_: Exception) {
        android.widget.Toast.makeText(context, "Impossible d'ouvrir ce fichier.", android.widget.Toast.LENGTH_SHORT).show()
    }
}

private fun displayName(context: Context, uri: Uri): String =
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
        if (c.moveToFirst()) c.getString(0) else null
    } ?: uri.lastPathSegment ?: "Fichier"

/** Sélecteur de fichier qui garde l'accès au fichier après redémarrage. */
@Composable
fun rememberFilePicker(onPicked: (name: String, uri: String) -> Unit): () -> Unit {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
            onPicked(displayName(context, uri), uri.toString())
        }
    }
    return { launcher.launch(arrayOf("*/*")) }
}

/** Puces cliquables des pièces jointes (affichage). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AttachmentChips(list: List<Attachment>) {
    if (list.isEmpty()) return
    val context = LocalContext.current
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 4.dp)) {
        list.forEach { a ->
            Row(
                Modifier.clip(RoundedCornerShape(14.dp)).border(1.dp, CardBorder, RoundedCornerShape(14.dp))
                    .clickable { openUri(context, a.uri, a.isLink) }.padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(if (a.isLink) Icons.Default.Link else Icons.Default.AttachFile, null, tint = GreenDark, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(4.dp))
                Text(a.name, fontSize = 12.sp, color = GreenDark, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.widthIn(max = 200.dp))
            }
        }
    }
}

/** Éditeur des pièces jointes dans un formulaire. */
@Composable
fun AttachmentEditor(list: SnapshotStateList<Attachment>) {
    var linkDialog by remember { mutableStateOf(false) }
    val pick = rememberFilePicker { name, uri -> list.add(Attachment(ownerType = 0, ownerId = 0, name = name, uri = uri)) }
    FieldLabel("Pièces jointes")
    list.forEachIndexed { i, a ->
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Icon(if (a.isLink) Icons.Default.Link else Icons.Default.AttachFile, null, tint = GreenDark, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(a.name, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, fontSize = 14.sp)
            IconButton(onClick = { list.removeAt(i) }) { Icon(Icons.Default.Close, "Retirer", tint = TextSoft) }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedButton(onClick = pick) { Icon(Icons.Default.AttachFile, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Fichier", color = GreenDark) }
        OutlinedButton(onClick = { linkDialog = true }) { Icon(Icons.Default.Link, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Lien", color = GreenDark) }
    }
    if (linkDialog) LinkDialog(onDismiss = { linkDialog = false }) { name, url ->
        list.add(Attachment(ownerType = 0, ownerId = 0, name = name, uri = url, isLink = true))
    }
}

@Composable
private fun LinkDialog(onDismiss: () -> Unit, onAdd: (String, String) -> Unit) {
    var name by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajouter un lien") },
        text = {
            Column {
                NpTextField(url, { url = it.trim() }, "Adresse (ex. : fr.wikipedia.org/…)", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
                NpTextField(name, { name = it }, "Nom affiché (facultatif)", keyboardOptions = capsKb)
            }
        },
        confirmButton = {
            TextButton(enabled = url.isNotBlank(), onClick = { onAdd(name.trim().ifBlank { url.substringAfter("://") }, url); onDismiss() }) { Text("Ajouter", color = Green) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
    )
}

// ================================================================ Casier numérique

val DOC_CATEGORIES = listOf("Circulaire", "Autorisation", "Règlement", "Cours", "Autre")

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DocumentsScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val context = LocalContext.current
    val docs by vm.documents.collectAsStateWithLifecycle()
    var cat by rememberSaveable { mutableStateOf("") }
    val shown = docs.filter { cat.isEmpty() || it.category == cat }
    ScreenScaffold(title = "Casier numérique", fab = { AddFab("Déposer") { nav.push("admin/document/0") } }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            item {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (listOf("") + DOC_CATEGORIES).forEach { c ->
                        FilterChip(selected = cat == c, onClick = { cat = c }, label = { Text(c.ifEmpty { "Tous" }, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Green, selectedLabelColor = Color.White))
                    }
                }
            }
            if (shown.isEmpty()) item { EmptyState("Aucun document dans le casier.", Icons.Default.FolderOpen) }
            items(shown, key = { it.id }) { d ->
                NpCard(onClick = {
                    if (!d.read) vm.saveDocument(d.copy(read = true))
                    openUri(context, d.uri, d.isLink)
                }) {
                    Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)).background(GreenLight), contentAlignment = Alignment.Center) {
                            Icon(if (d.isLink) Icons.Default.Link else Icons.Default.Description, null, tint = GreenDark)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(d.title, fontWeight = if (d.read) FontWeight.Medium else FontWeight.Bold, fontSize = 14.5.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(listOf(d.category, d.author, dayMonth(d.date.day())).filter { it.isNotBlank() }.joinToString(" • "), fontSize = 12.sp, color = TextSoft)
                            if (d.uri.isBlank()) Text("Aucun fichier joint", fontSize = 12.sp, color = TextSoft, fontStyle = FontStyle.Italic)
                        }
                        if (!d.read) Box(Modifier.size(10.dp).clip(CircleShape).background(Green))
                        IconButton(onClick = { nav.push("admin/document/${d.id}") }) { Icon(Icons.Default.Edit, "Modifier", tint = TextSoft) }
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding().height(70.dp)) }
        }
    }
}

@Composable
fun DocumentFormScreen(id: Long) {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val docs by vm.documents.collectAsStateWithLifecycle()
    val existing = docs.firstOrNull { it.id == id }
    val k = existing?.id
    var title by remember(k) { mutableStateOf(existing?.title ?: "") }
    var category by remember(k) { mutableStateOf(existing?.category ?: DOC_CATEGORIES.first()) }
    var author by remember(k) { mutableStateOf(existing?.author ?: "Direction") }
    var date by remember(k) { mutableLongStateOf(existing?.date ?: LocalDate.now().toEpochDay()) }
    var uri by remember(k) { mutableStateOf(existing?.uri ?: "") }
    var isLink by remember(k) { mutableStateOf(existing?.isLink ?: false) }
    var fileName by remember(k) { mutableStateOf(if (existing?.isLink == false && existing.uri.isNotBlank()) "Fichier joint" else "") }
    val pick = rememberFilePicker { name, u -> uri = u; isLink = false; fileName = name; if (title.isBlank()) title = name.substringBeforeLast('.') }
    val error = if (title.isBlank()) "Ajoutez un titre." else null
    FormScreen(
        title = if (existing == null) "Nouveau document" else "Modifier le document",
        canSave = error == null, error = error,
        onDelete = existing?.let { { vm.deleteDocument(it); nav.back() } },
        onSave = { vm.saveDocument(SchoolDocument(existing?.id ?: 0, title.trim(), category, author.trim(), date, uri.trim(), isLink, existing?.read ?: false)); nav.back() },
    ) {
        NpTextField(title, { title = it }, "Titre", keyboardOptions = capsKb)
        SelectField("Catégorie", DOC_CATEGORIES.map { it to it }, category, { category = it })
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NpTextField(author, { author = it }, "Déposé par", Modifier.weight(1f), keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
            DateField("Date", date, Modifier.weight(1f)) { date = it }
        }
        ChipsRow(listOf(false to "Fichier", true to "Lien"), isLink, { isLink = it; uri = ""; fileName = "" })
        if (isLink) NpTextField(uri, { uri = it.trim() }, "Adresse du lien", keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
        else Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = pick) { Icon(Icons.Default.AttachFile, null, modifier = Modifier.size(16.dp)); Spacer(Modifier.width(4.dp)); Text("Choisir un fichier", color = GreenDark) }
            Spacer(Modifier.width(10.dp))
            Text(fileName.ifBlank { "Aucun fichier" }, fontSize = 13.sp, color = TextSoft, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

// ================================================================ Rencontres parents-professeurs

private fun meetingColor(status: Int) = when (status) { 1 -> Green; 2 -> Danger; else -> Orange }

@Composable
fun MeetingsScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val meetings by vm.meetings.collectAsStateWithLifecycle()
    val today = LocalDate.now().toEpochDay()
    val upcoming = meetings.filter { it.date >= today }
    val past = meetings.filter { it.date < today }.reversed()
    ScreenScaffold(title = "Rencontres parents-profs", fab = { AddFab("Rendez-vous") { nav.push("admin/meeting/0") } }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (meetings.isEmpty()) item { EmptyState("Aucune rencontre prévue.", Icons.Default.Handshake) }
            if (upcoming.isNotEmpty()) item { SectionHeader("À venir") }
            items(upcoming, key = { it.id }) { m -> MeetingCard(m) { nav.push("admin/meeting/${m.id}") } }
            if (past.isNotEmpty()) item { SectionHeader("Passées") }
            items(past, key = { it.id }) { m -> MeetingCard(m) { nav.push("admin/meeting/${m.id}") } }
            item { Spacer(Modifier.navigationBarsPadding().height(70.dp)) }
        }
    }
}

@Composable
private fun MeetingCard(m: Meeting, onClick: () -> Unit) {
    NpCard(onClick = onClick) {
        BarRow(meetingColor(m.status), trailing = { Tag(MeetingStatus.labels.getOrElse(m.status) { "" }, meetingColor(m.status)) }) {
            Text(m.participant, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
            if (m.title.isNotBlank()) Text(m.title, fontSize = 13.5.sp)
            Text("${m.date.day().longFr()} • ${hm(m.startMin)} – ${hm(m.startMin + m.durationMin)}", fontSize = 13.sp, color = GreenDark, fontWeight = FontWeight.Medium)
            if (m.place.isNotBlank()) Text(m.place, fontSize = 12.5.sp, color = TextSoft)
            if (m.note.isNotBlank()) Text(m.note, fontSize = 12.5.sp, color = TextSoft)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MeetingFormScreen(id: Long) {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val meetings by vm.meetings.collectAsStateWithLifecycle()
    val teachers by vm.teachers.collectAsStateWithLifecycle()
    val existing = meetings.firstOrNull { it.id == id }
    val k = existing?.id
    var participant by remember(k) { mutableStateOf(existing?.participant ?: "") }
    var title by remember(k) { mutableStateOf(existing?.title ?: "Rencontre parents-professeurs") }
    var date by remember(k) { mutableLongStateOf(existing?.date ?: LocalDate.now().plusDays(7).toEpochDay()) }
    var start by remember(k) { mutableIntStateOf(existing?.startMin ?: (17 * 60)) }
    var duration by remember(k) { mutableStateOf(existing?.durationMin?.toString() ?: "10") }
    var place by remember(k) { mutableStateOf(existing?.place ?: "") }
    var status by remember(k) { mutableIntStateOf(existing?.status ?: 0) }
    var note by remember(k) { mutableStateOf(existing?.note ?: "") }
    val error = if (participant.isBlank()) "Choisissez avec qui." else if ((duration.toIntOrNull() ?: 0) <= 0) "Durée invalide." else null
    FormScreen(
        title = if (existing == null) "Nouveau rendez-vous" else "Modifier le rendez-vous",
        canSave = error == null, error = error,
        onDelete = existing?.let { { vm.deleteMeeting(it); nav.back() } },
        onSave = {
            vm.saveMeeting(Meeting(existing?.id ?: 0, participant.trim(), title.trim(), date, start, duration.toIntOrNull() ?: 10, place.trim(), status, note.trim()))
            nav.back()
        },
    ) {
        NpTextField(participant, { participant = it }, "Avec", keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (teachers.map { it.name } + listOf("Professeur principal", "CPE")).forEach { s ->
                FilterChip(selected = participant == s, onClick = { participant = s }, label = { Text(s, fontSize = 12.sp) })
            }
        }
        NpTextField(title, { title = it }, "Objet", keyboardOptions = capsKb)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DateField("Date", date, Modifier.weight(1f)) { date = it }
            TimeField("Heure", start, Modifier.weight(1f)) { start = it }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NpTextField(duration, { duration = it.filter(Char::isDigit).take(3) }, "Durée", Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), suffix = "min")
            NpTextField(place, { place = it }, "Lieu / salle", Modifier.weight(1f), keyboardOptions = capsKb)
        }
        SelectField("État", MeetingStatus.labels.mapIndexed { i, l -> i to l }, status, { status = it })
        NpTextField(note, { note = it }, "Note", singleLine = false, minLines = 2, keyboardOptions = capsKb)
    }
}

// ================================================================ Écran de connexion (purement visuel)

/** Écran « Sélectionnez votre compte » au lancement. Purement visuel : aucun mot de passe. */
@Composable
fun LoginScreen(profile: fr.notepro.app.data.Profile, onLogin: (route: String?) -> Unit) {
    val vm = LocalVm.current
    val activity = LocalContext.current as? android.app.Activity
    androidx.activity.compose.BackHandler { activity?.finish() }
    var loading by remember { mutableStateOf<String?>(null) }   // route à ouvrir ("" = accueil)
    var busyId by remember { mutableStateOf<Int?>(null) }        // compte en cours d'ouverture
    var accounts by remember { mutableStateOf(vm.accounts()) }
    var showNew by remember { mutableStateOf(false) }
    var toDelete by remember { mutableStateOf<fr.notepro.app.data.Account?>(null) }
    LaunchedEffect(loading) { loading?.let { kotlinx.coroutines.delay(700); onLogin(it.ifEmpty { null }) } }
    val bg = Color(0xFF262626); val teal = Color(0xFF00897B)
    val active = vm.accountId
    fun open(id: Int, route: String = "") {
        if (loading != null || busyId != null) return
        busyId = id
        if (id == active) loading = route else activity?.let { vm.switchAccount(it, id, route) }
    }
    Box(Modifier.fillMaxSize().background(bg).clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) {}) {
        Column(Modifier.fillMaxSize()) {
            // Bandeau à rayures
            androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().background(teal).statusBarsPadding().height(110.dp)) {
                val yellow = Color(0xFFF4EC7A)
                val step = 34.dp.toPx(); val len = 22.dp.toPx(); val w = 6.dp.toPx()
                var row = 0
                var y = -len
                while (y < size.height + len) {
                    var x = if (row % 2 == 0) 0f else step / 2
                    while (x < size.width + step) {
                        val t = (x / size.width).coerceIn(0f, 1f)           // l'angle tourne de gauche à droite
                        val ang = Math.toRadians((125 - 95 * t).toDouble())
                        val dx = (kotlin.math.cos(ang) * len / 2).toFloat(); val dy = (kotlin.math.sin(ang) * len / 2).toFloat()
                        drawLine(yellow.copy(alpha = 1f - 0.45f * t), androidx.compose.ui.geometry.Offset(x - dx, y - dy),
                            androidx.compose.ui.geometry.Offset(x + dx, y + dy), strokeWidth = w * (1f - 0.6f * t),
                            cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        x += step
                    }
                    y += step * 0.8f; row++
                }
            }
            Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(fr.notepro.app.R.drawable.logo_app), null,
                    Modifier.size(42.dp).clip(CircleShape))
                Spacer(Modifier.width(10.dp))
                Text("NOTEPRO", color = teal, fontSize = 30.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            }
            Text("Sélectionnez votre compte", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth().padding(top = 26.dp, bottom = 22.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 170.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(accounts, key = { it.id }) { a ->
                    val isActive = a.id == active
                    val name = if (isActive) profile.studentName else a.name.ifBlank { "Compte ${a.id + 1}" }
                    val school = if (isActive) profile.schoolName else a.school
                    var menu by remember { mutableStateOf(false) }
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(8.dp))
                            .border(1.dp, Color(0xFF8A8A8A), RoundedCornerShape(8.dp))
                            .clickable { open(a.id) },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(Modifier.width(5.dp).height(80.dp).background(if (isActive) Color(0xFF2E9E5B) else Color(0xFF5A5A5A)))
                        Spacer(Modifier.width(12.dp))
                        Box(Modifier.size(54.dp).clip(CircleShape).background(Color(0xFF3A3A3A)), contentAlignment = Alignment.Center) {
                            if (isActive) Avatar(40.dp) else Box(Modifier.size(40.dp).clip(CircleShape).background(Yellow), contentAlignment = Alignment.Center) {
                                Text(name.split(" ").mapNotNull { it.firstOrNull()?.uppercase() }.take(2).joinToString(""),
                                    fontWeight = FontWeight.Bold, color = Color(0xFF00584D), fontSize = 14.sp)
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f).padding(vertical = 10.dp)) {
                            Text(school.ifBlank { "Mon établissement" }.uppercase(), color = Color.White, fontWeight = FontWeight.Medium,
                                fontSize = 15.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text("Espace Élèves - $name", color = Color(0xFFBDBDBD), fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        if (busyId == a.id) CircularProgressIndicator(color = teal, strokeWidth = 2.dp, modifier = Modifier.padding(12.dp).size(22.dp))
                        else Box {
                            IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "Options", tint = Color(0xFFB2DFDB)) }
                            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                                DropdownMenuItem(text = { Text("Se connecter") }, onClick = { menu = false; open(a.id) })
                                DropdownMenuItem(text = { Text("Modifier le compte") }, onClick = { menu = false; open(a.id, "admin/profile") })
                                if (!isActive) DropdownMenuItem(text = { Text("Supprimer le compte", color = Danger) }, onClick = { menu = false; toDelete = a })
                            }
                        }
                    }
                }
            }
        }
        // Paramètres (bas gauche) et ajout de compte (bas droite)
        Box(Modifier.align(Alignment.BottomStart).navigationBarsPadding().padding(16.dp).size(48.dp).clip(CircleShape)
            .background(Color(0xFF004D40)).clickable(enabled = loading == null) { open(active, "settings") }, contentAlignment = Alignment.Center) {
            Icon(Icons.Default.Settings, "Paramètres", tint = Color(0xFF80CBC4), modifier = Modifier.size(28.dp))
        }
        FloatingActionButton(onClick = { if (loading == null && busyId == null) showNew = true }, containerColor = teal, contentColor = Color(0xFF1C1C1C),
            shape = CircleShape, modifier = Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(end = 20.dp, bottom = 90.dp).size(64.dp)) {
            Icon(Icons.Default.Add, "Ajouter un compte", modifier = Modifier.size(34.dp))
        }
    }
    if (showNew) NewAccountDialog(onDismiss = { showNew = false }) { template ->
        showNew = false
        busyId = -1
        activity?.let { vm.createAccount(it, template) }
    }
    toDelete?.let { a ->
        ConfirmDialog("Supprimer le compte ?", "Toutes les données de « ${a.name.ifBlank { "ce compte" }} » seront effacées. Cette action est définitive.",
            onDismiss = { toDelete = null }, onConfirm = { vm.deleteAccount(a.id); accounts = vm.accounts() })
    }
}

/** Choix du nouveau compte : vierge ou l'un des modèles. */
@Composable
private fun NewAccountDialog(onDismiss: () -> Unit, onPick: (String) -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouveau compte") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                NewAccountOption(Icons.Default.NoteAdd, "Compte vide", "Aucune donnée : tout est à remplir") { onPick("empty") }
                Text("Modèles prêts à l'emploi", fontSize = 13.sp, color = TextSoft, modifier = Modifier.padding(top = 6.dp))
                fr.notepro.app.data.StudentTemplate.MODELS.forEach { t ->
                    NewAccountOption(if (t.level == 1) Icons.Default.EmojiEvents else Icons.Default.Warning,
                        "${t.name} — ${t.className}", (if (t.female) "Fille" else "Garçon") + " • " + t.label,
                        if (t.level == 1) Green else Danger) { onPick(t.key) }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
    )
}

@Composable
private fun NewAccountOption(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, sub: String, tint: Color = GreenDark, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).border(1.dp, CardBorder, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = tint)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            Text(sub, fontSize = 12.sp, color = TextSoft)
        }
    }
}
