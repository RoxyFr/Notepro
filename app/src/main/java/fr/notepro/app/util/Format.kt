package fr.notepro.app.util

import fr.notepro.app.data.Grade
import fr.notepro.app.data.GradeSpecial
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FR = Locale.FRENCH
val DAY_NAMES = listOf("Lundi", "Mardi", "Mercredi", "Jeudi", "Vendredi", "Samedi", "Dimanche")
val DAY_SHORT = listOf("L", "M", "M", "J", "V", "S", "D")

private fun String.cap() = replaceFirstChar { it.titlecase(FR) }

fun LocalDate.longFr(): String = format(DateTimeFormatter.ofPattern("EEEE d MMMM", FR)).cap()
fun LocalDate.longFrYear(): String = format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", FR)).cap()
fun LocalDate.shortFr(): String = format(DateTimeFormatter.ofPattern("dd/MM", FR))
fun LocalDate.shortDayFr(): String = format(DateTimeFormatter.ofPattern("EEE d MMM", FR)).cap()
fun Long.day(): LocalDate = LocalDate.ofEpochDay(this)

/** « Pour demain », « Pour lundi 14 décembre »… */
fun dueLabel(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
    today -> "Pour aujourd'hui"
    today.plusDays(1) -> "Pour demain"
    else -> "Pour le " + date.format(DateTimeFormatter.ofPattern("EEEE d MMMM", FR))
}

fun relativeDay(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
    today -> "Aujourd'hui"
    today.plusDays(1) -> "Demain"
    today.minusDays(1) -> "Hier"
    else -> date.longFr()
}

/** « Aujourd'hui », « Hier », « Demain » ou « le 4 déc. » (style Pronote). */
fun leDay(date: LocalDate, today: LocalDate = LocalDate.now()): String = when (date) {
    today -> "Aujourd'hui"
    today.minusDays(1) -> "Hier"
    today.plusDays(1) -> "Demain"
    else -> "le " + date.format(DateTimeFormatter.ofPattern(if (date.year == today.year || date.monthValue >= 8 || today.monthValue >= 8) "d MMM" else "d MMM yyyy", FR))
}

/** « 4 déc. » */
fun dayMonth(date: LocalDate): String = date.format(DateTimeFormatter.ofPattern("d MMM", FR))

/** Note avec deux décimales : « 19,00 », « 0,50 », « Abs. »… */
fun gradeText2(g: Grade): String =
    if (g.special != GradeSpecial.NORMAL) GradeSpecial.short.getOrElse(g.special) { "" } else "%.2f".format(FR, g.value)

fun hm(min: Int): String = "%02dh%02d".format(min / 60, min % 60)

fun num(v: Double, decimals: Int = 2): String {
    val s = "%.${decimals}f".format(Locale.FRENCH, v)
    return if (s.contains(',')) s.trimEnd('0').trimEnd(',') else s
}

fun gradeText(g: Grade): String =
    if (g.special != GradeSpecial.NORMAL) GradeSpecial.short.getOrElse(g.special) { "" } else num(g.value)

fun gradeOn20(g: Grade): Double? =
    if (g.special != GradeSpecial.NORMAL || g.scale <= 0) null else g.value / g.scale * 20.0

/** Moyenne pondérée sur 20 d'une liste de notes (null si aucune note comptabilisée). */
fun average(grades: List<Grade>): Double? {
    var sum = 0.0; var coef = 0.0
    for (g in grades) {
        val v = gradeOn20(g) ?: continue
        sum += v * g.coefficient; coef += g.coefficient
    }
    return if (coef > 0) sum / coef else null
}

fun classAverage(grades: List<Grade>): Double? {
    var sum = 0.0; var coef = 0.0
    for (g in grades) {
        if (g.special != GradeSpecial.NORMAL || g.scale <= 0) continue
        val ca = g.classAverage ?: continue
        sum += ca / g.scale * 20.0 * g.coefficient; coef += g.coefficient
    }
    return if (coef > 0) sum / coef else null
}

fun parseNum(s: String): Double? = s.trim().replace(',', '.').toDoubleOrNull()
