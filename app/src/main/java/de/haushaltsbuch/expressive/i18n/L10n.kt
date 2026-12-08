package de.haushaltsbuch.expressive.i18n

import de.haushaltsbuch.expressive.data.ChartGranularity
import de.haushaltsbuch.expressive.data.MatchReason
import de.haushaltsbuch.expressive.data.PeriodFilter
import de.haushaltsbuch.expressive.data.PrivacyScope
import de.haushaltsbuch.expressive.data.RecurringPeriod
import de.haushaltsbuch.expressive.data.ThemeMode
import de.haushaltsbuch.expressive.ui.components.ChartMode
import java.util.Locale

enum class S {
    NavHome, NavAccounts, NavCharts, NavCategories, NavPlanning,
    Ok, Cancel, Save, Delete, Close, Back, Change, New, All, None, Apply,
    Color, Date, Amount, Name, Note, Today, Yesterday, TodayWithDate, YesterdayWithDate,
    TodayDot, YesterdayDot,
    Expenses, Income, ExpenseOne, IncomeOne, Account, Pot, Category, Total, Available,
    Settings, PrivacyOn, PrivacyOff, CopyAmount, Selected, Excluded, Clear, Auto, WeekAbbr,
    LanguageSection, LanguageTitle, LanguageBody, LanguageSystem,
    Appearance, DynamicColor, DynamicColorBody, ColorScheme,
    ThemeSystem, ThemeDark, ThemeLight,
    Privacy, PrivacyMode, PrivacyModeBody, ShakeToToggle, ShakeToToggleBody, WhatIsHidden,
    PrivacyMainBalance, PrivacyAllAmounts, PrivacyMainBalanceBody, PrivacyAllAmountsBody,
    BlockScreenshots, BlockScreenshotsBody,
    DataStorage, ImportBackup, ImportBackupBody, ExportJson, ExportJsonBody,
    RestoreJson, RestoreJsonBody, ExportCsv, ExportCsvBody, Recalculate, RecalculateBody,
    DeleteAllData, DeleteAllDataBody, DbStatus, AboutLine,
    DeleteAllTitle, DeleteAllBody,
    PeriodDay, PeriodWeek, PeriodMonth, PeriodYear, PeriodCustom,
    RecurringDaily, RecurringWeekly, RecurringMonthly, RecurringYearly,
    GranYear, GranMonth, GranWeek, GranDay,
    UnitYear, UnitMonth, UnitWeek, UnitDay,
    UnitsYear, UnitsMonth, UnitsWeek, UnitsDay,
    ChartGeneral, ChartExpense, ChartIncome,
    NoExpensesPeriod, NoIncomePeriod, EmptyPeriodHint, ImportMm, NewBooking,
    PreviousPeriod, NextPeriod, History, IncludingPots, BudgetPrefix,
    BookingCountOne, BookingCountOther,
    AccountsAndPots, PotInStats, ExcludedBalanceAndStats, ExcludedFromStats,
    TransferHistoryAction, TransferAction, AutoBudget, MergeHint,
    AutoBudgetsTitle, SetupAutoBudget, SetupAutoBudgetBody,
    NoTransfersYet, NewAccount, EditAccount, AccountName, OpeningBalanceField, AdjustBalanceField,
    TrackAsPot, TrackAsPotBody, IncludeInStats, IncludeInStatsBody,
    NewTransfer, TransferExplainer, FromAccount, ToAccount, AmountEuro, CommentOptional, Transfer,
    ConvertToTransfers, ConvertExplainer, ConvertCount, AccountFallback, PotFallback,
    TxHistory, SelectedCount, EndSelection, SelectAllCount, Migrate,
    SelectToRecategorize, SelectOneTypeOnly, ChangeCategory, ChangeCategoryCount,
    SearchHistory, AllFilter, TransfersFilter, OpeningOrAdjustment,
    TransferFrom, TransferTo, TransferWord, TransferNeutralBody, NotePrefix,
    DeleteWord,
    OverviewSettings, AddTransaction,
    ChartsTitle, ChooseAccount, CategoryHistory, ClearFilter,
    AveragePerUnit, Min, Max, ComparedTo, SavingsRate,
    Profit, Loss, AveragePerDay, DayProgress, DayCountOne, DayCountOther,
    AveragePerBooking, Projection, IncludingPrefix, ProjectedFromDays,
    MovedIntoPots, TakenFromPots, PotTransfersNet, TransfersCount,
    NeutralNotExpense, NeutralNotIncomeOrExpense,
    AverageOver, AvgSavingsRate, AvgIncome, AvgExpenses, AvgNet,
    HighestExpenses, BestResult, BalanceTrend,
    TopIncome, TopExpenseCategories, TapForHistory, BudgetsWithin,
    NewBadge, LimitPrefix, LargestIncome, LargestBookings, BookingFallback,
    IncomeByWeekday, ExpenseByWeekday, AvgPerWeekdayWindow, AvgPerWeekdayEntry,
    NoSpendDays, FixedVsVariable, ActiveSubOne, ActiveSubOther, FixedCosts, VariableCosts,
    PeakDay,
    CategoriesTitle, AddCategory, UsedCount, UnusedCount, MigrateBookings, Cleanup,
    Used, Unused, DeleteUnusedTitle, DeleteUnusedBody, DeleteAll,
    NewCategory, EditCategory, InUseSummary, UnusedSafe, CategoryExists,
    MonthlyBudgetOptional, CategoryInUseTitle, CategoryInUseBody,
    MigrateAndDeleteInstead, DeleteAnyway,
    MigrateTitle, MigrateSubtitle, NoUsedCategories, NoUsedCategoriesBody,
    FromCategory, ToCategory, NeedAnotherCategory, Bookings, AllCount, PickCount,
    SearchMigration, NoneVisible, NoBookingsForQuery, MoveRecurring, MoveRecurringBody,
    DeleteSourceAfter, DeleteSourceHint, MigrateAndDelete, MigrateNow,
    ChooseSource, ChooseTarget, NothingSelected, ChooseTargetCategory, NoMatchingCategories,
    AssignCategory,
    PlanningTitle, AddPayment, AddAutoBudget, AddReminder,
    Payments, Budgets, ReminderTab, MonthlyFixed, SearchPayments, BookNow,
    MonthlyPotMoves, MonthlyPotMovesBody, NoAutoBudgets, NoAutoBudgetsBody,
    NewRecurring, EditRecurring, TitleField, AmountEuroShort, AddAutomatically,
    NewReminder, EditReminder, Message, TimeField, ReminderDefaultTitle, ReminderDefaultMessage,
    ClockSuffix,
    Symbol, SuggestionPrefix, AutoWithLabel, UseResult,
    NewBookingTitle, EditAmount, EnterAmountHint, ContinueToCategory, EnterNewAmount,
    ChooseCategory, ApplyAmount, EditAmountCd, EditBooking, AmountWord,
    AddNote, SaveBooking, SaveChanges,
    DateToday, DateYesterday,
    RecurringTransferName, FromPot, ToPot, SamePotError, AmountPerTransfer,
    StartDateDue, SavingsGoalOptional, TransferAutomatically, TransferAutomaticallyBody,
    NewAutoBudget, EditAutoBudget, AutoBudgetExplainer, NextDue, TransferNow,
    SavingsGoalOf, SourceFallback, TargetFallback, AutoBudgetDefaultName,
    LegendIncome, LegendExpense, LegendProfit, LegendLoss, AverageLine,
    TxCountOne, TxCountOther,
    SavedBooking, UpdatedBooking, DeletedBooking, SavedAccount, DeletedAccount,
    TransferDone, TransferDeleted, CategoryExistsSnack, SavedCategory, DeletedCategory,
    NoUnusedCategories, DeletedUnusedOne, DeletedUnusedOther,
    MovedTo, DeletedCategoryNamed, NothingToMigrate, NoneChanged, MovedOne, MovedOther,
    SavedRecurring, BookedNamed, DeletedRecurring, SavedAutoBudgetRan, SavedAutoBudget,
    TransferredNamed, DeletedAutoBudget, SavedReminder, DeletedReminder,
    PrivacyOnShake, PrivacyOnPlain, PrivacyOffShake, PrivacyOffPlain,
    BalancesRecalculated, AllDataReset,
    ImportSuccess, ImportFailed, JsonRestored, RestoreFailed, JsonSaved, ExportFailed,
    CsvSaved, CsvFailed, ErrorOpenFile, ErrorOpenDestination, ErrorInvalidBackup, ErrorBackupDbMissing,
    AutoBudgetsRanOne, AutoBudgetsRanOther, PairsConvertedOne, PairsConvertedOther,
    TargetCategory, OpeningBalanceNote, BalanceAdjustmentNote, AutoBudgetComment, PotTransferFallback,
    CsvHeader, CsvOpening,
    ListAnd,
    SearchTransferTerms,
    MatchNote, MatchAmountTime, MatchSameAmount, MatchSimilarAmount, MatchTime, MatchWeekday, MatchHistory,
    HistoryCount, HistoryTransferCount,
    RecurringCountOne, RecurringCountOther,
    DbStatusLine, MigratedAndDeleted,
    ImportOriginalTitle, ImportOriginalBody,
    Interval,
    MoveSelectedOne, MoveSelectedOther
}

object L10n {
    private data class Tr(val de: String, val en: String, val fr: String) {
        fun current(): String = when (Locale.getDefault().language) {
            "en" -> en
            "fr" -> fr
            else -> de
        }
    }

