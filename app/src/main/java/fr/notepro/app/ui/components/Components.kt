package fr.notepro.app.ui.components

import android.graphics.BitmapFactory
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import fr.notepro.app.data.Grade
import fr.notepro.app.data.GradeSpecial
import fr.notepro.app.ui.LocalAppNav
import fr.notepro.app.ui.LocalVm
import fr.notepro.app.ui.theme.*
import fr.notepro.app.util.gradeText2
import fr.notepro.app.util.hm
import fr.notepro.app.util.num
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

// ---------------------------------------------------------------- Photo de profil

/** Photo de l'élève (ou initiales sur fond jaune si aucune photo). */
@Composable
fun Avatar(size: Dp, modifier: Modifier = Modifier) {
    val vm = LocalVm.current
    val profile by vm.profile.collectAsStateWithLifecycle()
    val bitmap by produceState<ImageBitmap?>(null, profile.photoVersion) {
        value = if (profile.photoVersion == 0L) null else withContext(Dispatchers.IO) {
            runCatching { BitmapFactory.decodeFile(vm.photoFile.path)?.asImageBitmap() }.getOrNull()
        }
    }
    val b = bitmap
    if (b != null) {
        Image(b, null, contentScale = ContentScale.Crop, modifier = modifier.size(size).clip(CircleShape))
    } else {
        Box(modifier.size(size).clip(CircleShape).background(Yellow), contentAlignment = Alignment.Center) {
            Text(
                profile.studentName.split(" ").mapNotNull { it.firstOrNull()?.uppercase() }.take(2).joinToString(""),
                fontWeight = FontWeight.Bold, color = Color(0xFF00584D), fontSize = (size.value * 0.34f).sp,
            )
        }
    }
}

// ---------------------------------------------------------------- Bandeau supérieur

/** Petits traits jaunes décoratifs autour de la photo. */
@Composable
private fun HeaderDashes(modifier: Modifier) {
    Canvas(modifier) {
        val u = size.width / 110f
        val dashes = listOf(
            Offset(6f, 4f) to Offset(16f, 10f), Offset(26f, 0f) to Offset(34f, 8f), Offset(46f, 2f) to Offset(56f, 8f),
            Offset(66f, 0f) to Offset(74f, 7f), Offset(0f, 22f) to Offset(9f, 29f), Offset(84f, 6f) to Offset(94f, 12f),
            Offset(2f, 44f) to Offset(10f, 51f), Offset(90f, 30f) to Offset(100f, 36f), Offset(4f, 68f) to Offset(12f, 74f),
            Offset(92f, 54f) to Offset(102f, 60f), Offset(30f, 84f) to Offset(40f, 90f),
        )
        dashes.forEach { (a, b) ->
            drawLine(Yellow, Offset(a.x * u, a.y * u), Offset(b.x * u, b.y * u), strokeWidth = 2.4f * u, cap = StrokeCap.Round)
        }
    }
}

/** Icône ☰ stylisée (trois traits de longueurs différentes). */
@Composable
fun MenuGlyph(color: Color = Color.White) {
    Canvas(Modifier.size(width = 26.dp, height = 20.dp)) {
        val w = size.width; val s = 3.dp.toPx()
        drawLine(color, Offset(0f, s / 2), Offset(w, s / 2), s, StrokeCap.Round)
        drawLine(color, Offset(w * .35f, size.height / 2), Offset(w, size.height / 2), s, StrokeCap.Round)
        drawLine(color, Offset(w * .15f, size.height - s / 2), Offset(w, size.height - s / 2), s, StrokeCap.Round)
    }
}

