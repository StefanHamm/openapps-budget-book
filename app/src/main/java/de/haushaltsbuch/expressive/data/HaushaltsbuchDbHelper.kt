package de.haushaltsbuch.expressive.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.time.LocalDate

class HaushaltsbuchDbHelper(context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE accounts (
                uid TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                icon TEXT NOT NULL,
                colorArgb INTEGER NOT NULL,
                currencyCode TEXT NOT NULL,
                comment TEXT NOT NULL,
                ignoreInBalance INTEGER NOT NULL,
                includeInStats INTEGER NOT NULL DEFAULT 1,
                isArchived INTEGER NOT NULL,
                position INTEGER NOT NULL,
                balanceCents INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE categories (
                uid TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                type TEXT NOT NULL,
                icon TEXT NOT NULL,
                colorArgb INTEGER NOT NULL,
                useCount INTEGER NOT NULL,
                limitAmountCents INTEGER NOT NULL,
                position INTEGER NOT NULL,
                isArchived INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE transactions (
                uid TEXT PRIMARY KEY,
                type TEXT NOT NULL,
                amountCents INTEGER NOT NULL,
                currencyCode TEXT NOT NULL,
                date TEXT NOT NULL,
                createdAt TEXT NOT NULL,
                comment TEXT NOT NULL,
                accountUid TEXT NOT NULL,
                categoryUid TEXT
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_tx_date ON transactions(date)")
        db.execSQL("CREATE INDEX idx_tx_account ON transactions(accountUid)")
        db.execSQL("CREATE INDEX idx_tx_category ON transactions(categoryUid)")

        db.execSQL(
            """
            CREATE TABLE transfers (
                uid TEXT PRIMARY KEY,
                fromAccountUid TEXT NOT NULL,
                toAccountUid TEXT NOT NULL,
                fromAmountCents INTEGER NOT NULL,
                toAmountCents INTEGER NOT NULL,
                currencyCode TEXT NOT NULL,
                date TEXT NOT NULL,
                comment TEXT NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE recurring_payments (
                uid TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                comment TEXT NOT NULL,
                period TEXT NOT NULL,
                type TEXT NOT NULL,
                startDate TEXT NOT NULL,
                time TEXT NOT NULL,
                enabled INTEGER NOT NULL,
                amountCents INTEGER NOT NULL,
                addAutomatically INTEGER NOT NULL,
                accountUid TEXT NOT NULL,
                categoryUid TEXT,
                lastExecutedDate TEXT
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE reminders (
                uid TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                message TEXT NOT NULL,
                period TEXT NOT NULL,
                startDate TEXT NOT NULL,
                time TEXT NOT NULL,
                enabled INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TABLE settings (
                key TEXT PRIMARY KEY,
                value TEXT NOT NULL
            )
            """.trimIndent()
        )
        createRecurringTransfersTable(db)
        seedDefaultData(db)
    }

    private fun createRecurringTransfersTable(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS recurring_transfers (
                uid TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                fromAccountUid TEXT NOT NULL,
                toAccountUid TEXT NOT NULL,
                amountCents INTEGER NOT NULL,
                period TEXT NOT NULL,
                startDate TEXT NOT NULL,
                lastExecutedDate TEXT,
                enabled INTEGER NOT NULL,
                addAutomatically INTEGER NOT NULL,
                targetGoalCents INTEGER NOT NULL DEFAULT 0,
                comment TEXT NOT NULL DEFAULT ''
            )
            """.trimIndent()
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            createRecurringTransfersTable(db)
        }
        if (oldVersion < 3) {
            db.execSQL("ALTER TABLE accounts ADD COLUMN includeInStats INTEGER NOT NULL DEFAULT 1")
        }
    }

    fun seedDefaultData(db: SQLiteDatabase) {
        val defaultAccount = ContentValues().apply {
            put("uid", "main")
            put("title", "Hauptkonto")
            put("icon", "cash")
            put("colorArgb", 0xFF9EBC8EL)
            put("currencyCode", "EUR")
            put("comment", "")
            put("ignoreInBalance", 0)
            put("includeInStats", 1)
            put("isArchived", 0)
            put("position", 0)
            put("balanceCents", 0L)
        }
        db.insertWithOnConflict("accounts", null, defaultAccount, SQLiteDatabase.CONFLICT_IGNORE)

        val defaultCategories = listOf(
            Category("DefaultHealth", "Gesundheit", TransactionType.EXPENSE, "heart", 0xFFF63B35L, 0, 0, 1),
            Category("DefaultLeisure", "Freizeit", TransactionType.EXPENSE, "purse", 0xFF42BAA8L, 0, 0, 2),
            Category("DefaultHome", "Zuhause", TransactionType.EXPENSE, "home", 0xFFFB8F37L, 0, 0, 3),
            Category("DefaultCafe", "Café", TransactionType.EXPENSE, "cafe", 0xFFA883D6L, 0, 0, 4),
            Category("DefaultEducation", "Bildung", TransactionType.EXPENSE, "education", 0xFF4995E5L, 0, 0, 5),
            Category("DefaultPresents", "Geschenke", TransactionType.EXPENSE, "present", 0xFFE15195L, 0, 0, 6),
            Category("DefaultProducts", "Lebensmittel", TransactionType.EXPENSE, "products", 0xFF68B145L, 0, 0, 7),
            Category("DefaultFamily", "Familie", TransactionType.EXPENSE, "family", 0xFFF2B608L, 0, 0, 8),
            Category("DefaultSport", "Workout", TransactionType.EXPENSE, "sport", 0xFFEA6E18L, 0, 0, 9),
            Category("DefaultTransport", "Verkehrsmittel", TransactionType.EXPENSE, "transport", 0xFF2F72CFL, 0, 0, 10),
            Category("other_expense", "Andere", TransactionType.EXPENSE, "other", 0xFF898B88L, 0, 0, 11),
            Category("DefaultSalary", "Gehaltsabrechnung", TransactionType.INCOME, "prepaid", 0xFF2F72CFL, 0, 0, 1),
            Category("DefaultPresent", "Geschenk", TransactionType.INCOME, "present", 0xFFDB4487L, 0, 0, 2),
            Category("DefaultPercents", "Interessen", TransactionType.INCOME, "bank", 0xFF68B145L, 0, 0, 3),
            Category("other_income", "Andere", TransactionType.INCOME, "other", 0xFF68B145L, 0, 0, 4)
        )
        for (cat in defaultCategories) {
            val cv = ContentValues().apply {
                put("uid", cat.uid)
                put("title", cat.title)
                put("type", cat.type.dbValue)
                put("icon", cat.icon)
                put("colorArgb", cat.colorArgb)
                put("useCount", cat.useCount)
                put("limitAmountCents", cat.limitAmountCents)
                put("position", cat.position)
                put("isArchived", 0)
            }
            db.insertWithOnConflict("categories", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
        }

        val defaultReminder = ContentValues().apply {
            put("uid", "everyDayExpenses")
            put("title", "Erinnerung!")
            put("message", "Vergiss nicht, deine heutigen Ausgaben einzutragen!")
            put("period", RecurringPeriod.DAY.dbValue)
            put("startDate", LocalDate.now().toString())
            put("time", "20:00")
            put("enabled", 1)
        }
        db.insertWithOnConflict("reminders", null, defaultReminder, SQLiteDatabase.CONFLICT_IGNORE)
    }

    companion object {
        const val DB_NAME = "haushaltsbuch_expressive.db"
        const val DB_VERSION = 3

        val DEFAULT_CATEGORY_TITLES_DE: Map<String, String> = mapOf(
            "DefaultHealth" to "Gesundheit",
            "DefaultLeisure" to "Freizeit",
            "DefaultHome" to "Zuhause",
            "DefaultCafe" to "Café",
            "DefaultEducation" to "Bildung",
            "DefaultPresents" to "Geschenke",
            "DefaultProducts" to "Lebensmittel",
            "DefaultFamily" to "Familie",
            "DefaultSport" to "Workout",
            "DefaultTransport" to "Verkehrsmittel",
            "other_expense" to "Andere",
            "DefaultSalary" to "Gehaltsabrechnung",
            "DefaultPresent" to "Geschenk",
            "DefaultPercents" to "Interessen",
            "other_income" to "Andere"
        )
    }
}
