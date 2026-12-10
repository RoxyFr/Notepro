package fr.notepro.app.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import fr.notepro.app.ui.theme.*

/** Bordure sarcelle des listes déroulantes / champs façon Pronote. */
val FieldBorder: Color @Composable get() = if (IsDark) Color(0xFF0B5E54) else Color(0xFF7FC4B8)
/** Fond clair des boutons bascule (« A faire », « Fait »). */
val PillOn: Color @Composable get() = if (IsDark) Color(0xFFCFF3EC) else Color(0xFFD9F1EB)

/** Zone d'outils grise sous le bandeau, avec ombre portée. */
@Composable
fun ToolArea(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth().shadow(6.dp).background(Background).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

/** Onglets à largeur égale, soulignés d'un trait épais. */
@Composable
fun UnderlineTabs(tabs: List<String>, selected: Int, onSelect: (Int) -> Unit) {
    Row(Modifier.fillMaxWidth()) {
        tabs.forEachIndexed { i, t ->
            Column(Modifier.weight(1f).clickable { onSelect(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(t, fontSize = 16.sp, color = if (i == selected) GreenDark else TextMain,
                    fontWeight = if (i == selected) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.padding(vertical = 12.dp))
                Box(Modifier.fillMaxWidth().padding(horizontal = 4.dp).height(4.dp).background(if (i == selected) GreenDark else Color.Transparent))
            }
        }
    }
}

/** Liste déroulante encadrée, texte centré et chevron à droite. */
@Composable
fun <T> DropBox(
    label: String,
    options: List<Pair<T, String>>,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    trailing: ImageVector = Icons.Default.KeyboardArrowDown,
    trailingTint: Color? = null,
) {
    var open by remember { mutableStateOf(false) }
    Box(modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().height(44.dp).clip(RoundedCornerShape(4.dp)).border(1.dp, FieldBorder, RoundedCornerShape(4.dp))
                .clickable { open = true }.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Spacer(Modifier.width(24.dp))
            Text(label, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextMain.copy(alpha = .85f), textAlign = TextAlign.Center,
                maxLines = 1, modifier = Modifier.weight(1f))
            Icon(trailing, null, tint = trailingTint ?: TextSoft, modifier = Modifier.size(24.dp))
        }
        DropdownMenu(open, { open = false }) {
            options.forEach { (v, l) -> DropdownMenuItem(text = { Text(l) }, onClick = { open = false; onSelect(v) }) }
        }
    }
}

/** Bouton bascule plein (« A faire », « Fait »). */
@Composable
fun PillToggle(text: String, icon: ImageVector, on: Boolean, onClick: () -> Unit) {
    val fg = if (on) Color(0xFF1B1B1B) else TextSoft
    Row(
        Modifier.clip(RoundedCornerShape(3.dp)).background(if (on) PillOn else Color.Transparent)
            .border(1.dp, if (on) PillOn else FieldBorder, RoundedCornerShape(3.dp))
            .clickable(onClick = onClick).padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = fg, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text, color = fg, fontSize = 15.sp)
    }
}

/** Bouton rond sombre (filtre, recherche…). */
@Composable
fun RoundAction(icon: ImageVector, desc: String, active: Boolean = true, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(if (active) Color(0xFF00584D) else Color(0xFF555555)).clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, desc, tint = if (active) Color(0xFFB8EBDD) else Color(0xFF1E1E1E), modifier = Modifier.size(24.dp)) }
}

/** Case à cocher carrée claire avec coche sombre. */
@Composable
fun NpCheck(checked: Boolean, label: String, onChange: (Boolean) -> Unit) {
    Row(Modifier.clip(RoundedCornerShape(4.dp)).clickable { onChange(!checked) }.padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(20.dp).clip(RoundedCornerShape(4.dp)).background(if (checked) PillOn else Color.Transparent)
                .border(1.5.dp, if (checked) PillOn else TextMain, RoundedCornerShape(4.dp)),
            contentAlignment = Alignment.Center,
        ) { if (checked) Icon(Icons.Default.Check, null, tint = Color(0xFF00584D), modifier = Modifier.size(16.dp)) }
        Spacer(Modifier.width(6.dp))
        Text(label, fontSize = 16.sp, color = TextMain)
    }
}

