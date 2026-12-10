package fr.notepro.app.data

import androidx.room.withTransaction
import org.json.JSONArray
import org.json.JSONObject
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/** Paramètres de l'application (stockés dans la table settings). */
data class Profile(
    val studentName: String = "Élève",
    val className: String = "",
    val schoolName: String = "",
    val schoolYear: String = "",
    val currentPeriod: Int = 1,
    val periodCount: Int = 3,
    val periodLabel: String = "Trimestre",
    val abEnabled: Boolean = true,
    val weekARef: Long = mondayOf(LocalDate.now()).toEpochDay(),
    /** Texte du pense-bête de la page d'accueil */
    val memo: String = "",
    /** "system", "dark" ou "light" */
    val themeMode: String = "system",
    /** Incrémenté à chaque changement de photo (0 = pas de photo) */
    val photoVersion: Long = 0,
    /** "S" = Semaine S1 / S2, "AB" = Semaine A / B */
    val weekNaming: String = "S",
    /** Faux écran de connexion au lancement */
    val loginScreen: Boolean = true,
    val loginId: String = "",
    val notifGrades: Boolean = true,
    val notifHomework: Boolean = true,
    val notifMessages: Boolean = true,
) {
    fun isWeekA(date: LocalDate): Boolean {
        val weeks = ChronoUnit.WEEKS.between(LocalDate.ofEpochDay(weekARef), mondayOf(date))
        return Math.floorMod(weeks, 2L) == 0L
    }

    /** Nom court de la semaine paire/impaire : « S1 »/« S2 » ou « A »/« B ». */
    fun weekShort(a: Boolean) = if (weekNaming == "AB") (if (a) "A" else "B") else (if (a) "S1" else "S2")
    fun weekModeLabel(m: Int) = when (m) {
        WeekMode.A -> "Semaine ${weekShort(true)}"
        WeekMode.B -> "Semaine ${weekShort(false)}"
        else -> WeekMode.labels.getOrElse(m) { "" }
    }

    fun periodName(p: Int) = if (p == 0) "Année" else "$periodLabel $p"

    companion object {
        fun from(map: Map<String, String>) = Profile(
            studentName = map["studentName"] ?: "Élève",
            className = map["className"] ?: "",
            schoolName = map["schoolName"] ?: "",
            schoolYear = map["schoolYear"] ?: "",
            currentPeriod = map["currentPeriod"]?.toIntOrNull() ?: 1,
            periodCount = map["periodCount"]?.toIntOrNull() ?: 3,
            periodLabel = map["periodLabel"] ?: "Trimestre",
            abEnabled = map["abEnabled"]?.toBoolean() ?: true,
            weekARef = map["weekARef"]?.toLongOrNull() ?: mondayOf(LocalDate.now()).toEpochDay(),
            memo = map["memo"] ?: "",
            themeMode = map["themeMode"] ?: "system",
            photoVersion = map["photoVersion"]?.toLongOrNull() ?: 0,
            weekNaming = map["weekNaming"] ?: "S",
            loginScreen = map["loginScreen"]?.toBoolean() ?: true,
            loginId = map["loginId"] ?: "",
            notifGrades = map["notifGrades"]?.toBoolean() ?: true,
            notifHomework = map["notifHomework"]?.toBoolean() ?: true,
            notifMessages = map["notifMessages"]?.toBoolean() ?: true,
        )
    }

    fun toMap() = mapOf(
        "studentName" to studentName, "className" to className, "schoolName" to schoolName,
        "schoolYear" to schoolYear, "currentPeriod" to currentPeriod.toString(),
        "periodCount" to periodCount.toString(), "periodLabel" to periodLabel,
        "abEnabled" to abEnabled.toString(), "weekARef" to weekARef.toString(),
        "memo" to memo, "themeMode" to themeMode, "photoVersion" to photoVersion.toString(),
        "weekNaming" to weekNaming, "loginScreen" to loginScreen.toString(), "loginId" to loginId,
        "notifGrades" to notifGrades.toString(), "notifHomework" to notifHomework.toString(), "notifMessages" to notifMessages.toString(),
    )
}

fun mondayOf(d: LocalDate): LocalDate = d.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))

/** Le cours a-t-il lieu à cette date ? */
fun Course.occursOn(date: LocalDate, profile: Profile): Boolean {
    if (date.dayOfWeek.value != dayOfWeek) return false
    return when (weekMode) {
        WeekMode.A -> !profile.abEnabled || profile.isWeekA(date)
        WeekMode.B -> !profile.abEnabled || !profile.isWeekA(date)
        WeekMode.SPECIFIC -> mondayOf(date).toEpochDay() == specificWeek
        else -> true
    }
}

