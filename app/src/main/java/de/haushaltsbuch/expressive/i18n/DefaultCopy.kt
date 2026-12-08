package de.haushaltsbuch.expressive.i18n

import android.database.sqlite.SQLiteDatabase
import java.util.Locale

/**
 * Names seeded into a new database, and the known translations of those defaults.
 * A stored title is rewritten only while it still matches one of these translations,
 * so a renamed category stays as the user left it.
 */
object DefaultCopy {
    private data class Tr(val de: String, val en: String, val fr: String) {
        fun current(): String = when (Locale.getDefault().language) {
            "en" -> en
            "fr" -> fr
            else -> de
        }

        fun known(): Set<String> = setOf(de, en, fr)
    }

    private val categories: Map<String, Tr> = mapOf(
        "DefaultHealth" to Tr("Gesundheit", "Health", "Santé"),
        "DefaultLeisure" to Tr("Freizeit", "Leisure", "Loisirs"),
        "DefaultHome" to Tr("Zuhause", "Home", "Maison"),
        "DefaultCafe" to Tr("Café", "Café", "Café"),
        "DefaultEducation" to Tr("Bildung", "Education", "Éducation"),
        "DefaultPresents" to Tr("Geschenke", "Gifts", "Cadeaux"),
        "DefaultProducts" to Tr("Lebensmittel", "Groceries", "Courses"),
        "DefaultFamily" to Tr("Familie", "Family", "Famille"),
        "DefaultSport" to Tr("Workout", "Workout", "Sport"),
        "DefaultTransport" to Tr("Verkehrsmittel", "Transport", "Transports"),
        "other_expense" to Tr("Andere", "Other", "Autre"),
        "DefaultSalary" to Tr("Gehaltsabrechnung", "Salary", "Salaire"),
        "DefaultPresent" to Tr("Geschenk", "Gift", "Cadeau"),
        "DefaultPercents" to Tr("Interessen", "Interest", "Intérêts"),
        "other_income" to Tr("Andere", "Other", "Autre")
    )

    private val mainAccount = Tr("Hauptkonto", "Main account", "Compte principal")
    private val reminderTitle = Tr("Erinnerung!", "Reminder!", "Rappel !")
    private val reminderMessage = Tr(
        "Vergiss nicht, deine heutigen Ausgaben einzutragen!",
        "Don't forget to record today's expenses!",
        "N'oublie pas de noter tes dépenses du jour !"
    )

    fun categoryTitle(uid: String): String? = categories[uid]?.current()

    fun mainAccountTitle(): String = mainAccount.current()

    fun reminderTitle(): String = reminderTitle.current()

    fun reminderMessage(): String = reminderMessage.current()

    fun apply(db: SQLiteDatabase): Boolean {
        var changed = false
        for ((uid, tr) in categories) {
            val current = read(db, "SELECT title FROM categories WHERE uid = ?", uid) ?: continue
            val next = tr.current()
            if (current != next && current in tr.known()) {
                db.execSQL("UPDATE categories SET title = ? WHERE uid = ?", arrayOf(next, uid))
                changed = true
            }
        }
        val accountTitle = read(db, "SELECT title FROM accounts WHERE uid = ?", "main")
        if (accountTitle != null && accountTitle != mainAccount.current() && accountTitle in mainAccount.known()) {
            db.execSQL(
                "UPDATE accounts SET title = ? WHERE uid = ?",
                arrayOf(mainAccount.current(), "main")
            )
            changed = true
        }
        val remTitle = read(db, "SELECT title FROM reminders WHERE uid = ?", "everyDayExpenses")
        if (remTitle != null && remTitle != reminderTitle.current() && remTitle in reminderTitle.known()) {
            db.execSQL(
                "UPDATE reminders SET title = ? WHERE uid = ?",
                arrayOf(reminderTitle.current(), "everyDayExpenses")
            )
            changed = true
        }
        val remMessage = read(db, "SELECT message FROM reminders WHERE uid = ?", "everyDayExpenses")
        if (remMessage != null && remMessage != reminderMessage.current() && remMessage in reminderMessage.known()) {
            db.execSQL(
                "UPDATE reminders SET message = ? WHERE uid = ?",
                arrayOf(reminderMessage.current(), "everyDayExpenses")
            )
            changed = true
        }
        return changed
    }

    private fun read(db: SQLiteDatabase, sql: String, uid: String): String? {
        db.rawQuery(sql, arrayOf(uid)).use { c ->
            return if (c.moveToFirst()) c.getString(0) else null
        }
    }
}
