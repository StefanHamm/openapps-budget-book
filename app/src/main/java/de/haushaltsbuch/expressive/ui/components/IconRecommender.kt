package de.haushaltsbuch.expressive.ui.components

import java.util.Locale
import kotlin.math.abs
import kotlin.math.min

enum class IconContext {
    EXPENSE_CATEGORY,
    INCOME_CATEGORY,
    ACCOUNT
}

data class IconRecommendationResult(
    val bestMatch: CategoryIcons.IconEntry?,
    val recommended: List<CategoryIcons.IconEntry>,
    val remaining: List<CategoryIcons.IconEntry>
)

object IconRecommender {

    private const val MIN_MATCH_SCORE = 45

    private val incomePreferredKeys = setOf(
        "prepaid", "work", "bank", "investments", "euro", "cash", "present", "tax", "crypto", "piggy_bank"
    )

    private val coreAccountKeys = setOf(
        "bank", "cash", "euro", "credit_card", "piggy_bank", "purse", "investments", "emergency"
    )

    // Generic container words shouldn't overshadow specific topics in compound words (e.g. "Autotopf", "Urlaubskonto")
    private val genericContainerKeywords = setOf(
        "konto", "topf", "pot", "kasse", "geld", "account", "budget"
    )

    private val keywordsByKey: Map<String, List<String>> = mapOf(
        "heart" to listOf(
            "gesundheit", "arzt", "zahnarzt", "krankenhaus", "klinik", "therapie", "physio",
            "brille", "optiker", "kontaktlinsen", "massage", "wellness", "vorsorge", "impfung",
            "health", "doctor", "dentist", "hospital", "medical", "therapy", "clinic", "care"
        ),
        "pharmacy" to listOf(
            "apotheke", "medikament", "medikamente", "medizin", "tabletten", "rezept", "pille",
            "vitamine", "supplement", "supplements", "pharmacy", "medicine", "drugstore", "pills"
        ),
        "purse" to listOf(
            "freizeit", "hobby", "hobbys", "ausflug", "erlebnis", "spass", "party", "club",
            "festival", "konzert", "museum", "zoo", "freizeitpark", "bowling", "billard",
            "taschengeld", "geldboerse", "portemonnaie", "wallet", "leisure", "fun", "entertainment"
        ),
        "home" to listOf(
            "zuhause", "haus", "haushalt", "moebel", "einrichtung", "deko", "dekoration",
            "ikea", "wohnung", "eigenheim", "hausbau", "renovierung", "putzmittel", "reinigung",
            "kueche", "bad", "schlafzimmer", "wohnzimmer", "home", "house", "household", "furniture"
        ),
        "apartment" to listOf(
            "miete", "warmmiete", "kaltmiete", "nebenkosten", "mietkaution", "kaution", "wg",
            "zimmer", "hausgeld", "immobilie", "immobilien", "grundsteuer", "vermieter",
            "rent", "apartment", "flat", "housing", "mortgage", "condo", "real estate"
        ),
        "cafe" to listOf(
            "cafe", "kaffee", "coffee", "espresso", "cappuccino", "latte", "matcha", "tee",
            "starbucks", "kaffeepause", "konditorei", "kuchen", "eis", "eisdiele", "tea", "bistro"
        ),
        "bakery" to listOf(
            "baeckerei", "baecker", "brot", "broetchen", "croissant", "brezel", "gebäck",
            "gebaeck", "fruehstueck", "kamps", "backwerk", "bakery", "bread", "pastry", "breakfast"
        ),
        "education" to listOf(
            "bildung", "schule", "studium", "uni", "universitaet", "semester", "kurs", "kurse",
            "weiterbildung", "fortbildung", "seminar", "workshop", "nachhilfe", "bafoeg",
            "udemy", "coursera", "duolingo", "sprache", "sprachkurs", "fahrschule",
            "education", "school", "university", "college", "course", "study", "tuition", "learning"
        ),
        "book" to listOf(
            "buch", "buecher", "lesen", "bibliothek", "zeitschrift", "zeitung", "magazin",
            "kindle", "audible", "hoerbuch", "thalia", "hugendubel", "schreibwaren", "papier",
            "book", "books", "reading", "library", "newspaper", "magazine", "stationery"
        ),
        "present" to listOf(
            "geschenk", "geschenke", "geburtstag", "weihnachten", "hochzeit", "jubilaeum",
            "blumen", "florist", "gutschein", "ueberraschung", "topf", "wunsch", "wuensche",
            "gift", "gifts", "present", "presents", "birthday", "christmas", "wedding", "flowers", "pot"
        ),
        "products" to listOf(
            "lebensmittel", "supermarkt", "einkauf", "einkaufen", "wocheneinkauf", "essen",
            "nahrung", "obst", "gemuese", "getraenke", "markt", "wochenmarkt", "bioladen",
            "rewe", "edeka", "aldi", "lidl", "kaufland", "netto", "penny", "tegut", "alnatura",
            "denns", "globus", "real", "hit", "norma", "picnic", "flink", "gorillas", "knuspr",
            "groceries", "grocery", "supermarket", "food", "market", "provisions"
        ),
        "family" to listOf(
            "familie", "eltern", "partner", "partnerin", "ehe", "haushaltskasse", "gemeinsam",
            "opa", "oma", "geschwister", "verwandte", "unterhalt", "family", "parents", "couple"
        ),
        "child" to listOf(
            "kind", "kinder", "baby", "kita", "kindergarten", "spielzeug", "windeln",
            "kinderwagen", "kindergeld", "babysitter", "schule", "taschengeld",
            "child", "children", "kids", "kid", "baby", "daycare", "toys"
        ),
        "sport" to listOf(
            "sport", "workout", "fitness", "fitnessstudio", "gym", "training", "mcfit", "fitx",
            "john reed", "clever fit", "urban sports", "yoga", "pilates", "schwimmen", "schwimmbad",
            "laufen", "joggen", "fussball", "tennis", "bouldern", "klettern", "verein", "sportverein",
            "ski", "snowboard", "protein", "exercise", "athletics", "crossfit"
        ),
        "transport" to listOf(
            "verkehr", "verkehrsmittel", "oepnv", "bus", "strassenbahn", "tram", "ubahn", "sbahn",
            "metro", "ticket", "fahrkarte", "monatskarte", "deutschlandticket", "bvg", "mvv",
            "hvv", "rmv", "vvs", "kvb", "taxi", "uber", "bolt", "freenow", "flixbus", "scooter",
            "tier", "lime", "voi", "transport", "transit", "commute", "subway", "public"
        ),
        "train" to listOf(
            "bahn", "zug", "db", "deutsche bahn", "ice", "ic", "regionalbahn", "bahncard",
            "fernverkehr", "oebb", "sbb", "flixtrain", "train", "rail", "railway"
        ),
        "bike" to listOf(
            "fahrrad", "rad", "bike", "ebike", "pedelec", "jobrad", "rennrad", "mountainbike",
            "fahrradwerkstatt", "cycling", "bicycle"
        ),
        "car" to listOf(
            "auto", "pkw", "kfz", "wagen", "fahrzeug", "parken", "parkhaus", "parkgebuehr",
            "werkstatt", "tuev", "inspektion", "reifen", "waschanlage", "autowasche", "leasing",
            "mietwagen", "carsharing", "miles", "share now", "sixt", "maut", "vignette", "blitzer",
            "bussgeld", "car", "vehicle", "parking", "garage", "driving", "motor"
        ),
        "fuel" to listOf(
            "tanken", "tankstelle", "benzin", "diesel", "sprit", "kraftstoff", "laden", "ladestation",
            "wallbox", "stromtanken", "aral", "shell", "esso", "total", "jet", "hem", "star",
            "fuel", "gas", "petrol", "gasoline", "charging", "ev"
        ),
        "pot" to listOf(
            "kochen", "rezept", "zutaten", "kantine", "mensa", "mittagessen", "abendessen",
            "mealprep", "hellofresh", "cooking", "kitchen", "canteen", "lunch", "dinner"
        ),
        "restaurant" to listOf(
            "restaurant", "ausgehen", "essen gehen", "gastronomie", "wirtschaft", "gasthaus",
            "italiener", "grieche", "asiate", "sushi", "steakhouse", "brunch", "dining", "eat out"
        ),
        "burger" to listOf(
            "fastfood", "burger", "pizza", "doener", "kebab", "pommes", "curry", "currywurst",
            "imbiss", "lieferdienst", "lieferando", "wolt", "uber eats", "mcdonalds", "burger king",
            "kfc", "subway", "dominos", "snack", "snacks", "takeaway", "delivery", "streetfood"
        ),
        "beer" to listOf(
            "bar", "bier", "kneipe", "pub", "cocktail", "cocktails", "wein", "alkohol", "getraenke",
            "drinks", "brauerei", "biergarten", "weihnachtsmarkt", "feiern", "nightlife", "beer", "wine"
        ),
        "clothes" to listOf(
            "klamotten", "kleidung", "mode", "schuhe", "jacke", "hose", "shirt", "pullover",
            "kleid", "anzug", "unterwaesche", "socken", "zalando", "hm", "zara", "uniqlo",
            "about you", "asos", "peek", "breuninger", "nike", "adidas", "waescherei", "schneider",
            "clothes", "clothing", "fashion", "shoes", "apparel", "outfit", "wardrobe"
        ),
        "shopping" to listOf(
            "shopping", "shop", "online", "bestellung", "amazon", "ebay", "otto", "kaufland",
            "kaufhaus", "galeria", "kleinanzeigen", "flohmarkt", "accessoires", "tasche", "uhr",
            "schmuck", "paket", "versand", "post", "dhl", "hermes", "store", "retail", "mall"
        ),
        "beauty" to listOf(
            "pflege", "drogerie", "friseur", "frisoer", "haare", "haarschnitt", "barber",
            "kosmetik", "makeup", "parfum", "parfuem", "nagelstudio", "manikuere", "hautpflege",
            "dm", "rossmann", "mueller", "douglas", "sephora", "hygiene", "rasierer",
            "beauty", "hair", "haircut", "salon", "cosmetics", "skincare", "personal care"
        ),
        "travels" to listOf(
            "reisen", "reise", "flug", "fliegen", "flughafen", "flugticket", "lufthansa",
            "ryanair", "easyjet", "eurowings", "staedtetrip", "trip", "fernreise", "koffer",
            "visum", "travel", "travels", "flight", "airline", "airport", "journey", "adventure"
        ),
        "beach" to listOf(
            "urlaub", "ferien", "strand", "meer", "sommerurlaub", "winterurlaub", "urlaubstopf",
            "urlaubskasse", "kreuzfahrt", "camping", "wandern", "berge",
            "vacation", "holiday", "holidays", "beach", "summer", "resort", "getaway"
        ),
        "hotel" to listOf(
            "hotel", "unterkunft", "uebernachtung", "airbnb", "booking", "hostel", "pension",
            "ferienwohnung", "fewo", "motel", "lodging", "stay", "accommodation"
        ),
        "payment" to listOf(
            "service", "dienstleistung", "gebuehr", "gebuehren", "kontofuehrung", "honorar",
            "beratung", "anwalt", "notar", "makler", "umzug", "liefergebuehr", "trinkgeld",
            "fee", "fees", "bill", "bills", "payment", "services", "tip"
        ),
        "prepaid" to listOf(
            "gehalt", "lohn", "einkommen", "einnahmen", "bonus", "praemie", "weihnachtsgeld",
            "urlaubsgeld", "ueberstunden", "provision", "rente", "pension", "erstattung",
            "rueckzahlung", "cashback", "nebenjob", "minijob", "honorar", "stipendium",
            "salary", "wage", "wages", "paycheck", "payroll", "income", "bonus", "refund"
        ),
        "work" to listOf(
            "arbeit", "beruf", "buero", "office", "homeoffice", "geschaeft", "business",
            "selbststaendig", "freelance", "projekt", "kunde", "kunden", "spesen", "reisekosten",
            "arbeitskleidung", "arbeitsmittel", "coworking", "work", "job", "career", "freelancing"
        ),
        "bank" to listOf(
            "bank", "giro", "girokonto", "hauptkonto", "konto", "sparkasse", "volksbank",
            "raiffeisen", "ing", "dkb", "n26", "c24", "comdirect", "commerzbank", "postbank",
            "deutsche bank", "santander", "targobank", "hypovereinsbank", "consorsbank",
            "revolut", "wise", "bunq", "zinsen", "interessen", "kredit", "darlehen", "tilgung",
            "rate", "checking", "banking", "interest", "loan", "account"
        ),
        "cash" to listOf(
            "bargeld", "bar", "geld", "kasse", "kleingeld", "muenzen", "scheine", "abhebung",
            "geldautomat", "atm", "cash", "money", "petty cash"
        ),
        "euro" to listOf(
            "euro", "eur", "waehrung", "devisen", "wechselgeld", "budget", "haushalt",
            "currency", "finance", "finanzen", "wechselkurs"
        ),
        "credit_card" to listOf(
            "karte", "kreditkarte", "ec", "girocard", "debit", "visa", "mastercard", "amex",
            "american express", "barclays", "hanseatic", "advanzia", "paypal", "klarna",
            "apple pay", "google pay", "card", "credit", "creditcard", "debitcard"
        ),
        "piggy_bank" to listOf(
            "sparen", "sparkonto", "sparschwein", "tagesgeld", "festgeld", "sparplan",
            "sparbuch", "ruecklage", "ruecklagen", "puffer", "ziel", "sparziel", "sinking",
            "saving", "savings", "piggy", "reserve", "stash", "vault", "nest egg"
        ),
        "emergency" to listOf(
            "notgroschen", "notfall", "notfallfonds", "reserve", "sicherheit", "eisern",
            "notreserve", "krisenfonds", "emergency", "rainy day", "safety net", "backup"
        ),
        "investments" to listOf(
            "depot", "aktien", "aktie", "etf", "fonds", "anlegen", "anlage", "invest",
            "investment", "investments", "boerse", "dividende", "dividenden", "altersvorsorge",
            "riester", "ruerup", "trade republic", "scalable", "flatex", "smartbroker",
            "finanzen zero", "vanguard", "msci", "gold", "silber", "edelmetall",
            "stocks", "shares", "portfolio", "broker", "dividend", "wealth", "retirement"
        ),
        "crypto" to listOf(
            "krypto", "crypto", "bitcoin", "btc", "ethereum", "eth", "solana", "coinbase",
            "kraken", "binance", "bitpanda", "blockchain", "wallet", "token", "coin", "coins"
        ),
        "tax" to listOf(
            "steuer", "steuern", "finanzamt", "steuerberater", "einkommensteuer", "umsatzsteuer",
            "lohnsteuer", "kirchensteuer", "steuererklaerung", "steuerrueckzahlung",
            "steuervorauszahlung", "abgaben", "behoerde", "amt", "zoll", "rechnung", "quittung",
            "tax", "taxes", "irs", "receipt", "invoice", "accounting"
        ),
        "phone" to listOf(
            "handy", "mobilfunk", "telefon", "smartphone", "iphone", "samsung", "pixel",
            "handyvertrag", "prepaid", "sim", "esim", "telekom", "vodafone", "o2", "congstar",
            "fraenk", "aldi talk", "sim24", "winsim", "klarmobil", "otelo", "blau",
            "phone", "mobile", "cell", "cellular", "telecom", "call"
        ),
        "wifi" to listOf(
            "internet", "wlan", "wifi", "dsl", "glasfaser", "kabel", "router", "festnetz",
            "hosting", "domain", "server", "cloud", "vpn", "pyur", "1und1", "mnet", "netcologne",
            "broadband", "fiber", "network", "online"
        ),
        "tech" to listOf(
            "technik", "elektronik", "computer", "laptop", "pc", "macbook", "ipad", "tablet",
            "monitor", "kamera", "kopfhoerer", "airpods", "software", "hardware", "app", "apps",
            "apple", "mediamarkt", "saturn", "cyberport", "notebooksbilliger", "alternate",
            "drucker", "zubehoer", "tech", "technology", "electronics", "gadget", "gadgets", "it"
        ),
        "bolt" to listOf(
            "strom", "energie", "elektrizitaet", "gas", "heizung", "fernwaerme", "oel",
            "heizoel", "stadtwerke", "vattenfall", "eon", "enbw", "octopus", "tibber", "ostrom",
            "solar", "balkonkraftwerk", "photovoltaik", "electricity", "power", "energy", "utility", "utilities"
        ),
        "water" to listOf(
            "wasser", "abwasser", "trinkwasser", "wasserwerk", "muell", "abfall", "muellabfuhr",
            "water", "sewage", "waste"
        ),
        "music" to listOf(
            "musik", "spotify", "apple music", "tidal", "deezer", "soundcloud", "vinyl",
            "schallplatte", "instrument", "gitarre", "klavier", "konzert", "konzerte", "oper",
            "music", "concert", "audio", "song", "band"
        ),
        "movie" to listOf(
            "kino", "film", "filme", "serie", "serien", "fernsehen", "tv", "theater", "show",
            "cinemaxx", "cineplex", "uci", "netflix", "disney", "prime video", "wow", "sky",
            "dazn", "rtl", "joyn", "paramount", "apple tv", "youtube", "streaming",
            "movie", "movies", "cinema", "theater", "video", "entertainment"
        ),
        "gaming" to listOf(
            "gaming", "spiel", "spiele", "zocken", "konsole", "playstation", "ps5", "psn",
            "xbox", "nintendo", "switch", "steam", "epic", "twitch", "gamepass", "pc spiele",
            "brettspiel", "brettspiele", "games", "game", "esports", "arcade"
        ),
        "pets" to listOf(
            "haustier", "haustiere", "tier", "tiere", "hund", "katze", "vogel", "fisch", "pferd",
            "tierarzt", "futter", "katzenfutter", "hundefutter", "streu", "katzenstreu",
            "fressnapf", "zooplus", "hundesteuer", "tierversicherung",
            "pet", "pets", "dog", "cat", "vet", "veterinary", "animal", "animals"
        ),
        "garden" to listOf(
            "garten", "pflanzen", "pflanze", "balkon", "terrasse", "blumen", "erde", "rasen",
            "gartencenter", "dehner", "garden", "plants", "plant", "yard", "lawn", "balcony"
        ),
        "repair" to listOf(
            "werkzeug", "reparatur", "handwerker", "baumarkt", "heimwerken", "diy", "bauen",
            "sanierung", "obi", "bauhaus", "hornbach", "toom", "hagebau", "schluesseldienst",
            "repair", "repairs", "tools", "tool", "hardware store", "maintenance", "fix", "craft"
        ),
        "shield" to listOf(
            "versicherung", "versicherungen", "haftpflicht", "hausrat", "rechtsschutz",
            "krankenversicherung", "kv", "pkv", "gkv", "kfzversicherung", "autoversicherung",
            "berufsunfaehigkeit", "bu", "lebensversicherung", "unfallversicherung", "zahnzusatz",
            "reiseversicherung", "allianz", "huk", "axa", "ergo", "debeka", "tk", "aok",
            "barmer", "dak", "check24", "clark", "getsurance", "feather", "adac",
            "insurance", "protection", "security", "coverage", "policy"
        ),
        "subscriptions" to listOf(
            "abo", "abos", "abonnement", "vertrag", "vertraege", "mitgliedschaft", "beitrag",
            "rundfunk", "rundfunkbeitrag", "gez", "icloud", "google one", "dropbox", "onedrive",
            "chatgpt", "openai", "claude", "microsoft", "office 365", "adobe", "canva", "prime",
            "amazon prime", "patreon", "substack", "newsletter", "software", "saas",
            "subscription", "subscriptions", "membership", "recurring", "plan", "monthly"
        ),
        "donation" to listOf(
            "spende", "spenden", "wohltat", "wohltaetigkeit", "gemeinnuetzig", "hilfe",
            "kirche", "verein", "foerderverein", "tierheim", "rotes kreuz", "unicef", "wwf",
            "greenpeace", "ngo", "charity", "donation", "donations", "giving", "nonprofit"
        ),
        "other" to listOf(
            "andere", "sonstiges", "sonstige", "diverses", "allgemein", "misc", "other", "general"
        )
    )