@Composable
fun ScreenScaffold(
    title: String,
    subtitle: String? = null,
    top: Boolean = true,
    fab: (@Composable () -> Unit)? = null,
    actions: @Composable RowScope.() -> Unit = {},
    content: @Composable (PaddingValues) -> Unit,
) {
    val nav = LocalAppNav.current
    val vm = LocalVm.current
    val profile by vm.profile.collectAsStateWithLifecycle()
    Scaffold(
        containerColor = Background,
        topBar = {
            Box(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(bottomStart = 18.dp, bottomEnd = 18.dp))
                    .background(Green)
                    .statusBarsPadding()
                    .height(if (top) 88.dp else 64.dp)
            ) {
                if (top) {
                    HeaderDashes(Modifier.padding(start = 4.dp, top = 2.dp).size(width = 104.dp, height = 84.dp))
                    Avatar(58.dp, Modifier.align(Alignment.CenterStart).padding(start = 18.dp).clickable { nav.push("admin/profile") })
                    Text(
                        profile.studentName, color = Color.White.copy(alpha = .9f), fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.align(Alignment.TopStart).padding(start = 92.dp, top = 6.dp, end = 110.dp),
                    )
                } else {
                    IconButton(onClick = { nav.back() }, modifier = Modifier.align(Alignment.CenterStart).padding(start = 4.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Retour", tint = Color.White)
                    }
                }
                Column(
                    Modifier.align(if (top) Alignment.BottomCenter else Alignment.Center)
                        .padding(bottom = if (top) 10.dp else 0.dp, start = 64.dp, end = 64.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
                    if (subtitle != null) Text(subtitle, color = Color.White.copy(alpha = .85f), fontSize = 12.sp, maxLines = 1)
                }
                Row(
                    Modifier.align(if (top) Alignment.TopEnd else Alignment.CenterEnd).padding(end = 6.dp, top = if (top) 8.dp else 0.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CompositionLocalProvider(LocalContentColor provides Color.White) { actions() }
                    if (top) {
                        IconButton(onClick = { nav.goTop("home") }) { Icon(Icons.Default.Home, "Page d'accueil", tint = Color.White, modifier = Modifier.size(26.dp)) }
                        IconButton(onClick = nav.openDrawer) { MenuGlyph() }
                    }
                }
            }
        },
        floatingActionButton = { fab?.invoke() },
        content = content,
    )
}

@Composable
fun AddFab(text: String = "Ajouter", onClick: () -> Unit) {
    ExtendedFloatingActionButton(
        onClick = onClick, containerColor = Green, contentColor = Color.White,
        icon = { Icon(Icons.Default.Add, null) }, text = { Text(text, fontWeight = FontWeight.Bold) },
        shape = RoundedCornerShape(28.dp),
    )
}

// ---------------------------------------------------------------- Sections façon page d'accueil

/** Bouton « Tout voir ↗ ». */
@Composable
fun SeeAllPill(onClick: () -> Unit) {
    Row(
        Modifier.clip(RoundedCornerShape(50)).border(1.dp, Color(0xFF2E9083), RoundedCornerShape(50))
            .clickable(onClick = onClick).padding(horizontal = 10.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Tout voir", fontSize = 13.sp, color = TextMain, fontWeight = FontWeight.Medium)
        Spacer(Modifier.width(6.dp))
        Icon(Icons.Default.NorthEast, null, tint = TextMain, modifier = Modifier.size(16.dp))
    }
}

/** Bloc pleine largeur : bouton « Tout voir », titre centré et grande icône décorative en filigrane. */
@Composable
fun HomeSection(
    title: String?,
    onSeeAll: (() -> Unit)? = null,
    decor: ImageVector? = null,
    background: Color = Background,
    titleColor: Color = GreenDark,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(Modifier.fillMaxWidth().background(background)) {
        if (decor != null) {
            Icon(
                decor, null, tint = Green.copy(alpha = if (IsDark) .28f else .12f),
                modifier = Modifier.align(Alignment.BottomEnd).offset(x = 18.dp, y = 6.dp).size(150.dp),
            )
        }
        Column(Modifier.fillMaxWidth().padding(vertical = 10.dp).animateContentSize()) {
            if (onSeeAll != null) Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp), horizontalArrangement = Arrangement.End) { SeeAllPill(onSeeAll) }
            if (title != null) Text(
                title, color = titleColor, fontWeight = FontWeight.Bold, fontSize = 16.sp, textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp, bottom = 8.dp, start = 16.dp, end = 16.dp),
            )
            content()
        }
    }
}

