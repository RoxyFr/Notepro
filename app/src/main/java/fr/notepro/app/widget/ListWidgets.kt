package fr.notepro.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.view.View
import android.widget.RemoteViews
import fr.notepro.app.MainActivity
import fr.notepro.app.NoteproApp
import fr.notepro.app.R
import fr.notepro.app.data.*
import fr.notepro.app.util.num
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Ligne de widget : bandeau de couleur, colonne de gauche, titre, détail. */
data class WidgetRow(val color: Int, val left: String, val title: String, val details: String, val grey: Boolean = false)
data class WidgetContent(val title: String, val sub: String, val rows: List<WidgetRow>, val empty: String, val route: String)

/** Base commune des widgets en liste (même apparence que « Cours du jour »). */
abstract class ListWidget : AppWidgetProvider() {
    abstract suspend fun content(context: Context, db: AppDatabase): WidgetContent

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        scope.launch { try { render(context, manager, ids, this@ListWidget) } finally { pending.finish() } }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_DATE_CHANGED) refreshAll(context)
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private const val MAX_ROWS = 8

        fun refreshAll(context: Context) {
            refresh(context, HomeworkWidget::class.java, HomeworkWidget())
            refresh(context, GradesWidget::class.java, GradesWidget())
        }

        private fun refresh(context: Context, cls: Class<out ListWidget>, w: ListWidget) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, cls))
            if (ids.isEmpty()) return
            scope.launch { runCatching { render(context, manager, ids, w) } }
        }

        private suspend fun render(context: Context, manager: AppWidgetManager, ids: IntArray, w: ListWidget) {
            val db = (context.applicationContext as NoteproApp).repository.db
            val c = w.content(context, db)
            val open = PendingIntent.getActivity(context, c.route.hashCode(), Intent(context, MainActivity::class.java)
                .putExtra("route", c.route).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_today)
                views.setTextViewText(R.id.widget_title, c.title)
                views.setTextViewText(R.id.widget_sub, c.sub)
                views.setOnClickPendingIntent(R.id.widget_root, open)
                views.removeAllViews(R.id.widget_list)
                if (c.rows.isEmpty()) {
                    views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
                    views.setTextViewText(R.id.widget_empty, c.empty)
                } else {
                    views.setViewVisibility(R.id.widget_empty, View.GONE)
                    c.rows.take(MAX_ROWS).forEach { r ->
                        val row = RemoteViews(context.packageName, R.layout.widget_row)
                        row.setInt(R.id.row_bar, "setBackgroundColor", if (r.grey) 0xFF9E9E9E.toInt() else r.color)
                        row.setTextViewText(R.id.row_time, r.left)
                        row.setTextViewText(R.id.row_subject, r.title)
                        row.setTextViewText(R.id.row_details, r.details)
                        row.setViewVisibility(R.id.row_details, if (r.details.isBlank()) View.GONE else View.VISIBLE)
                        if (r.grey) row.setTextColor(R.id.row_subject, 0xFF9E9E9E.toInt())
                        views.addView(R.id.widget_list, row)
                    }
                    if (c.rows.size > MAX_ROWS) {
                        val more = RemoteViews(context.packageName, R.layout.widget_more)
                        more.setTextViewText(R.id.more_text, "+ ${c.rows.size - MAX_ROWS} autres")
                        views.addView(R.id.widget_list, more)
                    }
                }
                manager.updateAppWidget(id, views)
            }
        }
    }
}

/** Widget « Travail à faire » : devoirs non faits et évaluations à venir. */
class HomeworkWidget : ListWidget() {
    override suspend fun content(context: Context, db: AppDatabase): WidgetContent {
        val today = LocalDate.now()
        val subjects = db.subjects().list().associateBy { it.id }
        val list = db.homework().list()
            .filter { it.dueDate >= today.toEpochDay() && !(it.kind == HomeworkKind.HOMEWORK && it.done) }
            .sortedWith(compareBy({ it.dueDate }, { it.id }))
        val fmt = DateTimeFormatter.ofPattern("EEE d", Locale.FRENCH)
        val rows = list.map { h ->
            val d = LocalDate.ofEpochDay(h.dueDate)
            val left = when (d) { today -> "Auj."; today.plusDays(1) -> "Dem."; else -> d.format(fmt) }
            val s = subjects[h.subjectId]
            val txt = if (h.kind == HomeworkKind.EVALUATION) "Évaluation" + (h.title.takeIf { it.isNotBlank() }?.let { " : $it" } ?: "")
                else h.description.lineSequence().firstOrNull().orEmpty()
            WidgetRow(s?.color ?: 0xFF00584D.toInt(), left, (s?.name ?: "Matière").uppercase(), txt)
        }
        return WidgetContent("Travail à faire", if (list.isEmpty()) "" else "${list.size}", rows, "Rien à faire, profitez !", "homework")
    }
}

/** Widget « Dernières notes ». */
class GradesWidget : ListWidget() {
    override suspend fun content(context: Context, db: AppDatabase): WidgetContent {
        val subjects = db.subjects().list().associateBy { it.id }
        val list = db.grades().list().sortedWith(compareByDescending<Grade> { it.date }.thenByDescending { it.id })
        val fmt = DateTimeFormatter.ofPattern("d MMM", Locale.FRENCH)
        val rows = list.map { g ->
            val s = subjects[g.subjectId]
            val value = if (g.special == GradeSpecial.NORMAL) "${num(g.value)}/${num(g.scale)}" else GradeSpecial.short.getOrElse(g.special) { "" }
            val details = listOfNotNull(g.title.takeIf { it.isNotBlank() }, g.classAverage?.let { "Classe ${num(it)}" }).joinToString(" • ")
            WidgetRow(s?.color ?: 0xFF00584D.toInt(), value, (s?.name ?: "Matière").uppercase(), details,
                grey = g.special != GradeSpecial.NORMAL)
        }
        return WidgetContent("Dernières notes", "", rows, "Aucune note", "grades/1")
    }
}
