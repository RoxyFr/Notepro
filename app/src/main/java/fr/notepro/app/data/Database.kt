package fr.notepro.app.data

import android.content.Context
import androidx.room.AutoMigration
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Upsert
import kotlinx.coroutines.flow.Flow

interface BaseDao<T> {
    @Upsert suspend fun upsert(item: T): Long
    @Insert(onConflict = OnConflictStrategy.REPLACE) suspend fun insertAll(items: List<T>)
    @Delete suspend fun delete(item: T)
}

@Dao interface TeacherDao : BaseDao<Teacher> {
    @Query("SELECT * FROM teachers ORDER BY name COLLATE NOCASE") fun all(): Flow<List<Teacher>>
    @Query("SELECT * FROM teachers") suspend fun list(): List<Teacher>
    @Query("DELETE FROM teachers") suspend fun clear()
}

@Dao interface SubjectDao : BaseDao<Subject> {
    @Query("SELECT * FROM subjects ORDER BY name COLLATE NOCASE") fun all(): Flow<List<Subject>>
    @Query("SELECT * FROM subjects") suspend fun list(): List<Subject>
    @Query("UPDATE subjects SET teacherId = :teacherId WHERE id = :subjectId") suspend fun setTeacher(subjectId: Long, teacherId: Long?)
    @Query("UPDATE subjects SET teacherId = NULL WHERE teacherId = :teacherId") suspend fun detachTeacher(teacherId: Long)
    @Query("DELETE FROM subjects") suspend fun clear()
}

@Dao interface CourseDao : BaseDao<Course> {
    @Query("SELECT * FROM courses ORDER BY dayOfWeek, startMin") fun all(): Flow<List<Course>>
    @Query("SELECT * FROM courses") suspend fun list(): List<Course>
    @Query("DELETE FROM courses") suspend fun clear()
}

@Dao interface HomeworkDao : BaseDao<Homework> {
    @Query("SELECT * FROM homework ORDER BY dueDate, id") fun all(): Flow<List<Homework>>
    @Query("SELECT * FROM homework") suspend fun list(): List<Homework>
    @Query("UPDATE homework SET done = :done WHERE id = :id") suspend fun setDone(id: Long, done: Boolean)
    @Query("DELETE FROM homework") suspend fun clear()
}

@Dao interface GradeDao : BaseDao<Grade> {
    @Query("SELECT * FROM grades ORDER BY date DESC, id DESC") fun all(): Flow<List<Grade>>
    @Query("SELECT * FROM grades") suspend fun list(): List<Grade>
    @Query("DELETE FROM grades") suspend fun clear()
}

@Dao interface LessonDao : BaseDao<Lesson> {
    @Query("SELECT * FROM lessons ORDER BY date DESC, id DESC") fun all(): Flow<List<Lesson>>
    @Query("SELECT * FROM lessons") suspend fun list(): List<Lesson>
    @Query("DELETE FROM lessons") suspend fun clear()
}

@Dao interface SchoolEventDao : BaseDao<SchoolEvent> {
    @Query("SELECT * FROM school_events ORDER BY date DESC, startMin DESC") fun all(): Flow<List<SchoolEvent>>
    @Query("SELECT * FROM school_events") suspend fun list(): List<SchoolEvent>
    @Query("DELETE FROM school_events") suspend fun clear()
}

@Dao interface InfoDao : BaseDao<Info> {
    @Query("SELECT * FROM infos ORDER BY date DESC, id DESC") fun all(): Flow<List<Info>>
    @Query("SELECT * FROM infos") suspend fun list(): List<Info>
    @Query("UPDATE infos SET read = :read WHERE id = :id") suspend fun setRead(id: Long, read: Boolean)
    @Query("DELETE FROM infos") suspend fun clear()
}

@Dao interface AgendaDao : BaseDao<AgendaEvent> {
    @Query("SELECT * FROM agenda ORDER BY startDate, id") fun all(): Flow<List<AgendaEvent>>
    @Query("SELECT * FROM agenda") suspend fun list(): List<AgendaEvent>
    @Query("DELETE FROM agenda") suspend fun clear()
}

@Dao interface CanteenDao : BaseDao<CanteenMenu> {
    @Query("SELECT * FROM canteen ORDER BY date") fun all(): Flow<List<CanteenMenu>>
    @Query("SELECT * FROM canteen") suspend fun list(): List<CanteenMenu>
    @Query("DELETE FROM canteen") suspend fun clear()
}

