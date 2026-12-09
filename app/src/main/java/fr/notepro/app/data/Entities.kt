package fr.notepro.app.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "teachers")
data class Teacher(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
)

@Entity(
    tableName = "subjects",
    foreignKeys = [ForeignKey(
        entity = Teacher::class, parentColumns = ["id"], childColumns = ["teacherId"],
        onDelete = ForeignKey.SET_NULL,
    )],
    indices = [Index("teacherId")],
)
data class Subject(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val color: Int,
    val teacherId: Long? = null,
)

object WeekMode {
    const val ALL = 0
    const val A = 1
    const val B = 2
    const val SPECIFIC = 3
    val labels = listOf("Toutes les semaines", "Semaine A", "Semaine B", "Une semaine précise")
}

object CourseStatus {
    const val NORMAL = 0
    val labels = listOf("Normal", "Prof. absent", "Cours annulé", "Changement de salle", "Cours modifié", "Exceptionnel", "Cours déplacé")
}

@Entity(
    tableName = "courses",
    foreignKeys = [
        ForeignKey(entity = Subject::class, parentColumns = ["id"], childColumns = ["subjectId"], onDelete = ForeignKey.CASCADE),
        ForeignKey(entity = Teacher::class, parentColumns = ["id"], childColumns = ["teacherId"], onDelete = ForeignKey.SET_NULL),
    ],
    indices = [Index("subjectId"), Index("teacherId")],
)
data class Course(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val teacherId: Long? = null,
    val room: String = "",
    /** 1 = lundi … 7 = dimanche */
    val dayOfWeek: Int,
    val startMin: Int,
    val endMin: Int,
    val weekMode: Int = WeekMode.ALL,
    /** epochDay du lundi de la semaine visée (si weekMode = SPECIFIC) */
    val specificWeek: Long = 0,
    val status: Int = CourseStatus.NORMAL,
    val memo: String = "",
    /** Groupe / classe affiché entre crochets, ex. « 3B.1 » */
    @ColumnInfo(defaultValue = "''") val groupName: String = "",
    /** Étiquette libre affichée en badge (ex. « Conseil de classe ») */
    @ColumnInfo(defaultValue = "''") val tag: String = "",
)

object HomeworkKind {
    const val HOMEWORK = 0
    const val EVALUATION = 1
}

