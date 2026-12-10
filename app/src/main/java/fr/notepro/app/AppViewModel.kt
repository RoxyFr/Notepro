package fr.notepro.app

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import fr.notepro.app.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class AppViewModel(app: Application) : AndroidViewModel(app) {
    val repo = (app as NoteproApp).repository
    private val db = repo.db

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    private val _messages = MutableStateFlow<String?>(null)
    val messages: StateFlow<String?> = _messages.asStateFlow()
    fun toast(msg: String) { _messages.value = msg }
    fun consumeMessage() { _messages.value = null }

    private fun <T> kotlinx.coroutines.flow.Flow<List<T>>.state() = stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val teachers = db.teachers().all().state()
    val subjects = db.subjects().all().state()
    val courses = db.courses().all().state()
    val homework = db.homework().all().state()
    val grades = db.grades().all().state()
    val lessons = db.lessons().all().state()
    val events = db.events().all().state()
    val infos = db.infos().all().state()
    val agenda = db.agenda().all().state()
    val canteen = db.canteen().all().state()
    val conversations = db.conversations().all().state()
    val chat = db.chat().all().state()
    val appraisals = db.appraisals().all().state()
    val attachments = db.attachments().all().state()
    val documents = db.documents().all().state()
    val meetings = db.meetings().all().state()
    /** Date de la connexion précédente (menu latéral), propre à chaque compte. */
    val previousLogin: Long = run {
        val app = getApplication<NoteproApp>()
        val p = app.getSharedPreferences("accounts", android.content.Context.MODE_PRIVATE)
        val k = "lastLogin_${app.accountId}"
        val now = System.currentTimeMillis()
        val prev = p.getLong(k, now - 86_400_000L)
        p.edit().putLong(k, now).apply()
        prev
    }
    val profile: StateFlow<Profile> = db.settings().all()
        .map { list -> Profile.from(list.associate { it.key to it.value }) }
        .stateIn(viewModelScope, SharingStarted.Eagerly, Profile())

    init {
        viewModelScope.launch {
            val app = getApplication<NoteproApp>()
            repo.seedIfNeeded(fr.notepro.app.data.Accounts.takeTemplate(app, app.accountId))
            _ready.value = true
        }
        // Le nom du compte (écran de connexion) suit le profil
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(profile, _ready) { p, r -> p to r }.collect { (p, r) ->
                if (r) fr.notepro.app.data.Accounts.update(getApplication(), (getApplication<NoteproApp>()).accountId, p.studentName, p.schoolName, p.className)
            }
        }
        // Le widget « Cours du jour » suit les modifications de l'emploi du temps
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(db.courses().all(), db.subjects().all(), db.agenda().all(), db.settings().all()) { _, _, _, _ -> }
                .collect { fr.notepro.app.widget.TodayWidget.refresh(getApplication()) }
        }
        // Widgets « Travail à faire » et « Dernières notes »
        viewModelScope.launch {
            kotlinx.coroutines.flow.combine(db.homework().all(), db.grades().all(), db.subjects().all()) { _, _, _ -> }
                .collect { fr.notepro.app.widget.ListWidget.refreshAll(getApplication()) }
        }
        fr.notepro.app.notif.Notifier.scheduleReminder(getApplication())
    }

    /** Écran à ouvrir depuis une notification ou un widget. */
    val openRoute = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    private fun io(block: suspend () -> Unit) = viewModelScope.launch {
        try { block() } catch (e: Exception) { toast("Erreur : ${e.message}") }
    }

    // Matières / professeurs
    fun saveSubject(s: Subject) = io { repo.saveSubject(s) }
    fun deleteSubject(s: Subject) = io { db.subjects().delete(s) }
    fun saveTeacher(t: Teacher, subjectIds: Set<Long>?) = io { repo.saveTeacher(t, subjectIds) }
    fun deleteTeacher(t: Teacher) = io { db.teachers().delete(t) }

    // Emploi du temps
    fun saveCourse(c: Course) = io { db.courses().upsert(c) }
    fun saveCourses(list: List<Course>) = io { db.courses().insertAll(list) }
    fun deleteCourse(c: Course) = io { db.courses().delete(c) }

    // Devoirs
    fun saveHomework(h: Homework, atts: List<Attachment>? = null) = io {
        val id = if (h.id == 0L) db.homework().upsert(h) else { db.homework().upsert(h); h.id }
        if (atts != null) syncAttachments(Attachment.HOMEWORK, id, atts)
    }
    fun deleteHomework(h: Homework) = io { db.homework().delete(h); db.attachments().deleteFor(Attachment.HOMEWORK, h.id) }
    fun setHomeworkDone(id: Long, done: Boolean) = io { db.homework().setDone(id, done) }

    // Notes
    fun saveGrade(g: Grade) = io {
        db.grades().upsert(g)
        if (g.id == 0L && profile.value.notifGrades) {
            val subject = db.subjects().list().firstOrNull { it.id == g.subjectId }?.name ?: "Matière"
            val value = if (g.special == GradeSpecial.NORMAL) "${fr.notepro.app.util.num(g.value)}/${fr.notepro.app.util.num(g.scale)}"
                else GradeSpecial.labels.getOrElse(g.special) { "" }
            fr.notepro.app.notif.Notifier.newGrade(getApplication(), subject, value, g.title)
        }
    }
    fun deleteGrade(g: Grade) = io { db.grades().delete(g) }

    // Contenu des cours
    fun saveLesson(l: Lesson, atts: List<Attachment>? = null) = io {
        val id = if (l.id == 0L) db.lessons().upsert(l) else { db.lessons().upsert(l); l.id }
        if (atts != null) syncAttachments(Attachment.LESSON, id, atts)
    }

    /** Remplace les pièces jointes d'un devoir / contenu par la liste donnée. */
    private suspend fun syncAttachments(type: Int, ownerId: Long, atts: List<Attachment>) {
        db.attachments().deleteFor(type, ownerId)
        db.attachments().insertAll(atts.map { it.copy(id = 0, ownerType = type, ownerId = ownerId) })
    }
    fun deleteLesson(l: Lesson) = io { db.lessons().delete(l); db.attachments().deleteFor(Attachment.LESSON, l.id) }

    // Pièces jointes, casier numérique, rencontres
    fun saveAttachment(a: Attachment) = io { db.attachments().upsert(a) }
    fun deleteAttachment(a: Attachment) = io { db.attachments().delete(a) }
    fun saveDocument(d: SchoolDocument) = io { db.documents().upsert(d) }
    fun deleteDocument(d: SchoolDocument) = io { db.documents().delete(d) }
    fun saveMeeting(m: Meeting) = io { db.meetings().upsert(m) }
    fun deleteMeeting(m: Meeting) = io { db.meetings().delete(m) }

    // Vie scolaire
    fun saveEvent(e: SchoolEvent) = io { db.events().upsert(e) }
    fun deleteEvent(e: SchoolEvent) = io { db.events().delete(e) }

    // Informations
    fun saveInfo(i: Info) = io { db.infos().upsert(i) }
    fun deleteInfo(i: Info) = io { db.infos().delete(i) }
    fun setInfoRead(id: Long, read: Boolean) = io { db.infos().setRead(id, read) }

    // Agenda
    fun saveAgenda(a: AgendaEvent) = io { db.agenda().upsert(a) }
    fun deleteAgenda(a: AgendaEvent) = io { db.agenda().delete(a) }

    // Cantine
    fun saveCanteen(m: CanteenMenu) = io { db.canteen().upsert(m) }
    fun deleteCanteen(m: CanteenMenu) = io { db.canteen().delete(m) }

    // Messagerie
    fun saveConversation(c: Conversation, firstMessage: String? = null) = io {
        val id = if (c.id == 0L) db.conversations().upsert(c) else { db.conversations().upsert(c); c.id }
        if (!firstMessage.isNullOrBlank()) db.chat().upsert(ChatMessage(conversationId = id, fromMe = true, text = firstMessage, sentAt = System.currentTimeMillis()))
    }
    fun deleteConversation(c: Conversation) = io { db.conversations().delete(c) }
    fun sendMessage(conversationId: Long, text: String, fromMe: Boolean) = io {
        db.chat().upsert(ChatMessage(conversationId = conversationId, fromMe = fromMe, text = text, sentAt = System.currentTimeMillis()))
        // Un message reçu rend la discussion « non lue »
        if (!fromMe) {
            db.conversations().setRead(conversationId, false)
            if (profile.value.notifMessages) {
                val c = db.conversations().list().firstOrNull { it.id == conversationId }
                fr.notepro.app.notif.Notifier.newMessage(getApplication(), c?.participant ?: "Notepro", text)
            }
        }
    }
    fun deleteMessage(m: ChatMessage) = io { db.chat().delete(m) }
    fun markConversationRead(id: Long) = io { db.conversations().setRead(id, true) }

    // Bulletins
    fun saveAppraisal(period: Int, subjectId: Long, text: String) = io {
        val existing = appraisals.value.firstOrNull { it.period == period && it.subjectId == subjectId }
        when {
            text.isBlank() && existing != null -> db.appraisals().delete(existing)
            text.isNotBlank() -> db.appraisals().upsert(Appraisal(existing?.id ?: 0, period, subjectId, text.trim()))
        }
    }

    // Réglages unitaires (pense-bête, thème…)
    fun setSetting(key: String, value: String) = io { db.settings().upsert(Setting(key, value)) }

    /** Fichier de la photo de profil (conservé lors des mises à jour). */
    val photoFile get() = java.io.File(getApplication<Application>().filesDir,
        fr.notepro.app.data.Accounts.photoName(getApplication<NoteproApp>().accountId))

    // Comptes
    val accountId get() = getApplication<NoteproApp>().accountId
    fun accounts() = fr.notepro.app.data.Accounts.list(getApplication())

    /** Change de compte puis redémarre l'appli sur la base de ce compte. */
    fun switchAccount(activity: android.app.Activity, id: Int, route: String = "") {
        fr.notepro.app.data.Accounts.switchTo(activity, id, route)
        restart(activity)
    }
    fun createAccount(activity: android.app.Activity, template: String) {
        val id = fr.notepro.app.data.Accounts.create(activity, template)
        switchAccount(activity, id, if (template == "empty") "admin/profile" else "")
    }
    fun deleteAccount(id: Int) = fr.notepro.app.data.Accounts.remove(getApplication(), id)

    private fun restart(activity: android.app.Activity) {
        val intent = activity.packageManager.getLaunchIntentForPackage(activity.packageName)!!
            .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK)
        activity.startActivity(intent)
        activity.finishAffinity()
        Runtime.getRuntime().exit(0)
    }

    fun setPhoto(uri: Uri?) = io {
        withContext(Dispatchers.IO) {
            if (uri == null) photoFile.delete()
            else {
                val cr = getApplication<Application>().contentResolver
                val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
                cr.openInputStream(uri)?.use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) }
                var sample = 1
                while (bounds.outWidth / (sample * 2) >= 400 && bounds.outHeight / (sample * 2) >= 400) sample *= 2
                val bmp = cr.openInputStream(uri)?.use {
                    android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample })
                } ?: error("Image illisible")
                photoFile.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 90, it) }
            }
        }
        db.settings().upsert(Setting("photoVersion", if (uri == null) "0" else System.currentTimeMillis().toString()))
    }

    // Paramètres
    fun saveProfile(p: Profile) = io { db.settings().insertAll(p.toMap().map { Setting(it.key, it.value) }) }

    fun exportTo(uri: Uri) = io {
        val json = repo.exportJson()
        withContext(Dispatchers.IO) {
            getApplication<Application>().contentResolver.openOutputStream(uri, "wt")?.use { it.write(json.toByteArray()) }
                ?: error("Impossible d'écrire le fichier")
        }
        toast("Sauvegarde enregistrée")
    }

    /** Exporte l'emploi du temps de la semaine (lundi → samedi) en PDF A4 paysage. */
    fun exportWeekPdf(uri: Uri, monday: java.time.LocalDate) = io {
        val prof = profile.value
        val subj = subjects.value.associateBy { it.id }
        val teach = teachers.value.associateBy { it.id }
        val days = (0..5).map { monday.plusDays(it.toLong()) }
        val perDay = days.map { d -> if (agenda.value.noClassOn(d) != null) emptyList() else courses.value.filter { it.occursOn(d, prof) }.sortedBy { it.startMin } }
        val shown = if (perDay[5].isEmpty()) 5 else 6
        val all = perDay.flatten()
        val startMin = ((all.minOfOrNull { it.startMin } ?: (8 * 60)) / 60) * 60
        val endMin = (((all.maxOfOrNull { it.endMin } ?: (17 * 60)) + 59) / 60) * 60
        val doc = android.graphics.pdf.PdfDocument()
        val page = doc.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(842, 595, 1).create())
        val cv = page.canvas
        val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        val green = 0xFF018670.toInt()
        p.color = green; cv.drawRect(0f, 0f, 842f, 46f, p)
        p.color = android.graphics.Color.WHITE; p.textSize = 17f; p.isFakeBoldText = true
        cv.drawText("Emploi du temps — ${prof.studentName}", 20f, 29f, p)
        p.textSize = 11f; p.isFakeBoldText = false
        val fmt = java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy", java.util.Locale.FRENCH)
        val sub = "${prof.className} • Semaine du ${monday.format(fmt)}"
        cv.drawText(sub, 822f - p.measureText(sub), 29f, p)
        val left = 54f; val top = 74f; val right = 822f; val bottom = 580f
        val colW = (right - left) / shown
        val perMin = (bottom - top) / (endMin - startMin).coerceAtLeast(60)
        val dayFmt = java.time.format.DateTimeFormatter.ofPattern("EEEE d", java.util.Locale.FRENCH)
        p.color = 0xFF333333.toInt(); p.textSize = 11f; p.isFakeBoldText = true
        for (i in 0 until shown) {
            val t = days[i].format(dayFmt).replaceFirstChar { it.uppercase() }
            cv.drawText(t, left + i * colW + (colW - p.measureText(t)) / 2, top - 8f, p)
        }
        p.isFakeBoldText = false; p.textSize = 9f
        var m = startMin
        while (m <= endMin) {
            val y = top + (m - startMin) * perMin
            p.color = 0xFFDDDDDD.toInt(); cv.drawLine(left, y, right, y, p)
            p.color = 0xFF666666.toInt(); cv.drawText("${m / 60}h00", 14f, y + 3f, p)
            m += 60
        }
        p.color = 0xFFCCCCCC.toInt()
        for (i in 0..shown) cv.drawLine(left + i * colW, top, left + i * colW, bottom, p)
        perDay.take(shown).forEachIndexed { i, list ->
            list.forEach { c ->
                val x0 = left + i * colW + 3f; val x1 = left + (i + 1) * colW - 3f
                val y0 = top + (c.startMin - startMin) * perMin + 1f; val y1 = top + (c.endMin - startMin) * perMin - 1f
                val col = subj[c.subjectId]?.color ?: green
                p.color = (col and 0x00FFFFFF) or 0x33000000; cv.drawRect(x0, y0, x1, y1, p)
                p.color = col or 0xFF000000.toInt(); cv.drawRect(x0, y0, x0 + 4f, y1, p)
                val lines = listOfNotNull(
                    "${c.startMin / 60}h%02d - ${c.endMin / 60}h%02d".format(c.startMin % 60, c.endMin % 60),
                    (c.teacherId ?: subj[c.subjectId]?.teacherId)?.let { teach[it]?.name },
                    c.room.takeIf { it.isNotBlank() },
                    c.tag.takeIf { it.isNotBlank() } ?: c.status.takeIf { it != 0 }?.let { fr.notepro.app.data.CourseStatus.labels.getOrNull(it) },
                )
                var y = y0 + 12f
                p.color = 0xFF111111.toInt(); p.textSize = 9.5f; p.isFakeBoldText = true
                val name = (subj[c.subjectId]?.name ?: "Cours").uppercase()
                cv.save(); cv.clipRect(x0, y0, x1, y1)
                cv.drawText(name, x0 + 8f, y, p)
                p.isFakeBoldText = false; p.textSize = 8.5f; p.color = 0xFF333333.toInt()
                lines.forEach { y += 10.5f; if (y < y1 - 2f) cv.drawText(it, x0 + 8f, y, p) }
                cv.restore()
            }
        }
        doc.finishPage(page)
        withContext(Dispatchers.IO) {
            getApplication<Application>().contentResolver.openOutputStream(uri, "wt")?.use { doc.writeTo(it) }
                ?: error("Impossible d'écrire le fichier")
        }
        doc.close()
        toast("PDF enregistré")
    }

    fun importFrom(uri: Uri) = io {
        val text = withContext(Dispatchers.IO) {
            getApplication<Application>().contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() }
                ?: error("Impossible de lire le fichier")
        }
        repo.importJson(text)
        toast("Données restaurées")
    }

    fun resetAll(withDemo: Boolean) = io {
        repo.resetAll(withDemo)
        toast(if (withDemo) "Données d'exemple rechargées" else "Toutes les données ont été effacées")
    }
}
