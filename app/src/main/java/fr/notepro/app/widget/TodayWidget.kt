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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Widget « Cours du jour » pour l'écran d'accueil du téléphone. */
class TodayWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        val pending = goAsync()
        scope.launch {
            try { render(context, manager, ids) } finally { pending.finish() }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        // Changement de jour / d'heure : on rafraîchit
        if (intent.action in listOf(Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED)) refresh(context)
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private const val MAX_ROWS = 8

        /** Met à jour tous les widgets posés (appelé quand l'emploi du temps change). */
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, TodayWidget::class.java))
            if (ids.isEmpty()) return
            scope.launch { runCatching { render(context, manager, ids) } }
        }

        private fun hm(min: Int) = "%02dh%02d".format(min / 60, min % 60)

        private suspend fun render(context: Context, manager: AppWidgetManager, ids: IntArray) {
            val db = (context.applicationContext as NoteproApp).repository.db
            val profile = Profile.from(db.settings().list().associate { it.key to it.value })
            val courses = db.courses().list()
            val subjects = db.subjects().list().associateBy { it.id }
            val agenda = db.agenda().list()
            val today = LocalDate.now()
            val nowMin = LocalTime.now().let { it.hour * 60 + it.minute }

            fun coursesOn(d: LocalDate) = if (agenda.noClassOn(d) != null) emptyList()
                else courses.filter { it.occursOn(d, profile) }.sortedBy { it.startMin }

            // Aujourd'hui, ou le prochain jour de cours si la journée est finie / sans cours
            var day = today
            var list = coursesOn(today)
            if (list.isEmpty() || list.all { it.endMin <= nowMin }) {
                for (i in 1..14) {
                    val d = today.plusDays(i.toLong())
                    val l = coursesOn(d)
                    if (l.isNotEmpty()) { day = d; list = l; break }
                }
            }
            val fmt = DateTimeFormatter.ofPattern("EEEE d MMMM", Locale.FRENCH)
            val title = when (day) {
                today -> "Aujourd'hui"
                today.plusDays(1) -> "Demain"
                else -> day.format(fmt).replaceFirstChar { it.uppercase() }
            }
            val holiday = agenda.noClassOn(today)

            val open = PendingIntent.getActivity(context, 0, Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)

            for (id in ids) {
                val views = RemoteViews(context.packageName, R.layout.widget_today)
                views.setTextViewText(R.id.widget_title, title)
                views.setTextViewText(R.id.widget_sub, day.format(DateTimeFormatter.ofPattern("d MMM", Locale.FRENCH)))
                views.setOnClickPendingIntent(R.id.widget_root, open)
                views.removeAllViews(R.id.widget_list)
                if (list.isEmpty()) {
                    views.setViewVisibility(R.id.widget_empty, View.VISIBLE)
                    views.setTextViewText(R.id.widget_empty, holiday?.title ?: "Pas de cours")
                } else {
                    views.setViewVisibility(R.id.widget_empty, View.GONE)
                    list.take(MAX_ROWS).forEach { c ->
                        val row = RemoteViews(context.packageName, R.layout.widget_row)
                        val past = day == today && c.endMin <= nowMin
                        val s = subjects[c.subjectId]
                        row.setInt(R.id.row_bar, "setBackgroundColor", if (past) 0xFF9E9E9E.toInt() else (s?.color ?: 0xFF00584D.toInt()))
                        row.setTextViewText(R.id.row_time, hm(c.startMin) + "\n" + hm(c.endMin))
                        row.setTextViewText(R.id.row_subject, (s?.name ?: "Cours").uppercase())
                        val details = buildList {
                            if (c.room.isNotBlank()) add(c.room)
                            if (c.status != 0) add(CourseStatus.labels.getOrElse(c.status) { "" })
                        }.joinToString(" • ")
                        row.setTextViewText(R.id.row_details, details)
                        row.setViewVisibility(R.id.row_details, if (details.isBlank()) View.GONE else View.VISIBLE)
                        if (past) {
                            row.setTextColor(R.id.row_subject, 0xFF9E9E9E.toInt())
                            row.setTextColor(R.id.row_time, 0xFF9E9E9E.toInt())
                        }
                        views.addView(R.id.widget_list, row)
                    }
                    if (list.size > MAX_ROWS) {
                        val more = RemoteViews(context.packageName, R.layout.widget_more)
                        more.setTextViewText(R.id.more_text, "+ ${list.size - MAX_ROWS} cours")
                        views.addView(R.id.widget_list, more)
                    }
                }
                manager.updateAppWidget(id, views)
            }
        }
    }
}