/** État vide illustré : une boîte en carton ouverte avec un stylo et un crayon. */
@Composable
fun EmptyIllustration(text: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(top = 28.dp, start = 16.dp, end = 16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextMain, textAlign = TextAlign.Center)
        Spacer(Modifier.height(14.dp))
        Canvas(Modifier.size(width = 220.dp, height = 200.dp)) { drawEmptyBox() }
    }
}

private fun DrawScope.drawEmptyBox() {
    val w = size.width; val h = size.height
    val outline = Color(0xFF5A3A00)
    val sw = w * .022f
    val stroke = Stroke(sw, cap = StrokeCap.Round, join = StrokeJoin.Round)
    fun p(x: Float, y: Float) = Offset(w * x, h * y)
    fun poly(vararg pts: Pair<Float, Float>): Path = Path().apply { moveTo(w * pts[0].first, h * pts[0].second); pts.drop(1).forEach { lineTo(w * it.first, h * it.second) }; close() }

    // Ombre
    drawOval(Color.Black.copy(alpha = .25f), topLeft = p(.12f, .90f), size = Size(w * .76f, h * .08f))
    // Crayon (vert) incliné
    rotate(8f, pivot = p(.45f, .5f)) {
        drawRect(Color(0xFF1FA06E), topLeft = p(.42f, .10f), size = Size(w * .09f, h * .52f))
        drawRect(outline, topLeft = p(.42f, .10f), size = Size(w * .09f, h * .52f), style = stroke)
        val tip = poly((.42f to .10f), (.465f to .0f), (.51f to .10f))
        drawPath(tip, Color(0xFFF4C542)); drawPath(tip, outline, style = stroke)
        drawPath(poly((.452f to .035f), (.465f to .0f), (.478f to .035f)), Color(0xFF5A3A00))
    }
    // Stylo plume (violet)
    rotate(-10f, pivot = p(.3f, .5f)) {
        drawRect(Color(0xFF8E6CD8), topLeft = p(.24f, .22f), size = Size(w * .095f, h * .45f))
        drawRect(outline, topLeft = p(.24f, .22f), size = Size(w * .095f, h * .45f), style = stroke)
        drawRoundRect(Color(0xFF2E9E78), topLeft = p(.225f, .27f), size = Size(w * .125f, h * .04f), cornerRadius = CornerRadius(8f))
        drawRoundRect(outline, topLeft = p(.225f, .27f), size = Size(w * .125f, h * .04f), cornerRadius = CornerRadius(8f), style = stroke)
        val nib = poly((.24f to .22f), (.2875f to .06f), (.335f to .22f))
        drawPath(nib, Color(0xFFE2A81B)); drawPath(nib, outline, style = stroke)
        drawCircle(outline, radius = sw * 1.1f, center = p(.2875f, .16f))
    }
    // Petite étoile verte
    val star = Path().apply {
        val cx = w * .78f; val cy = h * .16f; val r1 = w * .07f; val r2 = w * .03f
        for (i in 0 until 10) {
            val a = Math.toRadians((i * 36 - 90).toDouble())
            val r = if (i % 2 == 0) r1 else r2
            val x = cx + (r * Math.cos(a)).toFloat(); val y = cy + (r * Math.sin(a)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }
    drawPath(star, Color(0xFF1FA08C)); drawPath(star, Color(0xFF0B3D36), style = stroke)
    // Boîte : intérieur, faces, rabats
    drawPath(poly((.18f to .55f), (.5f to .47f), (.82f to .55f), (.5f to .63f)), Color(0xFF3A2500))
    val left = poly((.18f to .55f), (.5f to .63f), (.5f to .97f), (.18f to .88f))
    val right = poly((.5f to .63f), (.82f to .55f), (.82f to .88f), (.5f to .97f))
    drawPath(left, Color(0xFFE8AC00)); drawPath(right, Color(0xFFE8AC00))
    drawPath(poly((.18f to .55f), (.5f to .63f), (.5f to .68f), (.18f to .60f)), Color(0xFFCB9100))
    drawPath(left, outline, style = stroke); drawPath(right, outline, style = stroke)
    val flapL = poly((.18f to .55f), (.5f to .63f), (.42f to .73f), (.08f to .64f))
    val flapR = poly((.82f to .55f), (.5f to .63f), (.58f to .73f), (.92f to .64f))
    drawPath(flapL, Color.White); drawPath(flapL, outline, style = stroke)
    drawPath(flapR, Color.White); drawPath(flapR, outline, style = stroke)
}