class Repository(val db: AppDatabase) {

    suspend fun saveSubject(s: Subject): Long = if (s.id == 0L) db.subjects().upsert(s) else { db.subjects().upsert(s); s.id }
    suspend fun saveTeacher(t: Teacher, subjectIds: Set<Long>?): Long = db.withTransaction {
        val id = if (t.id == 0L) db.teachers().upsert(t) else { db.teachers().upsert(t); t.id }
        if (subjectIds != null) {
            val subjects = db.subjects().list()
            subjects.filter { it.teacherId == id && it.id !in subjectIds }.forEach { db.subjects().setTeacher(it.id, null) }
            subjectIds.forEach { db.subjects().setTeacher(it, id) }
        }
        id
    }

    suspend fun clearAll() = db.withTransaction {
        db.courses().clear(); db.homework().clear(); db.grades().clear(); db.lessons().clear()
        db.subjects().clear(); db.teachers().clear(); db.events().clear(); db.infos().clear()
        db.agenda().clear()
        db.canteen().clear(); db.chat().clear(); db.conversations().clear(); db.appraisals().clear()
        db.attachments().clear(); db.documents().clear(); db.meetings().clear()
    }

    suspend fun resetAll(withDemo: Boolean, template: String? = null) {
        // On garde le modèle du compte pour « Recharger les données d'exemple »
        val tpl = template ?: db.settings().list().firstOrNull { it.key == "template" }?.value
        db.withTransaction {
            clearAll()
            db.settings().clear()
            if (withDemo) SeedData.insert(db, StudentTemplate.of(tpl))
            else db.settings().insertAll(SeedData.emptyProfile().toMap().map { Setting(it.key, it.value) })
            if (withDemo) SeedData.insertV5(db, full = true)
            db.settings().upsert(Setting("seeded", "true")); db.settings().upsert(Setting("seededV4", "true")); db.settings().upsert(Setting("seededV5", "true"))
        }
    }

    /** [template] : "empty" pour un compte vierge, une clé de modèle, ou null (démo par défaut). */
    suspend fun seedIfNeeded(template: String? = null) {
        val seeded = db.settings().list().any { it.key == "seeded" }
        if (!seeded) resetAll(withDemo = template != "empty", template = template?.takeIf { it != "empty" })
        // Mise à jour 1.7 : exemples pour la cantine et la messagerie, une seule fois
        else if (db.settings().list().none { it.key == "seededV4" } && db.canteen().list().isEmpty() && db.conversations().list().isEmpty())
            SeedData.insertExtras(db, withAppraisals = false)
        db.settings().upsert(Setting("seededV4", "true"))
        // Mise à jour 1.8 : exemples de casier et de rencontres, une seule fois
        if (db.settings().list().none { it.key == "seededV5" }) SeedData.insertV5(db, full = false)
        db.settings().upsert(Setting("seededV5", "true"))
    }

    // ---------- Sauvegarde JSON ----------