/** Case verte d'une note : « 19,00 », « 5,50 /10 », « N.Not »… */
@Composable
fun GradeBox(g: Grade, modifier: Modifier = Modifier) {
    Box(
        modifier.widthIn(min = 96.dp).height(30.dp).clip(RoundedCornerShape(2.dp)).background(GradeBox).padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(gradeText2(g), color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            if (g.special == GradeSpecial.NORMAL && g.scale != 20.0)
                Text(" /${num(g.scale)}", color = Color.White.copy(alpha = .85f), fontSize = 11.sp, modifier = Modifier.padding(bottom = 1.dp))
        }
    }
}

// ---------------------------------------------------------------- Cartes

@Composable
fun NpCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = modifier.fillMaxWidth().then(if (onClick != null) Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(6.dp),
        color = CardSurface,
        border = BorderStroke(1.dp, CardBorder),
    ) { Column(Modifier.animateContentSize(), content = content) }
}

/** Carte avec en-tête cliquable. */
@Composable
fun HomeCard(title: String, icon: ImageVector, count: Int? = null, onOpen: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    NpCard {
        Row(
            Modifier.fillMaxWidth().clickable(onClick = onOpen).background(GreenLight).padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = GreenDark, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(title, color = GreenDark, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
            if (count != null && count > 0) {
                Box(Modifier.clip(CircleShape).background(Green).padding(horizontal = 7.dp, vertical = 1.dp)) {
                    Text("$count", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.width(4.dp))
            }
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = GreenDark)
        }
        HorizontalDivider(color = CardBorder)
        content()
    }
}

@Composable
fun ColorBar(color: Color, height: Dp? = null, width: Dp = 5.dp) {
    Box(
        Modifier.width(width).then(if (height != null) Modifier.height(height) else Modifier.fillMaxHeight())
            .clip(RoundedCornerShape(3.dp)).background(color)
    )
}

@Composable
fun ColorDot(color: Color, size: Dp = 12.dp) {
    Box(Modifier.size(size).clip(CircleShape).background(color))
}

/** Ligne générique avec barre de couleur à gauche. */
@Composable
fun BarRow(color: Color, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, trailing: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Row(
        modifier.fillMaxWidth().height(IntrinsicSize.Min)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ColorBar(color)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f), content = content)
        if (trailing != null) { Spacer(Modifier.width(8.dp)); trailing() }
    }
}

@Composable
fun SectionHeader(text: String, modifier: Modifier = Modifier, trailing: String? = null) {
    Row(modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 14.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, color = GreenDark, fontWeight = FontWeight.Bold, fontSize = 14.sp, modifier = Modifier.weight(1f))
        if (trailing != null) Text(trailing, color = TextSoft, fontSize = 13.sp)
    }
}

@Composable
fun EmptyState(text: String, icon: ImageVector = Icons.Default.Inbox, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(vertical = 28.dp, horizontal = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = Track, modifier = Modifier.size(40.dp))
        Spacer(Modifier.height(8.dp))
        Text(text, color = TextSoft, textAlign = TextAlign.Center)
    }
}

@Composable
fun Tag(text: String, color: Color, filled: Boolean = false) {
    Box(
        Modifier.clip(RoundedCornerShape(3.dp))
            .background(if (filled) color else color.copy(alpha = .15f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) { Text(text, color = if (filled) Color.White else color, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
}

/** Badge rose façon « Conseil de classe ». */
@Composable
fun PinkBadge(text: String) {
    Box(Modifier.clip(RoundedCornerShape(2.dp)).background(Pink).padding(horizontal = 8.dp, vertical = 3.dp)) {
        Text(text, color = Color(0xFF2A1A1A), fontSize = 12.5.sp)
    }
}

@Composable
fun DifficultyDots(level: Int) {
    if (level <= 0) return
    Row(verticalAlignment = Alignment.CenterVertically) {
        repeat(3) { i ->
            Box(Modifier.padding(end = 2.dp).size(7.dp).clip(CircleShape).background(if (i < level) Orange else Track))
        }
    }
}

val DIFFICULTY = listOf("Non précisée", "Facile", "Moyen", "Difficile")

@Composable
fun TimeColumn(start: Int, end: Int) {
    Column(Modifier.width(46.dp), horizontalAlignment = Alignment.End) {
        Text(hm(start), fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextMain)
        Text(hm(end), fontSize = 12.sp, color = TextSoft)
    }
}

// ---------------------------------------------------------------- Dialogues

@Composable
fun ConfirmDialog(title: String, text: String, confirm: String = "Supprimer", onDismiss: () -> Unit, onConfirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = { onConfirm(); onDismiss() }) { Text(confirm, color = Danger) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Annuler") } },
    )
}

/** Menu ⋮ d'une ligne d'administration. */
@Composable
fun RowMenu(items: List<Pair<String, () -> Unit>>) {
    var open by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { open = true }) { Icon(Icons.Default.MoreVert, "Options", tint = TextSoft) }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            items.forEach { (label, action) ->
                DropdownMenuItem(text = { Text(label, color = if (label == "Supprimer") Danger else TextMain) }, onClick = { open = false; action() })
            }
        }
    }
}