    fun defaultIconKey(context: IconContext): String = when (context) {
        IconContext.EXPENSE_CATEGORY -> "other"
        IconContext.INCOME_CATEGORY -> "prepaid"
        IconContext.ACCOUNT -> "cash"
    }

    fun recommend(
        query: String,
        context: IconContext,
        maxRecommendations: Int = 5
    ): IconRecommendationResult {
        val pool = when (context) {
            IconContext.ACCOUNT -> CategoryIcons.accountIcons
            IconContext.EXPENSE_CATEGORY, IconContext.INCOME_CATEGORY -> CategoryIcons.allIcons
        }

        val normalizedQuery = normalizeRaw(query)
        val foldedQuery = foldGerman(normalizedQuery)
        if (foldedQuery.length < 2) {
            return IconRecommendationResult(
                bestMatch = null,
                recommended = emptyList(),
                remaining = pool
            )
        }

        val tokens = foldedQuery.split(' ').filter { it.isNotBlank() }
        val compactQuery = foldedQuery.replace(" ", "")

        val scored = pool.mapNotNull { entry ->
            val score = scoreEntry(
                entry = entry,
                foldedQuery = foldedQuery,
                compactQuery = compactQuery,
                tokens = tokens,
                context = context
            )
            if (score >= MIN_MATCH_SCORE) entry to score else null
        }.sortedWith(
            compareByDescending<Pair<CategoryIcons.IconEntry, Int>> { it.second }
                .thenBy { pool.indexOf(it.first) }
        )

        val recommended = scored.take(maxRecommendations).map { it.first }
        val recKeys = recommended.map { it.key }.toSet()
        val remaining = pool.filter { it.key !in recKeys }

        return IconRecommendationResult(
            bestMatch = recommended.firstOrNull(),
            recommended = recommended,
            remaining = remaining
        )
    }