    suspend fun exportJson(): String {
        val root = JSONObject()
        root.put("app", "Notepro")
        root.put("version", 5)
        root.put("exportedAt", LocalDate.now().toString())
        root.put("teachers", JSONArray(db.teachers().list().map { JSONObject().put("id", it.id).put("name", it.name) }))
        root.put("subjects", JSONArray(db.subjects().list().map {
            JSONObject().put("id", it.id).put("name", it.name).put("color", it.color).putOpt("teacherId", it.teacherId)
        }))
        root.put("courses", JSONArray(db.courses().list().map {
            JSONObject().put("id", it.id).put("subjectId", it.subjectId).putOpt("teacherId", it.teacherId)
                .put("room", it.room).put("dayOfWeek", it.dayOfWeek).put("startMin", it.startMin).put("endMin", it.endMin)
                .put("weekMode", it.weekMode).put("specificWeek", it.specificWeek).put("status", it.status).put("memo", it.memo)
                .put("groupName", it.groupName).put("tag", it.tag)
        }))
        root.put("homework", JSONArray(db.homework().list().map {
            JSONObject().put("id", it.id).put("subjectId", it.subjectId).put("kind", it.kind).put("title", it.title)
                .put("description", it.description).put("givenDate", it.givenDate).put("dueDate", it.dueDate)
                .put("difficulty", it.difficulty).put("durationMin", it.durationMin).put("done", it.done)
        }))
        root.put("grades", JSONArray(db.grades().list().map {
            JSONObject().put("id", it.id).put("subjectId", it.subjectId).put("title", it.title).put("date", it.date)
                .put("value", it.value).put("scale", it.scale).put("coefficient", it.coefficient)
                .putOpt("classAverage", it.classAverage).put("comment", it.comment).put("period", it.period).put("special", it.special)
                .putOpt("classMin", it.classMin).putOpt("classMax", it.classMax)
        }))
        root.put("lessons", JSONArray(db.lessons().list().map {
            JSONObject().put("id", it.id).put("subjectId", it.subjectId).put("date", it.date).put("title", it.title).put("content", it.content)
        }))
        root.put("events", JSONArray(db.events().list().map {
            JSONObject().put("id", it.id).put("type", it.type).put("date", it.date).put("startMin", it.startMin)
                .put("endMin", it.endMin).put("durationMin", it.durationMin).put("reason", it.reason)
                .put("justified", it.justified).put("author", it.author).put("comment", it.comment).put("endDate", it.endDate)
        }))
        root.put("infos", JSONArray(db.infos().list().map {
            JSONObject().put("id", it.id).put("title", it.title).put("author", it.author).put("date", it.date)
                .put("content", it.content).put("important", it.important).put("read", it.read)
        }))
        root.put("agenda", JSONArray(db.agenda().list().map {
            JSONObject().put("id", it.id).put("title", it.title).put("startDate", it.startDate)
                .put("endDate", it.endDate).put("description", it.description).put("noClass", it.noClass)
        }))
        root.put("canteen", JSONArray(db.canteen().list().map {
            JSONObject().put("id", it.id).put("date", it.date).put("starter", it.starter).put("main", it.main)
                .put("side", it.side).put("dairy", it.dairy).put("dessert", it.dessert)
        }))
        root.put("conversations", JSONArray(db.conversations().list().map {
            JSONObject().put("id", it.id).put("subject", it.subject).put("participant", it.participant).put("read", it.read)
        }))
        root.put("messages", JSONArray(db.chat().list().map {
            JSONObject().put("id", it.id).put("conversationId", it.conversationId).put("fromMe", it.fromMe)
                .put("text", it.text).put("sentAt", it.sentAt)
        }))
        root.put("appraisals", JSONArray(db.appraisals().list().map {
            JSONObject().put("id", it.id).put("period", it.period).put("subjectId", it.subjectId).put("text", it.text)
        }))
        root.put("attachments", JSONArray(db.attachments().list().map {
            JSONObject().put("id", it.id).put("ownerType", it.ownerType).put("ownerId", it.ownerId).put("name", it.name).put("uri", it.uri).put("isLink", it.isLink)
        }))
        root.put("documents", JSONArray(db.documents().list().map {
            JSONObject().put("id", it.id).put("title", it.title).put("category", it.category).put("author", it.author).put("date", it.date)
                .put("uri", it.uri).put("isLink", it.isLink).put("read", it.read)
        }))
        root.put("meetings", JSONArray(db.meetings().list().map {
            JSONObject().put("id", it.id).put("participant", it.participant).put("title", it.title).put("date", it.date).put("startMin", it.startMin)
                .put("durationMin", it.durationMin).put("place", it.place).put("status", it.status).put("note", it.note)
        }))
        root.put("settings", JSONArray(db.settings().list().map { JSONObject().put("key", it.key).put("value", it.value) }))
        return root.toString(2)
    }