// ---------------------------------------------------------------- Champs de formulaire

@Composable
fun FieldLabel(text: String) {
    Text(text, color = GreenDark, fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp, bottom = 4.dp))
}

@Composable
fun NpTextField(
    value: String, onValueChange: (String) -> Unit, label: String,
    modifier: Modifier = Modifier, singleLine: Boolean = true, minLines: Int = 1,
    keyboardOptions: androidx.compose.foundation.text.KeyboardOptions = androidx.compose.foundation.text.KeyboardOptions.Default,
    isError: Boolean = false, suffix: String? = null,
) {
    OutlinedTextField(
        value = value, onValueChange = onValueChange, label = { Text(label) },
        modifier = modifier.fillMaxWidth().padding(vertical = 4.dp), singleLine = singleLine, minLines = minLines,
        keyboardOptions = keyboardOptions, isError = isError,
        suffix = suffix?.let { { Text(it) } },
        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Green, focusedLabelColor = Green, cursorColor = Green),
    )
}

/** Champ de sélection (lecture seule + menu déroulant). */
@Composable
fun <T> SelectField(
    label: String, options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit,
    modifier: Modifier = Modifier, leading: (@Composable (T) -> Unit)? = null,
) {
    var open by remember { mutableStateOf(false) }
    val current = options.firstOrNull { it.first == selected }?.second ?: ""
    Box(modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        OutlinedTextField(
            value = current, onValueChange = {}, readOnly = true, label = { Text(label) },
            leadingIcon = leading?.let { l -> { l(selected) } },
            trailingIcon = { Icon(Icons.Default.ArrowDropDown, null) },
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Green, focusedLabelColor = Green),
        )
        Box(Modifier.matchParentSize().clip(RoundedCornerShape(4.dp)).clickable { open = true })
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, modifier = Modifier.heightIn(max = 360.dp)) {
            options.forEach { (value, text) ->
                DropdownMenuItem(
                    text = { Text(text) },
                    leadingIcon = leading?.let { l -> { l(value) } },
                    onClick = { onSelect(value); open = false },
                )
            }
        }
    }
}

