package fr.notepro.app.notif

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import fr.notepro.app.MainActivity
import fr.notepro.app.NoteproApp
import fr.notepro.app.R
import fr.notepro.app.data.HomeworkKind
import fr.notepro.app.data.Profile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/** Notifications locales (aucune connexion) : nouvelle note, nouveau message, devoirs pour demain. */
object Notifier {
    private const val CH_GRADES = "grades"
    private const val CH_MESSAGES = "messages"
    private const val CH_HOMEWORK = "homework"
    const val REMINDER_HOUR = 18

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = context.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannels(listOf(
            NotificationChannel(CH_GRADES, "Nouvelles notes", NotificationManager.IMPORTANCE_DEFAULT),
            NotificationChannel(CH_MESSAGES, "Messagerie", NotificationManager.IMPORTANCE_HIGH),
            NotificationChannel(CH_HOMEWORK, "Travail à faire pour demain", NotificationManager.IMPORTANCE_DEFAULT),
        ))
    }

    private fun post(context: Context, channel: String, id: Int, title: String, text: String, route: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        createChannels(context)
        val open = PendingIntent.getActivity(context, id, Intent(context, MainActivity::class.java)
            .putExtra("route", route).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_notif)
            .setColor(0xFF00584D.toInt())
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(id, n) }
    }

    fun newGrade(context: Context, subject: String, value: String, title: String) =
        post(context, CH_GRADES, (System.currentTimeMillis() % 100000).toInt(), "Nouvelle note en $subject",
            listOf(value, title).filter { it.isNotBlank() }.joinToString(" • "), "grades/1")

    fun newMessage(context: Context, from: String, text: String) =
        post(context, CH_MESSAGES, 200000 + (System.currentTimeMillis() % 100000).toInt(), "Nouveau message de $from", text, "messages")

    fun homework(context: Context, lines: List<String>) = post(context, CH_HOMEWORK, 300000,
        if (lines.size == 1) "Devoir pour demain" else "${lines.size} travaux pour demain", lines.joinToString("\n"), "homework")

    /** Programme le rappel quotidien (sans permission d'alarme exacte). */
    fun scheduleReminder(context: Context) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(REMINDER_HOUR, 0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        val at = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        val pi = PendingIntent.getBroadcast(context, 1, Intent(context, ReminderReceiver::class.java).setAction(ACTION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
    }

    const val ACTION = "fr.notepro.app.REMINDER"
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        Notifier.scheduleReminder(context)
        if (intent.action != Notifier.ACTION) return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val db = (context.applicationContext as NoteproApp).repository.db
                val profile = Profile.from(db.settings().list().associate { it.key to it.value })
                if (!profile.notifHomework) return@launch
                val tomorrow = LocalDate.now().plusDays(1).toEpochDay()
                val subjects = db.subjects().list().associate { it.id to it.name }
                val due = db.homework().list().filter { it.dueDate == tomorrow && !it.done }
                if (due.isEmpty()) return@launch
                val lines = due.map { h ->
                    val s = subjects[h.subjectId] ?: "Matière"
                    if (h.kind == HomeworkKind.EVALUATION) "$s : évaluation${h.title.takeIf { it.isNotBlank() }?.let { " — $it" } ?: ""}"
                    else "$s : ${h.description.lineSequence().firstOrNull().orEmpty().take(80)}"
                }
                Notifier.homework(context, lines)
            } finally { pending.finish() }
        }
    }
}