    private fun scoreEntry(
        entry: CategoryIcons.IconEntry,
        foldedQuery: String,
        compactQuery: String,
        tokens: List<String>,
        context: IconContext
    ): Int {
        val rawKeywords = buildList {
            add(entry.label)
            add(entry.key.replace('_', ' '))
            addAll(de.haushaltsbuch.expressive.i18n.L10n.iconLabelAliases(entry.key))
            keywordsByKey[entry.key]?.let { addAll(it) }
        }

        var bestKeywordScore = 0
        var matchedKeywordsCount = 0

        for (rawKeyword in rawKeywords) {
            val kw = foldGerman(normalizeRaw(rawKeyword))
            if (kw.isBlank()) continue
            val compactKw = kw.replace(" ", "")

            var kwScore = 0

            // 1. Exact full query match
            if (foldedQuery == kw || compactQuery == compactKw) {
                kwScore = maxOf(kwScore, 140)
            }

            // 2. Multi-word keyword contained in full query
            if (kw.contains(' ') && foldedQuery.contains(kw)) {
                kwScore = maxOf(kwScore, 118 + min(compactKw.length, 16))
            }

            // 3. Token-level matching
            val isGenericContainer = kw in genericContainerKeywords
            for (token in tokens) {
                if (token == kw || token == compactKw) {
                    val exactTokenScore = if (isGenericContainer && tokens.size > 1) 82 else 115
                    kwScore = maxOf(kwScore, exactTokenScore)
                } else if (token.length >= 2 && kw.startsWith(token) && (token.length >= 3 || kw.length <= 5)) {
                    val coverageBonus = ((token.length.toFloat() / kw.length.coerceAtLeast(1)) * 22f).toInt()
                    val prefixPenalty = if (isGenericContainer && tokens.size > 1) 18 else 0
                    kwScore = maxOf(kwScore, 74 + coverageBonus - prefixPenalty)
                } else if (kw.length >= 3 && token.contains(kw)) {
                    // German compound words e.g. "urlaubstopf" contains "urlaub", "handyvertrag" contains "handy"
                    val lengthBonus = min(kw.length * 3, 28)
                    val edgeBonus = if (token.startsWith(kw) || token.endsWith(kw)) 10 else 0
                    val compoundPenalty = if (isGenericContainer) 22 else 0
                    kwScore = maxOf(kwScore, 64 + lengthBonus + edgeBonus - compoundPenalty)
                } else if (token.length >= 3 && kw.contains(token)) {
                    kwScore = maxOf(kwScore, 50 + min(token.length * 2, 14))
                } else if (token.length >= 4 && !kw.contains(' ') && abs(token.length - kw.length) <= 2) {
                    val dist = levenshtein(token, kw, maxDist = 2)
                    if (dist == 1) {
                        kwScore = maxOf(kwScore, 62)
                    } else if (dist == 2 && token.length >= 7 && kw.length >= 7) {
                        kwScore = maxOf(kwScore, 48)
                    }
                }
            }

            // 4. Whole compact query compound fallback (e.g. "kranken versicherung" -> "krankenversicherung")
            if (kwScore < 64 && compactKw.length >= 4 && compactQuery.contains(compactKw)) {
                val compoundPenalty = if (isGenericContainer) 22 else 0
                kwScore = maxOf(kwScore, 62 + min(compactKw.length * 2, 24) - compoundPenalty)
            }

            if (kwScore >= MIN_MATCH_SCORE) {
                matchedKeywordsCount++
                if (kwScore > bestKeywordScore) {
                    bestKeywordScore = kwScore
                }
            }
        }

        if (bestKeywordScore < MIN_MATCH_SCORE) return 0

        val multiMatchBonus = min((matchedKeywordsCount - 1) * 6, 18)
        val contextBonus = when (context) {
            IconContext.INCOME_CATEGORY -> if (entry.key in incomePreferredKeys) 8 else 0
            IconContext.ACCOUNT -> if (entry.key in coreAccountKeys) 4 else 0
            IconContext.EXPENSE_CATEGORY -> if (entry.key == "other") -10 else 0
        }

        return bestKeywordScore + multiMatchBonus + contextBonus
    }

