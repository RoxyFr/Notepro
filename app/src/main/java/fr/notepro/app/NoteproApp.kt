package fr.notepro.app

import android.app.Application
import fr.notepro.app.data.AppDatabase
import fr.notepro.app.data.Repository

class NoteproApp : Application() {
    /** Compte actif, fixé au démarrage du processus (changer de compte redémarre l'appli). */
    val accountId: Int by lazy { fr.notepro.app.data.Accounts.active(this) }
    val repository: Repository by lazy { Repository(AppDatabase.create(this, fr.notepro.app.data.Accounts.dbName(accountId))) }
}