    fun get(key: S, vararg args: Any): String {
        val template = text(key).current()
        if (args.isEmpty()) return template
        return String.format(Locale.getDefault(), template, *args)
    }

    fun qty(count: Int, one: S, other: S): String = get(if (count == 1) one else other, count)

    fun period(filter: PeriodFilter): String = when (filter) {
        PeriodFilter.DAY -> get(S.PeriodDay)
        PeriodFilter.WEEK -> get(S.PeriodWeek)
        PeriodFilter.MONTH -> get(S.PeriodMonth)
        PeriodFilter.YEAR -> get(S.PeriodYear)
        PeriodFilter.CUSTOM -> get(S.PeriodCustom)
    }

    fun recurring(period: RecurringPeriod): String = when (period) {
        RecurringPeriod.DAY -> get(S.RecurringDaily)
        RecurringPeriod.WEEK -> get(S.RecurringWeekly)
        RecurringPeriod.MONTH -> get(S.RecurringMonthly)
        RecurringPeriod.YEAR -> get(S.RecurringYearly)
    }

    fun granularity(g: ChartGranularity): String = when (g) {
        ChartGranularity.YEAR -> get(S.GranYear)
        ChartGranularity.MONTH -> get(S.GranMonth)
        ChartGranularity.WEEK -> get(S.GranWeek)
        ChartGranularity.DAY -> get(S.GranDay)
    }

    fun unitSingular(g: ChartGranularity): String = when (g) {
        ChartGranularity.YEAR -> get(S.UnitYear)
        ChartGranularity.MONTH -> get(S.UnitMonth)
        ChartGranularity.WEEK -> get(S.UnitWeek)
        ChartGranularity.DAY -> get(S.UnitDay)
    }

    fun unitPlural(g: ChartGranularity): String = when (g) {
        ChartGranularity.YEAR -> get(S.UnitsYear)
        ChartGranularity.MONTH -> get(S.UnitsMonth)
        ChartGranularity.WEEK -> get(S.UnitsWeek)
        ChartGranularity.DAY -> get(S.UnitsDay)
    }

    fun theme(mode: ThemeMode): String = when (mode) {
        ThemeMode.SYSTEM -> get(S.ThemeSystem)
        ThemeMode.DARK -> get(S.ThemeDark)
        ThemeMode.LIGHT -> get(S.ThemeLight)
    }

    fun privacy(scope: PrivacyScope): String = when (scope) {
        PrivacyScope.MAIN_BALANCE -> get(S.PrivacyMainBalance)
        PrivacyScope.ALL_AMOUNTS -> get(S.PrivacyAllAmounts)
    }

    fun chartMode(mode: ChartMode): String = when (mode) {
        ChartMode.GENERAL -> get(S.ChartGeneral)
        ChartMode.EXPENSE -> get(S.ChartExpense)
        ChartMode.INCOME -> get(S.ChartIncome)
    }

    fun matchReason(reason: MatchReason): String = when (reason) {
        MatchReason.NOTE_AND_HISTORY -> get(S.MatchNote)
        MatchReason.AMOUNT_AND_TIME -> get(S.MatchAmountTime)
        MatchReason.SAME_AMOUNT -> get(S.MatchSameAmount)
        MatchReason.SIMILAR_AMOUNT -> get(S.MatchSimilarAmount)
        MatchReason.TIME -> get(S.MatchTime)
        MatchReason.WEEKDAY -> get(S.MatchWeekday)
        MatchReason.HISTORY -> get(S.MatchHistory)
    }

    fun weekSubLabel(): String = get(S.WeekAbbr)

    fun iconLabel(key: String, forAccount: Boolean = false): String {
        if (forAccount) accountIconLabels[key]?.let { return it.current() }
        return iconLabels[key]?.current() ?: key
    }

    fun iconLabelAliases(key: String): List<String> {
        val labels = iconLabels[key]?.let { listOf(it.de, it.en, it.fr) }.orEmpty()
        val account = accountIconLabels[key]?.let { listOf(it.de, it.en, it.fr) }.orEmpty()
        return (labels + account).distinct()
    }

    fun displayComment(comment: String): String {
        exactComments[comment]?.let { return it.current() }
        for (prefix in autoBudgetPrefixes) {
            if (comment.startsWith(prefix)) {
                return get(S.AutoBudgetComment, comment.removePrefix(prefix))
            }
        }
        return comment
    }

    fun commentMatches(comment: String, query: String): Boolean {
        if (query.isBlank()) return true
        if (comment.contains(query, ignoreCase = true)) return true
        val shown = displayComment(comment)
        if (shown.contains(query, ignoreCase = true)) return true
        val known = exactComments[comment]
        return known != null && listOf(known.de, known.en, known.fr).any { it.contains(query, ignoreCase = true) }
    }

    fun transferQueryMatches(query: String): Boolean {
        if (query.isBlank()) return true
        val terms = listOf(
            "umbuchung", "überweisung", "uberweisung", "transfer", "virement",
            "transfers", "virements"
        )
        return terms.any { it.contains(query, ignoreCase = true) }
    }

    private val autoBudgetPrefixes = listOf("Auto-Budget: ", "Auto-budget: ", "Budget auto : ")

    private val exactComments = mapOf(
        "Startsaldo" to Tr("Startsaldo", "Opening balance", "Solde d'ouverture"),
        "Opening balance" to Tr("Startsaldo", "Opening balance", "Solde d'ouverture"),
        "Solde d'ouverture" to Tr("Startsaldo", "Opening balance", "Solde d'ouverture"),
        "Kontostand-Anpassung" to Tr("Kontostand-Anpassung", "Balance adjustment", "Ajustement de solde"),
        "Balance adjustment" to Tr("Kontostand-Anpassung", "Balance adjustment", "Ajustement de solde"),
        "Ajustement de solde" to Tr("Kontostand-Anpassung", "Balance adjustment", "Ajustement de solde")
    )

    private val iconLabels: Map<String, Tr> = mapOf(
        "heart" to Tr("Gesundheit", "Health", "Santé"),
        "purse" to Tr("Freizeit", "Leisure", "Loisirs"),
        "home" to Tr("Zuhause", "Home", "Maison"),
        "apartment" to Tr("Miete", "Rent", "Loyer"),
        "cafe" to Tr("Café", "Café", "Café"),
        "bakery" to Tr("Bäckerei", "Bakery", "Boulangerie"),
        "education" to Tr("Bildung", "Education", "Éducation"),
        "book" to Tr("Bücher", "Books", "Livres"),
        "present" to Tr("Geschenke", "Gifts", "Cadeaux"),
        "products" to Tr("Lebensmittel", "Groceries", "Courses"),
        "family" to Tr("Familie", "Family", "Famille"),
        "child" to Tr("Kinder", "Kids", "Enfants"),
        "sport" to Tr("Workout", "Workout", "Sport"),
        "transport" to Tr("Verkehr", "Transit", "Transports"),
        "train" to Tr("Bahn", "Train", "Train"),
        "bike" to Tr("Fahrrad", "Bike", "Vélo"),
        "car" to Tr("Auto", "Car", "Voiture"),
        "fuel" to Tr("Tanken", "Fuel", "Carburant"),
        "other" to Tr("Andere", "Other", "Autre"),
        "pot" to Tr("Kochen", "Cooking", "Cuisine"),
        "restaurant" to Tr("Restaurant", "Restaurant", "Restaurant"),
        "burger" to Tr("Fastfood", "Fast food", "Fast-food"),
        "beer" to Tr("Bar", "Bar", "Bar"),
        "clothes" to Tr("Klamotten", "Clothes", "Vêtements"),
        "shopping" to Tr("Shopping", "Shopping", "Shopping"),
        "beauty" to Tr("Pflege", "Care", "Soins"),
        "pharmacy" to Tr("Apotheke", "Pharmacy", "Pharmacie"),
        "travels" to Tr("Reisen", "Travel", "Voyages"),
        "beach" to Tr("Urlaub", "Vacation", "Vacances"),
        "hotel" to Tr("Hotel", "Hotel", "Hôtel"),
        "payment" to Tr("Service", "Service", "Service"),
        "prepaid" to Tr("Gehalt", "Salary", "Salaire"),
        "work" to Tr("Arbeit", "Work", "Travail"),
        "bank" to Tr("Bank", "Bank", "Banque"),
        "cash" to Tr("Bargeld", "Cash", "Espèces"),
        "euro" to Tr("Euro", "Euro", "Euro"),
        "credit_card" to Tr("Karte", "Card", "Carte"),
        "piggy_bank" to Tr("Sparen", "Savings", "Épargne"),
        "emergency" to Tr("Notgroschen", "Emergency fund", "Réserve"),
        "investments" to Tr("Depot", "Investments", "Placements"),
        "crypto" to Tr("Krypto", "Crypto", "Crypto"),
        "tax" to Tr("Steuern", "Taxes", "Impôts"),
        "phone" to Tr("Handy", "Phone", "Téléphone"),
        "wifi" to Tr("Internet", "Internet", "Internet"),
        "tech" to Tr("Technik", "Tech", "Tech"),
        "bolt" to Tr("Strom", "Electricity", "Électricité"),
        "water" to Tr("Wasser", "Water", "Eau"),
        "music" to Tr("Musik", "Music", "Musique"),
        "movie" to Tr("Kino", "Movies", "Cinéma"),
        "gaming" to Tr("Gaming", "Gaming", "Jeux"),
        "pets" to Tr("Haustier", "Pets", "Animaux"),
        "garden" to Tr("Garten", "Garden", "Jardin"),
        "repair" to Tr("Werkzeug", "Tools", "Outils"),
        "shield" to Tr("Versicherung", "Insurance", "Assurance"),
        "subscriptions" to Tr("Abos", "Subscriptions", "Abonnements"),
        "donation" to Tr("Spende", "Donation", "Don")
    )