@Dao interface ConversationDao : BaseDao<Conversation> {
    @Query("SELECT * FROM conversations ORDER BY id DESC") fun all(): Flow<List<Conversation>>
    @Query("SELECT * FROM conversations") suspend fun list(): List<Conversation>
    @Query("UPDATE conversations SET read = :read WHERE id = :id") suspend fun setRead(id: Long, read: Boolean)
    @Query("DELETE FROM conversations") suspend fun clear()
}

@Dao interface MessageDao : BaseDao<ChatMessage> {
    @Query("SELECT * FROM messages ORDER BY sentAt, id") fun all(): Flow<List<ChatMessage>>
    @Query("SELECT * FROM messages") suspend fun list(): List<ChatMessage>
    @Query("DELETE FROM messages") suspend fun clear()
}

@Dao interface AppraisalDao : BaseDao<Appraisal> {
    @Query("SELECT * FROM appraisals") fun all(): Flow<List<Appraisal>>
    @Query("SELECT * FROM appraisals") suspend fun list(): List<Appraisal>
    @Query("DELETE FROM appraisals") suspend fun clear()
}

@Dao interface AttachmentDao : BaseDao<Attachment> {
    @Query("SELECT * FROM attachments ORDER BY id") fun all(): Flow<List<Attachment>>
    @Query("SELECT * FROM attachments") suspend fun list(): List<Attachment>
    @Query("DELETE FROM attachments WHERE ownerType = :type AND ownerId = :id") suspend fun deleteFor(type: Int, id: Long)
    @Query("DELETE FROM attachments") suspend fun clear()
}

@Dao interface DocumentDao : BaseDao<SchoolDocument> {
    @Query("SELECT * FROM documents ORDER BY date DESC, id DESC") fun all(): Flow<List<SchoolDocument>>
    @Query("SELECT * FROM documents") suspend fun list(): List<SchoolDocument>
    @Query("DELETE FROM documents") suspend fun clear()
}

@Dao interface MeetingDao : BaseDao<Meeting> {
    @Query("SELECT * FROM meetings ORDER BY date, startMin") fun all(): Flow<List<Meeting>>
    @Query("SELECT * FROM meetings") suspend fun list(): List<Meeting>
    @Query("DELETE FROM meetings") suspend fun clear()
}

@Dao interface SettingDao : BaseDao<Setting> {
    @Query("SELECT * FROM settings") fun all(): Flow<List<Setting>>
    @Query("SELECT * FROM settings") suspend fun list(): List<Setting>
    @Query("DELETE FROM settings") suspend fun clear()
}

@Database(
    entities = [Teacher::class, Subject::class, Course::class, Homework::class, Grade::class,
        Lesson::class, SchoolEvent::class, Info::class, Setting::class, AgendaEvent::class,
        CanteenMenu::class, Conversation::class, ChatMessage::class, Appraisal::class,
        Attachment::class, SchoolDocument::class, Meeting::class],
    // IMPORTANT : à chaque changement de structure, incrémenter la version ET ajouter une migration,
    // pour que les mises à jour de l'application conservent toutes les données.
    version = 5,
    exportSchema = true,
    autoMigrations = [AutoMigration(from = 1, to = 2), AutoMigration(from = 3, to = 4), AutoMigration(from = 4, to = 5)],
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun teachers(): TeacherDao
    abstract fun subjects(): SubjectDao
    abstract fun courses(): CourseDao
    abstract fun homework(): HomeworkDao
    abstract fun grades(): GradeDao
    abstract fun lessons(): LessonDao
    abstract fun events(): SchoolEventDao
    abstract fun infos(): InfoDao
    abstract fun settings(): SettingDao
    abstract fun agenda(): AgendaDao
    abstract fun canteen(): CanteenDao
    abstract fun conversations(): ConversationDao
    abstract fun chat(): MessageDao
    abstract fun appraisals(): AppraisalDao
    abstract fun attachments(): AttachmentDao
    abstract fun documents(): DocumentDao
    abstract fun meetings(): MeetingDao

    companion object {
        fun create(context: Context, name: String = "notepro.db"): AppDatabase =
            Room.databaseBuilder(context, AppDatabase::class.java, name).addMigrations(MIGRATION_2_3).build()
    }
}

/** v2 → v3 : colonne « pas de cours » sur l'agenda ; les vacances déjà saisies la reçoivent. */
val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `agenda` ADD COLUMN `noClass` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("UPDATE `agenda` SET `noClass` = 1 WHERE `title` LIKE 'Vacances%'")
    }
}