@Composable
fun PickerButton(label: String, value: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Box(modifier.padding(vertical = 4.dp)) {
        OutlinedTextField(
            value = value, onValueChange = {}, readOnly = true, label = { Text(label) },
            trailingIcon = { Icon(icon, null, tint = Green) }, modifier = Modifier.fillMaxWidth(),
        )
        Box(Modifier.matchParentSize().clip(RoundedCornerShape(4.dp)).clickable(onClick = onClick))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateField(label: String, epochDay: Long, modifier: Modifier = Modifier, onChange: (Long) -> Unit) {
    var open by remember { mutableStateOf(false) }
    val date = LocalDate.ofEpochDay(epochDay)
    PickerButton(label, "%02d/%02d/%d".format(date.dayOfMonth, date.monthValue, date.year), Icons.Default.CalendarMonth, modifier) { open = true }
    if (open) {
        val state = rememberDatePickerState(initialSelectedDateMillis = epochDay * 86_400_000L)
        DatePickerDialog(
            onDismissRequest = { open = false },
            confirmButton = {
                TextButton(onClick = {
                    state.selectedDateMillis?.let { onChange(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate().toEpochDay()) }
                    open = false
                }) { Text("Valider") }
            },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Annuler") } },
        ) { DatePicker(state = state) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeField(label: String, minutes: Int, modifier: Modifier = Modifier, onChange: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    PickerButton(label, hm(minutes), Icons.Default.Schedule, modifier) { open = true }
    if (open) {
        val state = rememberTimePickerState(initialHour = minutes / 60, initialMinute = minutes % 60, is24Hour = true)
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text(label) },
            text = { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimePicker(state = state, colors = TimePickerDefaults.colors(selectorColor = Green, timeSelectorSelectedContainerColor = GreenLight, timeSelectorSelectedContentColor = GreenDark)) } },
            confirmButton = { TextButton(onClick = { onChange(state.hour * 60 + state.minute); open = false }) { Text("Valider") } },
            dismissButton = { TextButton(onClick = { open = false }) { Text("Annuler") } },
        )
    }
}

val SUBJECT_PALETTE = listOf(
    0xFFE5533D, 0xFFF29B30, 0xFFC0B020, 0xFF4CAF50, 0xFF1F8A4A, 0xFF00A3B4, 0xFF3F7FD6, 0xFF1A4FA0,
    0xFF8E5AC8, 0xFFE04F9B, 0xFFB71C1C, 0xFF8D6E63, 0xFF607D8B, 0xFF263238, 0xFFFF7043, 0xFF26A69A,
    0xFF7CB342, 0xFFAB47BC,
).map { it.toInt() }

@Composable
fun ColorPicker(selected: Int, onSelect: (Int) -> Unit) {
    var hex by remember(selected) { mutableStateOf("%06X".format(selected and 0xFFFFFF)) }
    Column {
        LazyVerticalGrid(
            columns = GridCells.Fixed(6), modifier = Modifier.fillMaxWidth().heightIn(max = 160.dp),
            userScrollEnabled = false, verticalArrangement = Arrangement.spacedBy(8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(SUBJECT_PALETTE) { c ->
                Box(
                    Modifier.aspectRatio(1f).clip(CircleShape).background(Color(c))
                        .border(if (c == selected) 3.dp else 0.dp, if (c == selected) TextMain else Color.Transparent, CircleShape)
                        .clickable { onSelect(c) },
                    contentAlignment = Alignment.Center,
                ) { if (c == selected) Icon(Icons.Default.Check, null, tint = Color.White) }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            ColorDot(Color(selected), 28.dp)
            Spacer(Modifier.width(10.dp))
            NpTextField(
                value = hex, label = "Code couleur (hex)",
                onValueChange = { v ->
                    hex = v.removePrefix("#").take(6).uppercase()
                    if (hex.length == 6) hex.toLongOrNull(16)?.let { onSelect((0xFF000000 or it).toInt()) }
                },
            )
        }
    }
}

@Composable
fun <T> ChipsRow(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        options.forEach { (v, label) ->
            FilterChip(
                selected = v == selected, onClick = { onSelect(v) }, label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Green, selectedLabelColor = Color.White),
            )
        }
    }
}

@Composable
fun SwitchRow(label: String, checked: Boolean, sub: String? = null, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label)
            if (sub != null) Text(sub, color = TextSoft, fontSize = 12.sp)
        }
        Switch(checked = checked, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedTrackColor = Green))
    }
}

@Composable
fun FormColumn(padding: PaddingValues, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(padding).background(Background)
            .verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp).imePadding(),
        content = content,
    )
}


@Composable
fun SaveBar(enabled: Boolean = true, onDelete: (() -> Unit)? = null, onSave: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        if (onDelete != null) {
            OutlinedButton(onClick = onDelete, modifier = Modifier.weight(1f), border = BorderStroke(1.dp, Danger)) {
                Icon(Icons.Default.Delete, null, tint = Danger); Spacer(Modifier.width(6.dp)); Text("Supprimer", color = Danger)
            }
        }
        Button(onClick = onSave, enabled = enabled, modifier = Modifier.weight(1f), colors = ButtonDefaults.buttonColors(containerColor = Green)) {
            Icon(Icons.Default.Check, null); Spacer(Modifier.width(6.dp)); Text("Enregistrer")
        }
    }
}