    private fun normalizeRaw(input: String): String {
        val sb = StringBuilder(input.length)
        var lastWasSpace = true
        for (ch in input.lowercase(Locale.GERMANY)) {
            if (ch.isLetterOrDigit()) {
                sb.append(ch)
                lastWasSpace = false
            } else if (!lastWasSpace) {
                sb.append(' ')
                lastWasSpace = true
            }
        }
        return sb.toString().trim()
    }

    private fun foldGerman(input: String): String {
        val sb = StringBuilder(input.length + 4)
        for (ch in input) {
            when (ch) {
                'ä' -> sb.append("ae")
                'ö' -> sb.append("oe")
                'ü' -> sb.append("ue")
                'ß' -> sb.append("ss")
                'é', 'è', 'ê' -> sb.append('e')
                'á', 'à', 'â' -> sb.append('a')
                'ó', 'ò', 'ô' -> sb.append('o')
                'ú', 'ù', 'û' -> sb.append('u')
                else -> sb.append(ch)
            }
        }
        return sb.toString()
    }

    private fun levenshtein(a: String, b: String, maxDist: Int): Int {
        if (abs(a.length - b.length) > maxDist) return maxDist + 1
        val prev = IntArray(b.length + 1) { it }
        val curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            var rowMin = i
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = minOf(
                    prev[j] + 1,
                    curr[j - 1] + 1,
                    prev[j - 1] + cost
                )
                if (curr[j] < rowMin) rowMin = curr[j]
            }
            if (rowMin > maxDist) return maxDist + 1
            System.arraycopy(curr, 0, prev, 0, b.length + 1)
        }
        return prev[b.length]
    }
}
