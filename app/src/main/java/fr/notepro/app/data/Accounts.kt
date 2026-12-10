package fr.notepro.app.data

import android.content.Context

/** Un compte = une base de données séparée. Le compte 0 garde la base d'origine (notepro.db). */
data class Account(val id: Int, val name: String, val school: String, val className: String)

object Accounts {
    private const val PREFS = "accounts"
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun dbName(id: Int) = if (id == 0) "notepro.db" else "notepro_$id.db"
    fun photoName(id: Int) = if (id == 0) "photo.jpg" else "photo_$id.jpg"

    fun ids(c: Context): List<Int> =
        prefs(c).getString("ids", null)?.split(',')?.mapNotNull { it.toIntOrNull() }?.takeIf { it.isNotEmpty() } ?: listOf(0)

    fun list(c: Context): List<Account> {
        val p = prefs(c)
        return ids(c).map { Account(it, p.getString("name_$it", "") ?: "", p.getString("school_$it", "") ?: "", p.getString("class_$it", "") ?: "") }
    }

    fun active(c: Context): Int = prefs(c).getInt("active", 0).takeIf { it in ids(c) } ?: 0

    fun update(c: Context, id: Int, name: String, school: String, className: String) {
        val p = prefs(c)
        if (p.getString("name_$id", null) == name && p.getString("school_$id", null) == school && p.getString("class_$id", null) == className) return
        p.edit().putString("name_$id", name).putString("school_$id", school).putString("class_$id", className).apply()
    }

    /** Crée un compte, à remplir au prochain démarrage avec [template] ("empty" ou clé de modèle). */
    fun create(c: Context, template: String): Int {
        val ids = ids(c)
        val id = (ids.maxOrNull() ?: 0) + 1
        prefs(c).edit().putString("ids", (ids + id).joinToString(",")).putString("template_$id", template).commit()
        return id
    }

    /** Modèle à charger pour un compte neuf (lu une seule fois). */
    fun takeTemplate(c: Context, id: Int): String? {
        val p = prefs(c)
        val t = p.getString("template_$id", null) ?: return null
        p.edit().remove("template_$id").commit()
        return t
    }

    fun remove(c: Context, id: Int) {
        if (id == active(c)) return
        prefs(c).edit().putString("ids", (ids(c) - id).joinToString(","))
            .remove("name_$id").remove("school_$id").remove("class_$id").remove("template_$id").commit()
        c.applicationContext.deleteDatabase(dbName(id))
        java.io.File(c.filesDir, photoName(id)).delete()
    }

    /** Change de compte ; [route] = écran à ouvrir directement après redémarrage (sans écran de connexion). */
    fun switchTo(c: Context, id: Int, route: String = "") {
        prefs(c).edit().putInt("active", id).putString("skipLogin", route).commit()
    }

    /** Écran à ouvrir après un changement de compte (null = afficher l'écran de connexion). */
    fun takeSkipLogin(c: Context): String? {
        val p = prefs(c)
        val r = p.getString("skipLogin", null) ?: return null
        p.edit().remove("skipLogin").apply()
        return r
    }
}
