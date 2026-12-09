package fr.notepro.app.ui.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.notepro.app.data.AgendaEvent
import fr.notepro.app.ui.LocalAppNav
import fr.notepro.app.ui.LocalVm
import fr.notepro.app.ui.components.*
import fr.notepro.app.ui.screens.AgendaRow
import fr.notepro.app.ui.theme.*
import fr.notepro.app.util.*
import java.time.LocalDate

/** Rubrique « Agenda » (consultation). */
@Composable
fun AgendaScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val agenda by vm.agenda.collectAsStateWithLifecycle()
    val today = LocalDate.now().toEpochDay()
    val upcoming = agenda.filter { it.endDate >= today }.sortedBy { it.startDate }
    val past = agenda.filter { it.endDate < today }.sortedByDescending { it.startDate }
    ScreenScaffold(title = "Agenda", actions = {
        IconButton(onClick = { nav.push("admin/agenda") }) { Icon(Icons.Default.Edit, "Modifier l'agenda") }
    }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).background(Gap), verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(top = 10.dp)) {
            item {
                HomeSection("À venir", decor = Icons.Default.Event) {
                    if (upcoming.isEmpty()) EmptyState("Aucun événement à venir", Icons.Default.Event)
                    upcoming.forEachIndexed { i, a -> AgendaRow(a, i) { nav.push("admin/agenda/${a.id}") } }
                }
            }
            if (past.isNotEmpty()) item {
                HomeSection("Passés") {
                    past.forEach { a -> AgendaRow(a, 2) { nav.push("admin/agenda/${a.id}") } }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding().height(16.dp)) }
        }
    }
}

/** Liste d'administration de l'agenda. */
@Composable
fun AdminAgendaScreen() {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val agenda by vm.agenda.collectAsStateWithLifecycle()
    var toDelete by remember { mutableStateOf<AgendaEvent?>(null) }
    ScreenScaffold(title = "Agenda", top = false, fab = { AddFab("Événement") { nav.push("admin/agenda/0") } }) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(12.dp)) {
            if (agenda.isEmpty()) item { EmptyState("Aucun événement. Ajoutez vacances, sorties, réunions…", Icons.Default.Event) }
            else item {
                NpCard {
                    agenda.forEachIndexed { i, a ->
                        if (i > 0) HorizontalDivider(color = DividerColor)
                        AdminRow(Green, { nav.push("admin/agenda/${a.id}") },
                            listOf("Modifier" to { nav.push("admin/agenda/${a.id}") }, "Supprimer" to { toDelete = a })) {
                            Text(a.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            val s = a.startDate.day(); val e = a.endDate.day()
                            Text(if (s == e) "Le ${dayMonth(s)} ${s.year}" else "Du ${dayMonth(s)} au ${dayMonth(e)} ${e.year}", fontSize = 13.sp, color = TextSoft)
                        }
                    }
                }
            }
            item { Spacer(Modifier.navigationBarsPadding().height(80.dp)) }
        }
    }
    toDelete?.let { a -> ConfirmDialog("Supprimer cet événement ?", a.title, onDismiss = { toDelete = null }, onConfirm = { vm.deleteAgenda(a) }) }
}

@Composable
fun AgendaFormScreen(id: Long) {
    val vm = LocalVm.current
    val nav = LocalAppNav.current
    val agenda by vm.agenda.collectAsStateWithLifecycle()
    val existing = agenda.firstOrNull { it.id == id }
    val k = existing?.id
    var title by remember(k) { mutableStateOf(existing?.title ?: "") }
    var start by remember(k) { mutableLongStateOf(existing?.startDate ?: LocalDate.now().toEpochDay()) }
    var end by remember(k) { mutableLongStateOf(existing?.endDate ?: LocalDate.now().toEpochDay()) }
    var description by remember(k) { mutableStateOf(existing?.description ?: "") }
    var noClass by remember(k) { mutableStateOf(existing?.noClass ?: false) }
    val error = when {
        title.isBlank() -> "Ajoutez un titre."
        end < start -> "La date de fin doit être après la date de début."
        else -> null
    }
    val kb = androidx.compose.foundation.text.KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
    FormScreen(
        title = if (existing == null) "Nouvel événement" else "Modifier l'événement",
        canSave = error == null, error = error,
        onDelete = existing?.let { { vm.deleteAgenda(it); nav.back() } },
        onSave = { vm.saveAgenda(AgendaEvent(existing?.id ?: 0, title.trim(), start, end, description.trim(), noClass)); nav.back() },
    ) {
        NpTextField(title, { title = it }, "Titre (ex. : Vacances de Noël)", keyboardOptions = kb)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            DateField("Début", start, Modifier.weight(1f)) { start = it; if (end < it) end = it }
            DateField("Fin", end, Modifier.weight(1f)) { end = it }
        }
        SwitchRow("Pas de cours ces jours-là", noClass, "Vacances, jour férié, pont… L'emploi du temps sera vide.") { noClass = it }
        NpTextField(description, { description = it }, "Description (facultatif)", singleLine = false, minLines = 3, keyboardOptions = kb)
    }
}
