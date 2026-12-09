package fr.notepro.app

import android.app.Application
import fr.notepro.app.data.AppDatabase
import fr.notepro.app.data.Repository

class NoteproApp : Application() {
    val repository: Repository by lazy { Repository(AppDatabase.create(this)) }
}