@Entity(
    tableName = "homework",
    foreignKeys = [ForeignKey(entity = Subject::class, parentColumns = ["id"], childColumns = ["subjectId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("subjectId")],
)
data class Homework(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val kind: Int = HomeworkKind.HOMEWORK,
    val title: String = "",
    val description: String,
    val givenDate: Long,
    val dueDate: Long,
    /** 0 = non précisée, 1 = facile, 2 = moyen, 3 = difficile */
    val difficulty: Int = 0,
    val durationMin: Int = 0,
    val done: Boolean = false,
)

object GradeSpecial {
    const val NORMAL = 0
    val labels = listOf("Noté", "Absent", "Dispensé", "Non noté")
    val short = listOf("", "Abs.", "Disp.", "N.Not")
}

@Entity(
    tableName = "grades",
    foreignKeys = [ForeignKey(entity = Subject::class, parentColumns = ["id"], childColumns = ["subjectId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("subjectId")],
)
data class Grade(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val title: String = "",
    val date: Long,
    val value: Double = 0.0,
    val scale: Double = 20.0,
    val coefficient: Double = 1.0,
    val classAverage: Double? = null,
    val comment: String = "",
    val period: Int = 1,
    val special: Int = GradeSpecial.NORMAL,
    /** Note la plus basse / la plus haute de la classe */
    val classMin: Double? = null,
    val classMax: Double? = null,
)

@Entity(
    tableName = "lessons",
    foreignKeys = [ForeignKey(entity = Subject::class, parentColumns = ["id"], childColumns = ["subjectId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("subjectId")],
)
data class Lesson(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectId: Long,
    val date: Long,
    val title: String,
    val content: String = "",
)

object EventType {
    const val ABSENCE = 0
    const val LATE = 1
    const val PUNISHMENT = 2
    const val OBSERVATION = 3
    const val ENCOURAGEMENT = 4
    const val DISPENSE = 5
    val labels = listOf("Absence", "Retard", "Punition", "Observation", "Encouragement", "Dispense")
}

@Entity(tableName = "school_events")
data class SchoolEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: Int,
    val date: Long,
    val startMin: Int = 8 * 60,
    val endMin: Int = 9 * 60,
    /** Durée (retards), en minutes */
    val durationMin: Int = 0,
    val reason: String = "",
    val justified: Boolean = false,
    val author: String = "",
    val comment: String = "",
    /** Fin de la période (dispenses), epochDay ; 0 = même jour */
    @ColumnInfo(defaultValue = "0") val endDate: Long = 0,
)

/** Pièce jointe d'un devoir (ownerType 0) ou d'un contenu de cours (ownerType 1) : fichier ou lien. */
@Entity(tableName = "attachments", indices = [Index("ownerType", "ownerId")])
data class Attachment(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val ownerType: Int,
    val ownerId: Long,
    val name: String,
    /** URI du fichier (content://…) ou adresse web */
    val uri: String,
    val isLink: Boolean = false,
) {
    companion object { const val HOMEWORK = 0; const val LESSON = 1 }
}

/** Document du casier numérique. */
@Entity(tableName = "documents")
data class SchoolDocument(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String = "",
    val author: String = "",
    val date: Long,
    val uri: String = "",
    val isLink: Boolean = false,
    val read: Boolean = false,
)

object MeetingStatus { val labels = listOf("Proposé", "Confirmé", "Annulé") }

/** Rencontre parents-professeurs. */
@Entity(tableName = "meetings")
data class Meeting(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val participant: String,
    val title: String = "",
    val date: Long,
    val startMin: Int,
    val durationMin: Int = 10,
    val place: String = "",
    val status: Int = 0,
    val note: String = "",
)

@Entity(tableName = "infos")
data class Info(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val author: String = "",
    val date: Long,
    val content: String = "",
    val important: Boolean = false,
    val read: Boolean = false,
)

/** Événement de l'agenda (vacances, sorties, réunions…). Dates en epochDay. */
@Entity(tableName = "agenda")
data class AgendaEvent(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val startDate: Long,
    val endDate: Long,
    val description: String = "",
    /** Vacances, jour férié… : aucun cours affiché sur ces jours */
    @ColumnInfo(defaultValue = "0") val noClass: Boolean = false,
)

/** Menu de la cantine d'un jour. Chaque champ peut contenir plusieurs plats (un par ligne). */
@Entity(tableName = "canteen")
data class CanteenMenu(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: Long,
    val starter: String = "",
    val main: String = "",
    val side: String = "",
    val dairy: String = "",
    val dessert: String = "",
)

/** Discussion de la messagerie. */
@Entity(tableName = "conversations")
data class Conversation(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    /** Interlocuteur : « M. DUPONT (Mathématiques) », « Vie scolaire »… */
    val participant: String,
    val read: Boolean = true,
)

@Entity(
    tableName = "messages",
    foreignKeys = [ForeignKey(entity = Conversation::class, parentColumns = ["id"], childColumns = ["conversationId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("conversationId")],
)
data class ChatMessage(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val conversationId: Long,
    val fromMe: Boolean,
    val text: String,
    /** Date et heure d'envoi, en millisecondes */
    val sentAt: Long,
)

object AppraisalKind {
    /** subjectId spéciaux pour les appréciations hors matière */
    const val GENERAL = 0L
    const val COUNCIL = -1L
    val mentions = listOf("", "Encouragements", "Compliments", "Félicitations", "Avertissement travail", "Avertissement comportement")
}

/** Appréciation du bulletin : d'une matière, générale (subjectId = 0) ou mention du conseil (subjectId = -1). */
@Entity(tableName = "appraisals")
data class Appraisal(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val period: Int,
    val subjectId: Long,
    val text: String,
)

@Entity(tableName = "settings")
data class Setting(
    @PrimaryKey val key: String,
    val value: String,
)