    private val accountIconLabels: Map<String, Tr> = mapOf(
        "purse" to Tr("Wallet", "Wallet", "Portefeuille"),
        "home" to Tr("Haus", "Home", "Maison"),
        "present" to Tr("Topf", "Pot", "Pot"),
        "travels" to Tr("Reisen", "Travel", "Voyages")
    )

    private fun text(key: S): Tr = when (key) {
        S.NavHome -> Tr("Start", "Home", "Accueil")
        S.NavAccounts -> Tr("Konten", "Accounts", "Comptes")
        S.NavCharts -> Tr("Tabellen", "Charts", "Graphiques")
        S.NavCategories -> Tr("Kategorien", "Categories", "Catégories")
        S.NavPlanning -> Tr("Planung", "Planning", "Planning")
        S.Ok -> Tr("OK", "OK", "OK")
        S.Cancel -> Tr("Abbrechen", "Cancel", "Annuler")
        S.Save -> Tr("Speichern", "Save", "Enregistrer")
        S.Delete -> Tr("Löschen", "Delete", "Supprimer")
        S.Close -> Tr("Schließen", "Close", "Fermer")
        S.Back -> Tr("Zurück", "Back", "Retour")
        S.Change -> Tr("Ändern", "Change", "Modifier")
        S.New -> Tr("Neu", "New", "Nouveau")
        S.All -> Tr("Alle", "All", "Tous")
        S.None -> Tr("Keine", "None", "Aucun")
        S.Apply -> Tr("Übernehmen", "Apply", "Appliquer")
        S.Color -> Tr("Farbe", "Color", "Couleur")
        S.Date -> Tr("Datum", "Date", "Date")
        S.Amount -> Tr("Betrag", "Amount", "Montant")
        S.Name -> Tr("Name", "Name", "Nom")
        S.Note -> Tr("Notiz", "Note", "Note")
        S.Today -> Tr("Heute", "Today", "Aujourd'hui")
        S.Yesterday -> Tr("Gestern", "Yesterday", "Hier")
        S.TodayWithDate -> Tr("Heute, %s", "Today, %s", "Aujourd'hui, %s")
        S.YesterdayWithDate -> Tr("Gestern, %s", "Yesterday, %s", "Hier, %s")
        S.TodayDot -> Tr("Heute · %s", "Today · %s", "Aujourd'hui · %s")
        S.YesterdayDot -> Tr("Gestern · %s", "Yesterday · %s", "Hier · %s")
        S.Expenses -> Tr("Ausgaben", "Expenses", "Dépenses")
        S.Income -> Tr("Einkommen", "Income", "Revenus")
        S.ExpenseOne -> Tr("Ausgabe", "Expense", "Dépense")
        S.IncomeOne -> Tr("Einnahme", "Income", "Recette")
        S.Account -> Tr("Konto", "Account", "Compte")
        S.Pot -> Tr("Topf", "Pot", "Pot")
        S.Category -> Tr("Kategorie", "Category", "Catégorie")
        S.Total -> Tr("Gesamt", "Total", "Total")
        S.Available -> Tr("Verfügbar", "Available", "Disponible")
        S.Settings -> Tr("Einstellungen", "Settings", "Réglages")
        S.PrivacyOn -> Tr("Privatsphäre-Modus an", "Turn privacy mode on", "Activer le mode privé")
        S.PrivacyOff -> Tr("Privatsphäre-Modus aus", "Turn privacy mode off", "Désactiver le mode privé")
        S.CopyAmount -> Tr("Betrag kopieren", "Copy amount", "Copier le montant")
        S.Selected -> Tr("Ausgewählt", "Selected", "Sélectionné")
        S.Excluded -> Tr("Ausgenommen", "Excluded", "Exclu")
        S.Clear -> Tr("Leeren", "Clear", "Effacer")
        S.Auto -> Tr("Auto", "Auto", "Auto")
        S.WeekAbbr -> Tr("KW", "W", "S")
        S.LanguageSection -> Tr("Sprache", "Language", "Langue")
        S.LanguageTitle -> Tr("App-Sprache", "App language", "Langue de l'application")
        S.LanguageBody -> Tr(
            "System folgt der Telefonsprache. Deutsch, Englisch und Französisch können fest gewählt werden.",
            "System follows your phone. You can also lock the app to German, English, or French.",
            "Système suit le téléphone. Tu peux aussi fixer l'allemand, l'anglais ou le français."
        )
        S.LanguageSystem -> Tr("System", "System", "Système")
        S.Appearance -> Tr("Erscheinungsbild", "Appearance", "Apparence")
        S.DynamicColor -> Tr("Material You Dynamische Farben", "Material You dynamic colors", "Couleurs dynamiques Material You")
        S.DynamicColorBody -> Tr(
            "Farben automatisch an dein Hintergrundbild anpassen (aus = Forest-Theme)",
            "Match colors to your wallpaper (off = Forest theme)",
            "Adapter les couleurs au fond d'écran (désactivé = thème Forêt)"
        )
        S.ColorScheme -> Tr("Farbschema", "Color scheme", "Thème")
        S.ThemeSystem -> Tr("System", "System", "Système")
        S.ThemeDark -> Tr("Dunkel", "Dark", "Sombre")
        S.ThemeLight -> Tr("Hell", "Light", "Clair")
        S.Privacy -> Tr("Privatsphäre", "Privacy", "Confidentialité")
        S.PrivacyMode -> Tr("Privatsphäre-Modus", "Privacy mode", "Mode privé")
        S.PrivacyModeBody -> Tr(
            "Ersetzt sensible Zahlen durch zufällige Buchstaben im Hacker-Stil",
            "Replaces sensitive numbers with random hacker-style letters",
            "Remplace les chiffres sensibles par des lettres aléatoires style hacker"
        )
        S.ShakeToToggle -> Tr("Schütteln zum Umschalten", "Shake to toggle", "Secouer pour basculer")
        S.ShakeToToggleBody -> Tr(
            "Handy schütteln, um den Kontostand sofort zu verschleiern oder wieder anzuzeigen",
            "Shake the phone to hide or show balances immediately",
            "Secoue le téléphone pour masquer ou afficher les soldes tout de suite"
        )
        S.WhatIsHidden -> Tr("Was wird verschleiert?", "What gets hidden?", "Que faut-il masquer ?")
        S.PrivacyMainBalance -> Tr("Nur Kontostand", "Balance only", "Solde seulement")
        S.PrivacyAllAmounts -> Tr("Alle Beträge", "All amounts", "Tous les montants")
        S.PrivacyMainBalanceBody -> Tr(
            "Ersetzt den Hauptkontostand und Kontosalden; einzelne Ausgaben bleiben sichtbar.",
            "Hides the main balance and account balances; individual transactions stay visible.",
            "Masque le solde principal et les soldes des comptes ; les opérations restent visibles."
        )
        S.PrivacyAllAmountsBody -> Tr(
            "Ersetzt alle Kontostände, Buchungen, Budgets und Diagrammwerte überall in der App.",
            "Hides every balance, transaction, budget, and chart value in the app.",
            "Masque tous les soldes, opérations, budgets et valeurs des graphiques."
        )
        S.BlockScreenshots -> Tr("Screenshots & App-Vorschau sperren", "Block screenshots & app preview", "Bloquer captures et aperçu")
        S.BlockScreenshotsBody -> Tr(
            "Verhindert Screenshots und blendet Inhalte im App-Umschalter aus, solange der Privatsphäre-Modus aktiv ist",
            "Prevents screenshots and hides content in the app switcher while privacy mode is on",
            "Empêche les captures et masque le contenu dans le sélecteur d'apps tant que le mode privé est actif"
        )
        S.DataStorage -> Tr("Daten und Speicherung", "Data and storage", "Données et stockage")
        S.ImportBackup -> Tr("Backup (.mmbackup) importieren", "Import backup (.mmbackup)", "Importer une sauvegarde (.mmbackup)")
        S.ImportBackupBody -> Tr(
            "Original-Sicherheitskopie direkt aus Downloads laden",
            "Load an original backup straight from Downloads",
            "Charger une sauvegarde d'origine depuis Téléchargements"
        )
        S.ExportJson -> Tr("JSON-Sicherheitskopie erstellen", "Create JSON backup", "Créer une sauvegarde JSON")
        S.ExportJsonBody -> Tr(
            "Vollständige Kopie aller Daten als JSON speichern",
            "Save a full copy of all data as JSON",
            "Enregistrer une copie complète de toutes les données en JSON"
        )
        S.RestoreJson -> Tr("JSON-Sicherheitskopie wiederherstellen", "Restore JSON backup", "Restaurer une sauvegarde JSON")
        S.RestoreJsonBody -> Tr(
            "Gespeicherte JSON-Datei importieren",
            "Import a saved JSON file",
            "Importer un fichier JSON enregistré"
        )
        S.ExportCsv -> Tr("Buchungen als CSV exportieren", "Export transactions as CSV", "Exporter les opérations en CSV")
        S.ExportCsvBody -> Tr(
            "Excel-kompatible Tabelle (Semikolon, UTF-8)",
            "Spreadsheet file (semicolon, UTF-8)",
            "Fichier tableur (point-virgule, UTF-8)"
        )
        S.Recalculate -> Tr("Bilanz neu berechnen", "Recalculate balances", "Recalculer les soldes")
        S.RecalculateBody -> Tr(
            "Kontostände exakt aus allen Buchungen & Transfers berechnen",
            "Rebuild balances from every transaction and transfer",
            "Recalculer les soldes à partir de toutes les opérations et virements"
        )
        S.DeleteAllData -> Tr("Alle Daten löschen", "Delete all data", "Supprimer toutes les données")
        S.DeleteAllDataBody -> Tr(
            "Datenbank zurücksetzen und Standardkategorien laden",
            "Reset the database and load the default categories",
            "Réinitialiser la base et recharger les catégories par défaut"
        )
        S.DbStatus -> Tr("Datenbank-Status", "Database status", "État de la base")
        S.AboutLine -> Tr(
            "Haushaltsbuch Expressive · Material 3 Expressive",
            "Household Book Expressive · Material 3 Expressive",
            "Livre de comptes Expressive · Material 3 Expressive"
        )
        S.DeleteAllTitle -> Tr("Alle Daten löschen?", "Delete all data?", "Supprimer toutes les données ?")
        S.DeleteAllBody -> Tr(
            "Alle Konten, Buchungen und regelmäßigen Zahlungen werden unwiderruflich entfernt.",
            "All accounts, transactions, and recurring payments will be removed permanently.",
            "Tous les comptes, opérations et paiements récurrents seront supprimés définitivement."
        )
        S.PeriodDay -> Tr("Tag", "Day", "Jour")
        S.PeriodWeek -> Tr("Woche", "Week", "Semaine")
        S.PeriodMonth -> Tr("Monat", "Month", "Mois")
        S.PeriodYear -> Tr("Jahr", "Year", "Année")
        S.PeriodCustom -> Tr("Zeitraum", "Range", "Période")
        S.RecurringDaily -> Tr("Täglich", "Daily", "Quotidien")
        S.RecurringWeekly -> Tr("Wöchentlich", "Weekly", "Hebdomadaire")
        S.RecurringMonthly -> Tr("Monatlich", "Monthly", "Mensuel")
        S.RecurringYearly -> Tr("Jährlich", "Yearly", "Annuel")
        S.GranYear -> Tr("nach Jahr", "by year", "par année")
        S.GranMonth -> Tr("nach Monat", "by month", "par mois")
        S.GranWeek -> Tr("nach Woche", "by week", "par semaine")
        S.GranDay -> Tr("nach Tag", "by day", "par jour")
        S.UnitYear -> Tr("Jahr", "year", "année")
        S.UnitMonth -> Tr("Monat", "month", "mois")
        S.UnitWeek -> Tr("Woche", "week", "semaine")
        S.UnitDay -> Tr("Tag", "day", "jour")
        S.UnitsYear -> Tr("Jahre", "years", "années")
        S.UnitsMonth -> Tr("Monate", "months", "mois")
        S.UnitsWeek -> Tr("Wochen", "weeks", "semaines")
        S.UnitsDay -> Tr("Tage", "days", "jours")
        S.ChartGeneral -> Tr("Allgemein", "Overview", "Général")
        S.ChartExpense -> Tr("Ausgaben", "Expenses", "Dépenses")
        S.ChartIncome -> Tr("Einkommen", "Income", "Revenus")
        S.NoExpensesPeriod -> Tr("Keine Ausgaben in diesem Zeitraum", "No expenses in this period", "Aucune dépense sur cette période")
        S.NoIncomePeriod -> Tr("Keine Einnahmen in diesem Zeitraum", "No income in this period", "Aucun revenu sur cette période")
        S.EmptyPeriodHint -> Tr(
            "Tippe auf +, um eine Buchung hinzuzufügen, oder wechsle den Zeitraum.",
            "Tap + to add a transaction, or switch the period.",
            "Appuie sur + pour ajouter une opération, ou change de période."
        )
        S.ImportMm -> Tr(".mmbackup importieren", "Import .mmbackup", "Importer un .mmbackup")
        S.NewBooking -> Tr("Neue Buchung", "New transaction", "Nouvelle opération")
        S.PreviousPeriod -> Tr("Vorheriger Zeitraum", "Previous period", "Période précédente")
        S.NextPeriod -> Tr("Nächster Zeitraum", "Next period", "Période suivante")
        S.History -> Tr("Verlauf", "History", "Historique")
        S.IncludingPots -> Tr("Inkl. Töpfe: ", "Incl. pots: ", "Pots inclus : ")
        S.BudgetPrefix -> Tr("Budget: ", "Budget: ", "Budget : ")
        S.BookingCountOne -> Tr("%d Buchung", "%d transaction", "%d opération")
        S.BookingCountOther -> Tr("%d Buchungen", "%d transactions", "%d opérations")
        S.AccountsAndPots -> Tr("Konten & Töpfe", "Accounts & pots", "Comptes et pots")
        S.PotInStats -> Tr("Topf · in Statistiken enthalten", "Pot · included in statistics", "Pot · inclus dans les statistiques")
        S.ExcludedBalanceAndStats -> Tr(
            "Aus Saldo & Statistik ausgenommen",
            "Excluded from balance and statistics",
            "Exclu du solde et des statistiques"
        )
        S.ExcludedFromStats -> Tr("Aus Statistik ausgenommen", "Excluded from statistics", "Exclu des statistiques")
        S.TransferHistoryAction -> Tr("Verlauf", "History", "Historique")
        S.TransferAction -> Tr("Überweisen", "Transfer", "Virer")
        S.AutoBudget -> Tr("Auto-Budget", "Auto-budget", "Budget auto")
        S.MergeHint -> Tr(
            "Aus-/Einbuchungen als echte Umbuchungen zusammenführen, damit deine Statistik stimmt.",
            "Merge paired outflows and inflows into real transfers so your statistics stay accurate.",
            "Fusionne les sorties et entrées jumelées en vrais virements pour des statistiques justes."
        )
        S.AutoBudgetsTitle -> Tr("Auto-Budgets (Topf → Topf)", "Auto-budgets (pot → pot)", "Budgets auto (pot → pot)")
        S.SetupAutoBudget -> Tr("Automatisches Topf-Budget einrichten", "Set up an automatic pot budget", "Configurer un budget de pot automatique")
        S.SetupAutoBudgetBody -> Tr(
            "Verschiebe z.B. jeden Monat automatisch 250 € vom Hauptkonto in deinen Urlaubstopf.",
            "For example, move €250 from your main account into a vacation pot every month.",
            "Par exemple, verse 250 € chaque mois du compte principal vers ton pot vacances."
        )
        S.NoTransfersYet -> Tr(
            "Noch keine Überweisungen zwischen Konten vorhanden.",
            "No transfers between accounts yet.",
            "Aucun virement entre comptes pour l'instant."
        )
        S.NewAccount -> Tr("Neues Konto", "New account", "Nouveau compte")
        S.EditAccount -> Tr("Konto bearbeiten", "Edit account", "Modifier le compte")
        S.AccountName -> Tr("Kontoname", "Account name", "Nom du compte")
        S.OpeningBalanceField -> Tr("Startsaldo (€)", "Opening balance (€)", "Solde d'ouverture (€)")
        S.AdjustBalanceField -> Tr("Kontostand anpassen (€)", "Adjust balance (€)", "Ajuster le solde (€)")
        S.TrackAsPot -> Tr("Als Topf / Sparziel führen", "Track as a pot / savings goal", "Suivre comme pot / objectif")
        S.TrackAsPotBody -> Tr(
            "Separat vom verfügbaren Hauptsaldo anzeigen (z. B. Urlaubstopf)",
            "Show separately from the available balance (for example a vacation pot)",
            "Afficher à part du solde disponible (par exemple un pot vacances)"
        )
        S.IncludeInStats -> Tr("In Statistiken einbeziehen", "Include in statistics", "Inclure dans les statistiques")
        S.IncludeInStatsBody -> Tr(
            "Echte Ausgaben & Einnahmen zählen in Gesamt-Diagrammen mit; Umbuchungen bleiben neutral",
            "Real expenses and income count in overall charts; transfers stay neutral",
            "Les vraies dépenses et recettes comptent dans les graphiques ; les virements restent neutres"
        )
        S.NewTransfer -> Tr("Neue Überweisung", "New transfer", "Nouveau virement")
        S.TransferExplainer -> Tr(
            "Verschiebt Geld zwischen Konten oder Töpfen, ohne Ausgaben- oder Einkommensstatistiken zu verfälschen.",
            "Moves money between accounts or pots without distorting expense or income statistics.",
            "Déplace de l'argent entre comptes ou pots sans fausser les statistiques de dépenses ou de revenus."
        )
        S.FromAccount -> Tr("Von Konto", "From account", "Depuis le compte")
        S.ToAccount -> Tr("Auf Konto", "To account", "Vers le compte")
        S.AmountEuro -> Tr("Betrag (€)", "Amount (€)", "Montant (€)")
        S.CommentOptional -> Tr("Kommentar (optional)", "Comment (optional)", "Commentaire (facultatif)")
        S.Transfer -> Tr("Überweisen", "Transfer", "Virer")
        S.ConvertToTransfers -> Tr("In Umbuchungen umwandeln", "Convert to transfers", "Convertir en virements")
        S.ConvertExplainer -> Tr(
            "Diese Aus- und Einbuchungen haben denselben Betrag am selben Tag zwischen zwei Konten. Nach der Umwandlung bleiben alle Kontostände exakt gleich – nur doppelte Ausgaben und Schein-Einnahmen verschwinden aus den Statistiken.",
            "These outflows and inflows share the same amount on the same day between two accounts. After conversion, balances stay exactly the same — only duplicate expenses and fake income leave the statistics.",
            "Ces sorties et entrées ont le même montant le même jour entre deux comptes. Après conversion, les soldes restent identiques — seules les dépenses en double et les fausses recettes disparaissent des statistiques."
        )
        S.ConvertCount -> Tr("Umwandeln (%d)", "Convert (%d)", "Convertir (%d)")
        S.AccountFallback -> Tr("Konto", "Account", "Compte")
        S.PotFallback -> Tr("Topf", "Pot", "Pot")
        S.TxHistory -> Tr("Transaktionsverlauf", "Transaction history", "Historique")
        S.SelectedCount -> Tr("%d ausgewählt", "%d selected", "%d sélectionné(s)")
        S.EndSelection -> Tr("Auswahl beenden", "End selection", "Terminer la sélection")
        S.SelectAllCount -> Tr("Alle (%d)", "All (%d)", "Tous (%d)")
        S.Migrate -> Tr("Migrieren", "Migrate", "Migrer")
        S.SelectToRecategorize -> Tr(
            "Tippe Buchungen an, um ihre Kategorie gemeinsam zu ändern",
            "Tap transactions to change their category together",
            "Appuie sur des opérations pour changer leur catégorie ensemble"
        )
        S.SelectOneTypeOnly -> Tr(
            "Bitte nur Ausgaben oder nur Einkommen gleichzeitig auswählen",
            "Select only expenses or only income at a time",
            "Sélectionne uniquement des dépenses ou uniquement des revenus"
        )
        S.ChangeCategory -> Tr("Kategorie ändern", "Change category", "Changer la catégorie")
        S.ChangeCategoryCount -> Tr("Kategorie ändern (%d)", "Change category (%d)", "Changer la catégorie (%d)")
        S.SearchHistory -> Tr("Kategorie, Konto, Notiz suchen...", "Search category, account, note...", "Chercher catégorie, compte, note...")
        S.AllFilter -> Tr("Alle", "All", "Tous")
        S.TransfersFilter -> Tr("Umbuchungen", "Transfers", "Virements")
        S.OpeningOrAdjustment -> Tr("Startsaldo / Anpassung", "Opening balance / adjustment", "Solde d'ouverture / ajustement")
        S.TransferFrom -> Tr("Umbuchung von %s", "Transfer from %s", "Virement depuis %s")
        S.TransferTo -> Tr("Umbuchung an %s", "Transfer to %s", "Virement vers %s")
        S.TransferWord -> Tr("Umbuchung", "Transfer", "Virement")
        S.TransferNeutralBody -> Tr(
            "Interne Umbuchungen sind neutral und beeinflussen weder Einkommen noch Ausgaben.",
            "Internal transfers are neutral and affect neither income nor expenses.",
            "Les virements internes sont neutres et n'affectent ni les revenus ni les dépenses."
        )
        S.NotePrefix -> Tr("Notiz: %s", "Note: %s", "Note : %s")
        S.DeleteWord -> Tr("Löschen", "Delete", "Supprimer")
        S.OverviewSettings -> Tr("Einstellungen", "Settings", "Réglages")
        S.AddTransaction -> Tr("Neue Buchung", "New transaction", "Nouvelle opération")
        S.ChartsTitle -> Tr("Tabellen", "Charts", "Graphiques")
        S.ChooseAccount -> Tr("Konto wählen", "Choose account", "Choisir un compte")
        S.CategoryHistory -> Tr("Kategorie-Verlauf", "Category history", "Historique de catégorie")
        S.ClearFilter -> Tr("Filter aufheben", "Clear filter", "Retirer le filtre")
        S.AveragePerUnit -> Tr("Ø / %s", "Avg / %s", "Moy. / %s")
        S.Min -> Tr("Min", "Min", "Min")
        S.Max -> Tr("Max", "Max", "Max")
        S.ComparedTo -> Tr("Vergleich zu %s", "Compared with %s", "Par rapport à %s")
        S.SavingsRate -> Tr("Sparquote %d %%", "Savings rate %d%%", "Taux d'épargne %d %%")
        S.Profit -> Tr("Gewinn", "Profit", "Gain")
        S.Loss -> Tr("Verlust", "Loss", "Perte")
        S.AveragePerDay -> Tr("Ø pro Tag", "Avg per day", "Moy. par jour")
        S.DayProgress -> Tr("Tag %1\$d/%2\$d", "Day %1\$d/%2\$d", "Jour %1\$d/%2\$d")
        S.DayCountOne -> Tr("%d Tag", "%d day", "%d jour")
        S.DayCountOther -> Tr("%d Tage", "%d days", "%d jours")
        S.AveragePerBooking -> Tr("Ø pro Buchung", "Avg per transaction", "Moy. par opération")
        S.Projection -> Tr("Hochrechnung (%s)", "Projection (%s)", "Projection (%s)")
        S.IncludingPrefix -> Tr("inkl. ", "incl. ", "dont ")
        S.ProjectedFromDays -> Tr(
            "Hochgerechnet aus %1\$d von %2\$d Tagen",
            "Projected from %1\$d of %2\$d days",
            "Projeté à partir de %1\$d jours sur %2\$d"
        )
        S.MovedIntoPots -> Tr("In Töpfe verschoben", "Moved into pots", "Versé dans des pots")
        S.TakenFromPots -> Tr("Aus Töpfen entnommen", "Taken from pots", "Retiré des pots")
        S.PotTransfersNet -> Tr("Topf-Umbuchungen (Netto)", "Pot transfers (net)", "Virements de pots (net)")
        S.TransfersCount -> Tr("Umbuchungen (%d)", "Transfers (%d)", "Virements (%d)")
        S.NeutralNotExpense -> Tr("Neutral · zählt nicht als Ausgabe", "Neutral · not counted as an expense", "Neutre · ne compte pas comme dépense")
        S.NeutralNotIncomeOrExpense -> Tr(
            "Neutral · keine Einnahme oder Ausgabe",
            "Neutral · neither income nor expense",
            "Neutre · ni revenu ni dépense"
        )
        S.AverageOver -> Tr("Ø über %1\$d %2\$s", "Avg over %1\$d %2\$s", "Moy. sur %1\$d %2\$s")
        S.AvgSavingsRate -> Tr("Ø Sparquote %d %%", "Avg savings rate %d%%", "Taux d'épargne moy. %d %%")
        S.AvgIncome -> Tr("Ø Einkommen", "Avg income", "Revenu moy.")
        S.AvgExpenses -> Tr("Ø Ausgaben", "Avg expenses", "Dépenses moy.")
        S.AvgNet -> Tr("Ø Netto", "Avg net", "Net moy.")
        S.HighestExpenses -> Tr("Höchste Ausgaben", "Highest expenses", "Dépenses les plus hautes")
        S.BestResult -> Tr("Bestes Ergebnis", "Best result", "Meilleur résultat")
        S.BalanceTrend -> Tr("Vermögensverlauf", "Balance trend", "Évolution du patrimoine")
        S.TopIncome -> Tr("Top Einnahmen", "Top income", "Principaux revenus")
        S.TopExpenseCategories -> Tr("Top Ausgaben-Kategorien", "Top expense categories", "Principales catégories de dépenses")
        S.TapForHistory -> Tr("Tippen für Verlauf", "Tap for history", "Appuyer pour l'historique")
        S.BudgetsWithin -> Tr(
            "Budgets: %1\$d/%2\$d im Rahmen",
            "Budgets: %1\$d/%2\$d within limit",
            "Budgets : %1\$d/%2\$d dans la limite"
        )
        S.NewBadge -> Tr("Neu", "New", "Nouveau")
        S.LimitPrefix -> Tr("Limit ", "Limit ", "Limite ")
        S.LargestIncome -> Tr("Größte Einzel-Einnahmen", "Largest single income", "Plus grosses recettes")
        S.LargestBookings -> Tr("Größte Einzelbuchungen", "Largest single transactions", "Plus grosses opérations")
        S.BookingFallback -> Tr("Buchung", "Transaction", "Opération")
        S.IncomeByWeekday -> Tr("Einnahmen nach Wochentag", "Income by weekday", "Revenus par jour")
        S.ExpenseByWeekday -> Tr("Ausgaben nach Wochentag", "Expenses by weekday", "Dépenses par jour")
        S.AvgPerWeekdayWindow -> Tr("Ø pro Wochentag (sichtbarer Zeitraum)", "Avg per weekday (visible range)", "Moy. par jour (période visible)")
        S.AvgPerWeekdayEntry -> Tr("Ø pro Wochentag (%s)", "Avg per weekday (%s)", "Moy. par jour (%s)")
        S.NoSpendDays -> Tr("%1\$d/%2\$d ohne Ausg.", "%1\$d/%2\$d no spend", "%1\$d/%2\$d sans dépense")
        S.FixedVsVariable -> Tr("Fixkosten vs. Variabel", "Fixed vs. variable", "Fixes vs variables")
        S.ActiveSubOne -> Tr("%d aktives Abo", "%d active subscription", "%d abonnement actif")
        S.ActiveSubOther -> Tr("%d aktive Abos", "%d active subscriptions", "%d abonnements actifs")
        S.FixedCosts -> Tr("Fixkosten (%d %%)", "Fixed (%d%%)", "Fixes (%d %%)")
        S.VariableCosts -> Tr("Variabel (%d %%)", "Variable (%d%%)", "Variables (%d %%)")
        S.PeakDay -> Tr(" · Spitzentag", " · peak day", " · jour de pointe")
        S.CategoriesTitle -> Tr("Kategorien", "Categories", "Catégories")
        S.AddCategory -> Tr("Kategorie", "Category", "Catégorie")
        S.UsedCount -> Tr("Verwendet (%d)", "In use (%d)", "Utilisées (%d)")
        S.UnusedCount -> Tr("Unbenutzt (%d)", "Unused (%d)", "Inutilisées (%d)")
        S.MigrateBookings -> Tr("Buchungen migrieren", "Migrate transactions", "Migrer les opérations")
        S.Cleanup -> Tr("Aufräumen", "Clean up", "Nettoyer")
        S.Used -> Tr("Verwendet", "In use", "Utilisée")
        S.Unused -> Tr("Unbenutzt", "Unused", "Inutilisée")
        S.DeleteUnusedTitle -> Tr("Unbenutzte Kategorien löschen?", "Delete unused categories?", "Supprimer les catégories inutilisées ?")
        S.DeleteUnusedBody -> Tr(
            "%1\$d unbenutzte %2\$s-Kategorien werden in keinen Buchungen oder regelmäßigen Zahlungen verwendet und können sicher entfernt werden:",
            "%1\$d unused %2\$s categories are not used by any transaction or recurring payment and can be removed safely:",
            "%1\$d catégories %2\$s inutilisées ne servent dans aucune opération ni paiement récurrent et peuvent être supprimées :"
        )
        S.DeleteAll -> Tr("Alle löschen", "Delete all", "Tout supprimer")
        S.NewCategory -> Tr("Neue Kategorie", "New category", "Nouvelle catégorie")
        S.EditCategory -> Tr("Kategorie bearbeiten", "Edit category", "Modifier la catégorie")
        S.InUseSummary -> Tr("In Verwendung: %s", "In use: %s", "Utilisée : %s")
        S.UnusedSafe -> Tr("Unbenutzt – kann sicher gelöscht werden", "Unused – safe to delete", "Inutilisée – suppression sans risque")
        S.CategoryExists -> Tr("Kategorie existiert bereits", "Category already exists", "Cette catégorie existe déjà")
        S.MonthlyBudgetOptional -> Tr("Monatsbudget in € (optional)", "Monthly budget in € (optional)", "Budget mensuel en € (facultatif)")
        S.CategoryInUseTitle -> Tr("Kategorie ist in Verwendung", "Category is in use", "Catégorie utilisée")
        S.CategoryInUseBody -> Tr(
            "„%1\$s“ wird in %2\$s verwendet. Beim Löschen wird die Kategorie von diesen Einträgen entfernt. Trotzdem löschen?",
            "“%1\$s” is used in %2\$s. Deleting it removes the category from those entries. Delete anyway?",
            "« %1\$s » est utilisée dans %2\$s. La supprimer retire la catégorie de ces éléments. Supprimer quand même ?"
        )
        S.MigrateAndDeleteInstead -> Tr("Stattdessen migrieren & löschen", "Migrate & delete instead", "Migrer et supprimer à la place")
        S.DeleteAnyway -> Tr("Trotzdem löschen", "Delete anyway", "Supprimer quand même")
        S.MigrateTitle -> Tr("Kategorie migrieren", "Migrate category", "Migrer la catégorie")
        S.MigrateSubtitle -> Tr(
            "Bestehende Buchungen einer anderen Kategorie zuordnen",
            "Assign existing transactions to another category",
            "Affecter les opérations existantes à une autre catégorie"
        )
        S.NoUsedCategories -> Tr("Keine verwendeten Kategorien vorhanden", "No categories in use", "Aucune catégorie utilisée")
        S.NoUsedCategoriesBody -> Tr(
            "Für %s gibt es aktuell keine Kategorien mit bestehenden Buchungen.",
            "There are currently no %s categories with existing transactions.",
            "Il n'y a pour l'instant aucune catégorie %s avec des opérations."
        )
        S.FromCategory -> Tr("Von Kategorie", "From category", "Depuis la catégorie")
        S.ToCategory -> Tr("Nach Kategorie", "To category", "Vers la catégorie")
        S.NeedAnotherCategory -> Tr(
            "Lege zuerst eine weitere Kategorie desselben Typs an, um Buchungen zu migrieren.",
            "Create another category of the same type before migrating transactions.",
            "Crée d'abord une autre catégorie du même type pour migrer des opérations."
        )
        S.Bookings -> Tr("Buchungen", "Transactions", "Opérations")
        S.AllCount -> Tr("Alle (%d)", "All (%d)", "Tous (%d)")
        S.PickCount -> Tr("Auswählen (%1\$d/%2\$d)", "Select (%1\$d/%2\$d)", "Choisir (%1\$d/%2\$d)")
        S.SearchMigration -> Tr("Notiz, Konto, Datum...", "Note, account, date...", "Note, compte, date...")
        S.NoneVisible -> Tr("%1\$d sichtbar · %2\$d ausgewählt", "%1\$d visible · %2\$d selected", "%1\$d visibles · %2\$d sélectionnées")
        S.NoBookingsForQuery -> Tr("Keine Buchungen für „%s“ gefunden.", "No transactions found for “%s”.", "Aucune opération pour « %s ».")
        S.MoveRecurring -> Tr("Regelmäßige Zahlungen umstellen (%d)", "Move recurring payments (%d)", "Déplacer les paiements récurrents (%d)")
        S.MoveRecurringBody -> Tr(
            "Auch bestehende Daueraufträge & Abos auf die Zielkategorie ändern",
            "Also move existing standing orders and subscriptions to the target category",
            "Déplacer aussi les virements permanents et abonnements vers la catégorie cible"
        )
        S.DeleteSourceAfter -> Tr("Quellkategorie danach löschen", "Delete the source category afterwards", "Supprimer ensuite la catégorie source")
        S.DeleteSourceHint -> Tr(
            "Nur möglich, wenn alle Buchungen & Abos migriert werden",
            "Only possible when every transaction and subscription is migrated",
            "Possible seulement si toutes les opérations et tous les abonnements sont migrés"
        )
        S.MigrateAndDelete -> Tr("Migrieren & löschen", "Migrate & delete", "Migrer et supprimer")
        S.MigrateNow -> Tr("Jetzt migrieren", "Migrate now", "Migrer maintenant")
        S.ChooseSource -> Tr("Quelle wählen", "Choose source", "Choisir la source")
        S.ChooseTarget -> Tr("Ziel wählen", "Choose target", "Choisir la cible")
        S.NothingSelected -> Tr("Keine Einträge ausgewählt", "Nothing selected", "Aucun élément sélectionné")
        S.ChooseTargetCategory -> Tr("Zielkategorie wählen", "Choose target category", "Choisir la catégorie cible")
        S.NoMatchingCategories -> Tr("Keine passenden Kategorien vorhanden.", "No matching categories.", "Aucune catégorie correspondante.")
        S.AssignCategory -> Tr("Kategorie zuweisen", "Assign category", "Attribuer la catégorie")
        S.PlanningTitle -> Tr("Planung", "Planning", "Planning")
        S.AddPayment -> Tr("Zahlung", "Payment", "Paiement")
        S.AddAutoBudget -> Tr("Auto-Budget", "Auto-budget", "Budget auto")
        S.AddReminder -> Tr("Erinnerung", "Reminder", "Rappel")
        S.Payments -> Tr("Zahlungen", "Payments", "Paiements")
        S.Budgets -> Tr("Budgets", "Budgets", "Budgets")
        S.ReminderTab -> Tr("Erinnerung", "Reminder", "Rappel")
        S.MonthlyFixed -> Tr("Monatliche Fixkosten (aktiv)", "Monthly fixed costs (active)", "Charges fixes mensuelles (actives)")
        S.SearchPayments -> Tr("Zahlungen durchsuchen...", "Search payments...", "Chercher un paiement...")
        S.BookNow -> Tr("Jetzt buchen", "Book now", "Comptabiliser")
        S.MonthlyPotMoves -> Tr("Automatische Topf-Umbuchungen / Monat", "Automatic pot transfers / month", "Virements de pots automatiques / mois")
        S.MonthlyPotMovesBody -> Tr(
            "Interne Umbuchungen zwischen Konten/Töpfen (z.B. Hauptkonto → Urlaubstopf).",
            "Internal transfers between accounts or pots (for example main account → vacation pot).",
            "Virements internes entre comptes ou pots (par exemple compte principal → pot vacances)."
        )
        S.NoAutoBudgets -> Tr("Noch keine Auto-Budgets eingerichtet", "No auto-budgets yet", "Aucun budget auto pour l'instant")
        S.NoAutoBudgetsBody -> Tr(
            "Tippe oben auf „+ Auto-Budget“, um automatisch Geld von einem Topf in einen anderen zu verschieben.",
            "Tap “+ Auto-budget” above to move money from one pot to another automatically.",
            "Appuie sur « + Budget auto » en haut pour verser automatiquement d'un pot vers un autre."
        )
        S.NewRecurring -> Tr("Neue regelmäßige Zahlung", "New recurring payment", "Nouveau paiement récurrent")
        S.EditRecurring -> Tr("Zahlung bearbeiten", "Edit payment", "Modifier le paiement")
        S.TitleField -> Tr("Bezeichnung", "Name", "Libellé")
        S.AmountEuroShort -> Tr("Betrag (€)", "Amount (€)", "Montant (€)")
        S.AddAutomatically -> Tr("Automatisch hinzufügen", "Add automatically", "Ajouter automatiquement")
        S.NewReminder -> Tr("Neue Erinnerung", "New reminder", "Nouveau rappel")
        S.EditReminder -> Tr("Erinnerung bearbeiten", "Edit reminder", "Modifier le rappel")
        S.Message -> Tr("Nachricht", "Message", "Message")
        S.TimeField -> Tr("Uhrzeit (HH:MM)", "Time (HH:MM)", "Heure (HH:MM)")
        S.ReminderDefaultTitle -> Tr("Erinnerung!", "Reminder!", "Rappel !")
        S.ReminderDefaultMessage -> Tr(
            "Vergiss nicht, deine heutigen Ausgaben einzutragen!",
            "Don't forget to record today's expenses!",
            "N'oublie pas de noter tes dépenses du jour !"
        )
        S.ClockSuffix -> Tr("%1\$s · %2\$s Uhr", "%1\$s · %2\$s", "%1\$s · %2\$s")
        S.Symbol -> Tr("Symbol", "Icon", "Icône")
        S.SuggestionPrefix -> Tr("Vorschlag: %s", "Suggestion: %s", "Suggestion : %s")
        S.AutoWithLabel -> Tr("Auto · %s", "Auto · %s", "Auto · %s")
        S.UseResult -> Tr("= Ergebnis übernehmen", "= Use result", "= Utiliser le résultat")
        S.NewBookingTitle -> Tr("Neue Buchung", "New transaction", "Nouvelle opération")
        S.EditAmount -> Tr("Betrag ändern", "Change amount", "Modifier le montant")
        S.EnterAmountHint -> Tr(
            "Betrag eingeben – Kategorie wird passend vorausgewählt",
            "Enter an amount – a category will be suggested",
            "Saisis un montant – une catégorie sera proposée"
        )
        S.ContinueToCategory -> Tr("Weiter zur Kategorie-Auswahl", "Continue to categories", "Continuer vers les catégories")
        S.EnterNewAmount -> Tr("Neuen Betrag eingeben und übernehmen", "Enter a new amount and apply it", "Saisis un nouveau montant et valide-le")
        S.ChooseCategory -> Tr("Kategorie wählen", "Choose category", "Choisir une catégorie")
        S.ApplyAmount -> Tr("Betrag übernehmen", "Apply amount", "Valider le montant")
        S.EditAmountCd -> Tr("Betrag ändern", "Change amount", "Modifier le montant")
        S.EditBooking -> Tr("Buchung bearbeiten", "Edit transaction", "Modifier l'opération")
        S.AmountWord -> Tr("Betrag", "Amount", "Montant")
        S.AddNote -> Tr("Notiz hinzufügen...", "Add a note...", "Ajouter une note...")
        S.SaveBooking -> Tr("Buchung speichern", "Save transaction", "Enregistrer l'opération")
        S.SaveChanges -> Tr("Änderungen speichern", "Save changes", "Enregistrer les modifications")
        S.DateToday -> Tr("Heute", "Today", "Aujourd'hui")
        S.DateYesterday -> Tr("Gestern", "Yesterday", "Hier")
        S.RecurringTransferName -> Tr("Name (z.B. Urlaubs-Budget)", "Name (e.g. vacation budget)", "Nom (p. ex. budget vacances)")
        S.FromPot -> Tr("Von Topf (Quelle)", "From pot (source)", "Depuis le pot (source)")
        S.ToPot -> Tr("In Topf (Ziel)", "Into pot (target)", "Vers le pot (cible)")
        S.SamePotError -> Tr(
            "Quelle und Ziel müssen unterschiedliche Konten/Töpfe sein.",
            "Source and target must be different accounts or pots.",
            "La source et la cible doivent être des comptes ou pots différents."
        )
        S.AmountPerTransfer -> Tr("Betrag pro Umbuchung (€)", "Amount per transfer (€)", "Montant par virement (€)")
        S.StartDateDue -> Tr("Startdatum / Fälligkeit", "Start date / due date", "Date de début / échéance")
        S.SavingsGoalOptional -> Tr("Sparziel in € (optional)", "Savings goal in € (optional)", "Objectif d'épargne en € (facultatif)")
        S.TransferAutomatically -> Tr("Automatisch umbuchen", "Transfer automatically", "Virer automatiquement")
        S.TransferAutomaticallyBody -> Tr(
            "Führt fällige Umbuchungen automatisch beim App-Start aus",
            "Runs due transfers automatically when the app starts",
            "Exécute les virements dus automatiquement au démarrage"
        )
        S.NewAutoBudget -> Tr("Neues Auto-Budget", "New auto-budget", "Nouveau budget auto")
        S.EditAutoBudget -> Tr("Auto-Budget bearbeiten", "Edit auto-budget", "Modifier le budget auto")
        S.AutoBudgetExplainer -> Tr(
            "Verschiebt automatisch Geld von Topf 1 in Topf 2, ohne deine Ausgaben- oder Einkommensstatistik zu verfälschen.",
            "Automatically moves money from pot 1 to pot 2 without distorting expense or income statistics.",
            "Déplace automatiquement l'argent du pot 1 vers le pot 2 sans fausser les statistiques."
        )
        S.NextDue -> Tr("Nächste: %s", "Next: %s", "Prochaine : %s")
        S.TransferNow -> Tr("Jetzt umbuchen", "Transfer now", "Virer maintenant")
        S.SavingsGoalOf -> Tr("Sparziel %s", "Goal %s", "Objectif %s")
        S.SourceFallback -> Tr("Quelle", "Source", "Source")
        S.TargetFallback -> Tr("Ziel", "Target", "Cible")
        S.AutoBudgetDefaultName -> Tr("%s Budget", "%s budget", "Budget %s")
        S.LegendIncome -> Tr("Einkommen", "Income", "Revenus")
        S.LegendExpense -> Tr("Ausgaben", "Expenses", "Dépenses")
        S.LegendProfit -> Tr("Gewinn", "Profit", "Gain")
        S.LegendLoss -> Tr("Verlust", "Loss", "Perte")
        S.AverageLine -> Tr("Ø %s", "Avg %s", "Moy. %s")
        S.TxCountOne -> Tr("%d Buchung", "%d transaction", "%d opération")
        S.TxCountOther -> Tr("%d Buchungen", "%d transactions", "%d opérations")
        S.SavedBooking -> Tr("Buchung gespeichert", "Transaction saved", "Opération enregistrée")
        S.UpdatedBooking -> Tr("Buchung aktualisiert", "Transaction updated", "Opération mise à jour")
        S.DeletedBooking -> Tr("Buchung gelöscht", "Transaction deleted", "Opération supprimée")
        S.SavedAccount -> Tr("Konto „%s“ gespeichert", "Account “%s” saved", "Compte « %s » enregistré")
        S.DeletedAccount -> Tr("Konto gelöscht", "Account deleted", "Compte supprimé")
        S.TransferDone -> Tr("Überweisung ausgeführt", "Transfer completed", "Virement effectué")
        S.TransferDeleted -> Tr("Überweisung gelöscht", "Transfer deleted", "Virement supprimé")
        S.CategoryExistsSnack -> Tr("Kategorie „%s“ existiert bereits", "Category “%s” already exists", "La catégorie « %s » existe déjà")
        S.SavedCategory -> Tr("Kategorie „%s“ gespeichert", "Category “%s” saved", "Catégorie « %s » enregistrée")
        S.DeletedCategory -> Tr("Kategorie gelöscht", "Category deleted", "Catégorie supprimée")
        S.NoUnusedCategories -> Tr("Keine unbenutzten Kategorien vorhanden", "No unused categories", "Aucune catégorie inutilisée")
        S.DeletedUnusedOne -> Tr("1 unbenutzte Kategorie gelöscht", "1 unused category deleted", "1 catégorie inutilisée supprimée")
        S.DeletedUnusedOther -> Tr("%d unbenutzte Kategorien gelöscht", "%d unused categories deleted", "%d catégories inutilisées supprimées")
        S.MovedTo -> Tr("%1\$s nach „%2\$s“ migriert", "%1\$s moved to “%2\$s”", "%1\$s déplacé vers « %2\$s »")
        S.DeletedCategoryNamed -> Tr("Kategorie „%s“ gelöscht", "Category “%s” deleted", "Catégorie « %s » supprimée")
        S.NothingToMigrate -> Tr(
            "Keine passenden Buchungen zum Migrieren gefunden",
            "No matching transactions to migrate",
            "Aucune opération à migrer"
        )
        S.NoneChanged -> Tr("Keine Buchungen geändert", "No transactions changed", "Aucune opération modifiée")
        S.MovedOne -> Tr("1 Buchung nach „%s“ verschoben", "1 transaction moved to “%s”", "1 opération déplacée vers « %s »")
        S.MovedOther -> Tr("%1\$d Buchungen nach „%2\$s“ verschoben", "%1\$d transactions moved to “%2\$s”", "%1\$d opérations déplacées vers « %2\$s »")
        S.SavedRecurring -> Tr("Regelmäßige Zahlung gespeichert", "Recurring payment saved", "Paiement récurrent enregistré")
        S.BookedNamed -> Tr("„%s“ gebucht", "“%s” booked", "« %s » comptabilisé")
        S.DeletedRecurring -> Tr("Regelmäßige Zahlung gelöscht", "Recurring payment deleted", "Paiement récurrent supprimé")
        S.SavedAutoBudgetRan -> Tr(
            "Auto-Budget „%s“ gespeichert & direkt umgebucht",
            "Auto-budget “%s” saved and transferred",
            "Budget auto « %s » enregistré et viré"
        )
        S.SavedAutoBudget -> Tr("Auto-Budget „%s“ gespeichert", "Auto-budget “%s” saved", "Budget auto « %s » enregistré")
        S.TransferredNamed -> Tr("„%s“ umgebucht", "“%s” transferred", "« %s » viré")
        S.DeletedAutoBudget -> Tr("Auto-Budget gelöscht", "Auto-budget deleted", "Budget auto supprimé")
        S.SavedReminder -> Tr("Erinnerung gespeichert", "Reminder saved", "Rappel enregistré")
        S.DeletedReminder -> Tr("Erinnerung gelöscht", "Reminder deleted", "Rappel supprimé")
        S.PrivacyOnShake -> Tr("Privatsphäre-Modus aktiviert (Schütteln)", "Privacy mode on (shake)", "Mode privé activé (secousse)")
        S.PrivacyOnPlain -> Tr("Privatsphäre-Modus aktiviert", "Privacy mode on", "Mode privé activé")
        S.PrivacyOffShake -> Tr("Privatsphäre-Modus deaktiviert (Schütteln)", "Privacy mode off (shake)", "Mode privé désactivé (secousse)")
        S.PrivacyOffPlain -> Tr("Privatsphäre-Modus deaktiviert", "Privacy mode off", "Mode privé désactivé")
        S.BalancesRecalculated -> Tr("Bilanzen neu berechnet", "Balances recalculated", "Soldes recalculés")
        S.AllDataReset -> Tr("Alle Daten zurückgesetzt", "All data reset", "Toutes les données ont été réinitialisées")
        S.ImportSuccess -> Tr(
            "Import erfolgreich: %1\$d Konten, %2\$d Kategorien, %3\$d Buchungen, %4\$d Abos",
            "Import complete: %1\$d accounts, %2\$d categories, %3\$d transactions, %4\$d subscriptions",
            "Import réussi : %1\$d comptes, %2\$d catégories, %3\$d opérations, %4\$d abonnements"
        )
        S.ImportFailed -> Tr("Import fehlgeschlagen: %s", "Import failed: %s", "Échec de l'import : %s")
        S.JsonRestored -> Tr("JSON wiederhergestellt: %d Buchungen", "JSON restored: %d transactions", "JSON restauré : %d opérations")
        S.RestoreFailed -> Tr("Wiederherstellung fehlgeschlagen: %s", "Restore failed: %s", "Échec de la restauration : %s")
        S.JsonSaved -> Tr("JSON-Sicherheitskopie gespeichert", "JSON backup saved", "Sauvegarde JSON enregistrée")
        S.ExportFailed -> Tr("Export fehlgeschlagen: %s", "Export failed: %s", "Échec de l'export : %s")
        S.CsvSaved -> Tr("CSV-Export gespeichert", "CSV export saved", "Export CSV enregistré")
        S.CsvFailed -> Tr("CSV-Export fehlgeschlagen: %s", "CSV export failed: %s", "Échec de l'export CSV : %s")
        S.ErrorOpenFile -> Tr("Datei konnte nicht geöffnet werden", "The file could not be opened", "Impossible d'ouvrir le fichier")
        S.ErrorOpenDestination -> Tr("Speicherort konnte nicht geöffnet werden", "The save location could not be opened", "Impossible d'ouvrir l'emplacement")
        S.ErrorInvalidBackup -> Tr(
            "Ungültiges .mmbackup-Archiv (kein ZIP-Header gefunden)",
            "Invalid .mmbackup archive (no ZIP header found)",
            "Archive .mmbackup invalide (en-tête ZIP introuvable)"
        )
        S.ErrorBackupDbMissing -> Tr(
            "MyFinance.db wurde im Backup nicht gefunden",
            "MyFinance.db was not found in the backup",
            "MyFinance.db est introuvable dans la sauvegarde"
        )
        S.AutoBudgetsRanOne -> Tr("1 automatisches Auto-Budget umgebucht", "1 automatic auto-budget transferred", "1 budget auto automatique viré")
        S.AutoBudgetsRanOther -> Tr("%d automatische Auto-Budgets umgebucht", "%d automatic auto-budgets transferred", "%d budgets auto automatiques virés")
        S.PairsConvertedOne -> Tr(
            "1 Buchungspaar in eine echte Umbuchung umgewandelt",
            "1 pair converted into a real transfer",
            "1 paire convertie en vrai virement"
        )
        S.PairsConvertedOther -> Tr(
            "%d Buchungspaare in echte Umbuchungen umgewandelt",
            "%d pairs converted into real transfers",
            "%d paires converties en vrais virements"
        )
        S.TargetCategory -> Tr("Zielkategorie", "target category", "catégorie cible")
        S.OpeningBalanceNote -> Tr("Startsaldo", "Opening balance", "Solde d'ouverture")
        S.BalanceAdjustmentNote -> Tr("Kontostand-Anpassung", "Balance adjustment", "Ajustement de solde")
        S.AutoBudgetComment -> Tr("Auto-Budget: %s", "Auto-budget: %s", "Budget auto : %s")
        S.PotTransferFallback -> Tr("Topf-Umbuchung", "Pot transfer", "Virement de pot")
        S.CsvHeader -> Tr(
            "Datum;Typ;Betrag;Währung;Konto;Kategorie;Kommentar",
            "Date;Type;Amount;Currency;Account;Category;Comment",
            "Date;Type;Montant;Devise;Compte;Catégorie;Commentaire"
        )
        S.CsvOpening -> Tr("Startsaldo", "Opening balance", "Solde d'ouverture")
        S.ListAnd -> Tr(" & ", " & ", " et ")
        S.SearchTransferTerms -> Tr("umbuchung", "transfer", "virement")
        S.MatchNote -> Tr("Notiz & Verlauf", "Note & history", "Note et historique")
        S.MatchAmountTime -> Tr("Betrag & Uhrzeit", "Amount & time", "Montant et heure")
        S.MatchSameAmount -> Tr("Gleicher Betrag", "Same amount", "Même montant")
        S.MatchSimilarAmount -> Tr("Ähnlicher Betrag", "Similar amount", "Montant proche")
        S.MatchTime -> Tr("Uhrzeit", "Time of day", "Heure")
        S.MatchWeekday -> Tr("Wochentag", "Weekday", "Jour de la semaine")
        S.MatchHistory -> Tr("Verlauf", "History", "Historique")
        S.HistoryCount -> Tr("%d Buchungen", "%d transactions", "%d opérations")
        S.HistoryTransferCount -> Tr(" · %d Umbuchungen", " · %d transfers", " · %d virements")
        S.RecurringCountOne -> Tr("%d regelmäßige Zahlung", "%d recurring payment", "%d paiement récurrent")
        S.RecurringCountOther -> Tr("%d regelmäßige Zahlungen", "%d recurring payments", "%d paiements récurrents")
        S.DbStatusLine -> Tr(
            "%1\$d Konten · %2\$d Kategorien · %3\$d Buchungen · %4\$d regelmäßige Zahlungen",
            "%1\$d accounts · %2\$d categories · %3\$d transactions · %4\$d recurring payments",
            "%1\$d comptes · %2\$d catégories · %3\$d opérations · %4\$d paiements récurrents"
        )
        S.Interval -> Tr("Intervall", "Interval", "Intervalle")
        S.MoveSelectedOne -> Tr("%d ausgewählte Buchung verschieben", "Move %d selected transaction", "Déplacer %d opération sélectionnée")
        S.MoveSelectedOther -> Tr("%d ausgewählte Buchungen verschieben", "Move %d selected transactions", "Déplacer %d opérations sélectionnées")
        S.ImportOriginalTitle -> Tr(
            "Original-Daten übernehmen",
            "Bring in your existing data",
            "Reprendre tes données"
        )
        S.ImportOriginalBody -> Tr(
            "Importiere deine Haushaltsbuch-Datei (.mmbackup) aus Downloads mit allen Konten, Kategorien & Buchungen.",
            "Import your household-book file (.mmbackup) from Downloads, including accounts, categories, and transactions.",
            "Importe ton fichier (.mmbackup) depuis Téléchargements, avec les comptes, catégories et opérations."
        )
        S.MigratedAndDeleted -> Tr(
            "%1\$s nach „%2\$s“ migriert · „%3\$s“ gelöscht",
            "%1\$s moved to “%2\$s” · “%3\$s” deleted",
            "%1\$s déplacé vers « %2\$s » · « %3\$s » supprimée"
        )
    }
}