    /** Remplace toutes les données par celles de la sauvegarde. Lève une exception si le fichier est invalide. */
    suspend fun importJson(text: String) {
        val root = JSONObject(text)
        require(root.optString("app") == "Notepro") { "Ce fichier n'est pas une sauvegarde Notepro." }
        fun arr(name: String): List<JSONObject> = root.optJSONArray(name)?.let { a -> (0 until a.length()).map { a.getJSONObject(it) } } ?: emptyList()
        fun JSONObject.optLongOrNull(k: String): Long? = if (isNull(k) || !has(k)) null else getLong(k)
        fun JSONObject.optDoubleOrNull(k: String): Double? = if (isNull(k) || !has(k)) null else getDouble(k)

        val teachers = arr("teachers").map { Teacher(it.getLong("id"), it.getString("name")) }
        val subjects = arr("subjects").map { Subject(it.getLong("id"), it.getString("name"), it.getInt("color"), it.optLongOrNull("teacherId")) }
        val courses = arr("courses").map {
            Course(it.getLong("id"), it.getLong("subjectId"), it.optLongOrNull("teacherId"), it.optString("room"),
                it.getInt("dayOfWeek"), it.getInt("startMin"), it.getInt("endMin"), it.optInt("weekMode"),
                it.optLong("specificWeek"), it.optInt("status"), it.optString("memo"),
                groupName = it.optString("groupName"), tag = it.optString("tag"))
        }
        val homework = arr("homework").map {
            Homework(it.getLong("id"), it.getLong("subjectId"), it.optInt("kind"), it.optString("title"), it.optString("description"),
                it.getLong("givenDate"), it.getLong("dueDate"), it.optInt("difficulty"), it.optInt("durationMin"), it.optBoolean("done"))
        }
        val grades = arr("grades").map {
            Grade(it.getLong("id"), it.getLong("subjectId"), it.optString("title"), it.getLong("date"), it.optDouble("value", 0.0),
                it.optDouble("scale", 20.0), it.optDouble("coefficient", 1.0), it.optDoubleOrNull("classAverage"),
                it.optString("comment"), it.optInt("period", 1), it.optInt("special"), it.optDoubleOrNull("classMin"), it.optDoubleOrNull("classMax"))
        }
        val lessons = arr("lessons").map { Lesson(it.getLong("id"), it.getLong("subjectId"), it.getLong("date"), it.optString("title"), it.optString("content")) }
        val events = arr("events").map {
            SchoolEvent(it.getLong("id"), it.getInt("type"), it.getLong("date"), it.optInt("startMin"), it.optInt("endMin"),
                it.optInt("durationMin"), it.optString("reason"), it.optBoolean("justified"), it.optString("author"), it.optString("comment"), it.optLong("endDate"))
        }
        val infos = arr("infos").map {
            Info(it.getLong("id"), it.getString("title"), it.optString("author"), it.getLong("date"), it.optString("content"),
                it.optBoolean("important"), it.optBoolean("read"))
        }
        val agenda = arr("agenda").map {
            AgendaEvent(it.getLong("id"), it.getString("title"), it.getLong("startDate"), it.getLong("endDate"), it.optString("description"),
                noClass = it.optBoolean("noClass", it.getString("title").startsWith("Vacances")))
        }
        val settings = arr("settings").map { Setting(it.getString("key"), it.getString("value")) }
        val canteen = arr("canteen").map {
            CanteenMenu(it.getLong("id"), it.getLong("date"), it.optString("starter"), it.optString("main"),
                it.optString("side"), it.optString("dairy"), it.optString("dessert"))
        }
        val conversations = arr("conversations").map { Conversation(it.getLong("id"), it.getString("subject"), it.optString("participant"), it.optBoolean("read", true)) }
        val messages = arr("messages").map { ChatMessage(it.getLong("id"), it.getLong("conversationId"), it.optBoolean("fromMe"), it.optString("text"), it.optLong("sentAt")) }
        val attachments = arr("attachments").map { Attachment(it.getLong("id"), it.getInt("ownerType"), it.getLong("ownerId"), it.optString("name"), it.optString("uri"), it.optBoolean("isLink")) }
        val documents = arr("documents").map {
            SchoolDocument(it.getLong("id"), it.optString("title"), it.optString("category"), it.optString("author"), it.optLong("date"),
                it.optString("uri"), it.optBoolean("isLink"), it.optBoolean("read"))
        }
        val meetings = arr("meetings").map {
            Meeting(it.getLong("id"), it.optString("participant"), it.optString("title"), it.optLong("date"), it.optInt("startMin"),
                it.optInt("durationMin", 10), it.optString("place"), it.optInt("status"), it.optString("note"))
        }
        val appraisals = arr("appraisals").map { Appraisal(it.getLong("id"), it.optInt("period", 1), it.optLong("subjectId"), it.optString("text")) }

        db.withTransaction {
            clearAll(); db.settings().clear()
            db.teachers().insertAll(teachers); db.subjects().insertAll(subjects); db.courses().insertAll(courses)
            db.homework().insertAll(homework); db.grades().insertAll(grades); db.lessons().insertAll(lessons)
            db.events().insertAll(events); db.infos().insertAll(infos); db.settings().insertAll(settings)
            db.agenda().insertAll(agenda)
            db.canteen().insertAll(canteen); db.conversations().insertAll(conversations)
            db.chat().insertAll(messages); db.appraisals().insertAll(appraisals)
            db.attachments().insertAll(attachments); db.documents().insertAll(documents); db.meetings().insertAll(meetings)
            db.settings().upsert(Setting("seeded", "true")); db.settings().upsert(Setting("seededV4", "true")); db.settings().upsert(Setting("seededV5", "true"))
        }
    }
}

/** Vacances / jour sans cours couvrant cette date, s'il y en a un. */
fun List<AgendaEvent>.noClassOn(date: LocalDate): AgendaEvent? {
    val d = date.toEpochDay()
    return firstOrNull { it.noClass && d in it.startDate..it.endDate }
}
