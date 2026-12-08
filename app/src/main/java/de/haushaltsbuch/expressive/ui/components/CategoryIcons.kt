package de.haushaltsbuch.expressive.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsBike
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

object CategoryIcons {

    data class IconEntry(
        val key: String,
        val label: String,
        val icon: ImageVector,
        val defaultColorArgb: Long = 0xFF68B145L
    )

    val colorPalette: List<Long> = listOf(
        0xFFF63B35L, // 0: Crimson Red
        0xFFE15195L, // 1: Berry Pink
        0xFFA883D6L, // 2: Soft Violet
        0xFF2F72CFL, // 3: Royal Blue
        0xFF4995E5L, // 4: Sky Blue
        0xFF42BAA8L, // 5: Mint Teal
        0xFF68B145L, // 6: Fresh Green
        0xFF9EBC8EL, // 7: Sage Olive
        0xFFF2B608L, // 8: Warm Amber
        0xFFFB8F37L, // 9: Tangerine
        0xFFEA6E18L, // 10: Burnt Orange
        0xFF898B88L  // 11: Slate Gray
    )

    private const val RED = 0xFFF63B35L
    private const val PINK = 0xFFE15195L
    private const val VIOLET = 0xFFA883D6L
    private const val ROYAL = 0xFF2F72CFL
    private const val SKY = 0xFF4995E5L
    private const val TEAL = 0xFF42BAA8L
    private const val GREEN = 0xFF68B145L
    private const val SAGE = 0xFF9EBC8EL
    private const val AMBER = 0xFFF2B608L
    private const val TANGERINE = 0xFFFB8F37L
    private const val ORANGE = 0xFFEA6E18L
    private const val GRAY = 0xFF898B88L

    val allIcons: List<IconEntry> = listOf(
        IconEntry("heart", "Gesundheit", Icons.Rounded.MonitorHeart, RED),
        IconEntry("purse", "Freizeit", Icons.Rounded.AccountBalanceWallet, TEAL),
        IconEntry("home", "Zuhause", Icons.Rounded.Home, TANGERINE),
        IconEntry("apartment", "Miete", Icons.Rounded.Apartment, ORANGE),
        IconEntry("cafe", "Café", Icons.Rounded.LocalCafe, VIOLET),
        IconEntry("bakery", "Bäckerei", Icons.Rounded.BakeryDining, AMBER),
        IconEntry("education", "Bildung", Icons.Rounded.School, SKY),
        IconEntry("book", "Bücher", Icons.AutoMirrored.Rounded.MenuBook, ROYAL),
        IconEntry("present", "Geschenke", Icons.Rounded.CardGiftcard, PINK),
        IconEntry("products", "Lebensmittel", Icons.Rounded.ShoppingBasket, GREEN),
        IconEntry("family", "Familie", Icons.Rounded.FamilyRestroom, AMBER),
        IconEntry("child", "Kinder", Icons.Rounded.ChildCare, PINK),
        IconEntry("sport", "Workout", Icons.Rounded.FitnessCenter, ORANGE),
        IconEntry("transport", "Verkehr", Icons.Rounded.DirectionsBus, ROYAL),
        IconEntry("train", "Bahn", Icons.Rounded.Train, ROYAL),
        IconEntry("bike", "Fahrrad", Icons.AutoMirrored.Rounded.DirectionsBike, TEAL),
        IconEntry("car", "Auto", Icons.Rounded.DirectionsCar, SKY),
        IconEntry("fuel", "Tanken", Icons.Rounded.LocalGasStation, ORANGE),
        IconEntry("other", "Andere", Icons.AutoMirrored.Rounded.HelpOutline, GRAY),
        IconEntry("pot", "Kochen", Icons.Rounded.SoupKitchen, TANGERINE),
        IconEntry("restaurant", "Restaurant", Icons.Rounded.Restaurant, RED),
        IconEntry("burger", "Fastfood", Icons.Rounded.LunchDining, ORANGE),
        IconEntry("beer", "Bar", Icons.Rounded.SportsBar, AMBER),
        IconEntry("clothes", "Klamotten", Icons.Rounded.Checkroom, PINK),
        IconEntry("shopping", "Shopping", Icons.Rounded.ShoppingBag, VIOLET),
        IconEntry("beauty", "Pflege", Icons.Rounded.ContentCut, PINK),
        IconEntry("pharmacy", "Apotheke", Icons.Rounded.Medication, RED),
        IconEntry("travels", "Reisen", Icons.Rounded.FlightTakeoff, SKY),
        IconEntry("beach", "Urlaub", Icons.Rounded.BeachAccess, TEAL),
        IconEntry("hotel", "Hotel", Icons.Rounded.Hotel, VIOLET),
        IconEntry("payment", "Service", Icons.Rounded.Payments, SAGE),
        IconEntry("prepaid", "Gehalt", Icons.Rounded.AttachMoney, ROYAL),
        IconEntry("work", "Arbeit", Icons.Rounded.Work, ROYAL),
        IconEntry("bank", "Bank", Icons.Rounded.AccountBalance, GREEN),
        IconEntry("cash", "Bargeld", Icons.Rounded.Payments, SAGE),
        IconEntry("euro", "Euro", Icons.Rounded.Euro, GREEN),
        IconEntry("credit_card", "Karte", Icons.Rounded.CreditCard, ROYAL),
        IconEntry("piggy_bank", "Sparen", Icons.Rounded.Savings, TEAL),
        IconEntry("emergency", "Notgroschen", Icons.Rounded.HealthAndSafety, RED),
        IconEntry("investments", "Depot", Icons.AutoMirrored.Rounded.TrendingUp, GREEN),
        IconEntry("crypto", "Krypto", Icons.Rounded.CurrencyBitcoin, AMBER),
        IconEntry("tax", "Steuern", Icons.AutoMirrored.Rounded.ReceiptLong, GRAY),
        IconEntry("phone", "Handy", Icons.Rounded.Smartphone, SKY),
        IconEntry("wifi", "Internet", Icons.Rounded.Wifi, ROYAL),
        IconEntry("tech", "Technik", Icons.Rounded.Laptop, GRAY),
        IconEntry("bolt", "Strom", Icons.Rounded.Bolt, AMBER),
        IconEntry("water", "Wasser", Icons.Rounded.WaterDrop, SKY),
        IconEntry("music", "Musik", Icons.Rounded.MusicNote, VIOLET),
        IconEntry("movie", "Kino", Icons.Rounded.Movie, PINK),
        IconEntry("gaming", "Gaming", Icons.Rounded.SportsEsports, VIOLET),
        IconEntry("pets", "Haustier", Icons.Rounded.Pets, TANGERINE),
        IconEntry("garden", "Garten", Icons.Rounded.Yard, GREEN),
        IconEntry("repair", "Werkzeug", Icons.Rounded.Build, GRAY),
        IconEntry("shield", "Versicherung", Icons.Rounded.VerifiedUser, ROYAL),
        IconEntry("subscriptions", "Abos", Icons.Rounded.Autorenew, VIOLET),
        IconEntry("donation", "Spende", Icons.Rounded.VolunteerActivism, PINK)
    )

    private val iconsByKey: Map<String, IconEntry> = allIcons.associateBy { it.key }

    val accountIcons: List<IconEntry> = listOf(
        "cash",
        "euro",
        "bank",
        "credit_card",
        "piggy_bank",
        "purse",
        "travels",
        "beach",
        "investments",
        "emergency",
        "home",
        "apartment",
        "present",
        "car",
        "tech",
        "crypto",
        "tax",
        "education",
        "family",
        "child",
        "shield",
        "heart",
        "shopping",
        "sport",
        "pets",
        "work"
    ).mapNotNull { key ->
        val base = iconsByKey[key] ?: return@mapNotNull null
        when (key) {
            "purse" -> base.copy(label = "Wallet")
            "travels" -> base.copy(label = "Reisen")
            "home" -> base.copy(label = "Haus")
            "present" -> base.copy(label = "Topf")
            else -> base
        }
    }

    fun resolve(key: String?): ImageVector {
        if (key == null) return Icons.AutoMirrored.Rounded.HelpOutline
        return iconsByKey[key.lowercase()]?.icon
            ?: allIcons.firstOrNull { it.key.equals(key, ignoreCase = true) }?.icon
            ?: when {
                key.contains("card", true) -> Icons.Rounded.CreditCard
                key.contains("bank", true) -> Icons.Rounded.AccountBalance
                key.contains("food", true) || key.contains("eat", true) -> Icons.Rounded.Restaurant
                key.contains("car", true) -> Icons.Rounded.DirectionsCar
                key.contains("euro", true) -> Icons.Rounded.Euro
                key.contains("dollar", true) -> Icons.Rounded.AttachMoney
                key.contains("gift", true) -> Icons.Rounded.CardGiftcard
                key.contains("piggy", true) || key.contains("safe", true) -> Icons.Rounded.Savings
                else -> Icons.Rounded.Category
            }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun expressiveBadgeShape(index: Int): Shape {
    val shapes = listOf(
        MaterialShapes.Circle,
        MaterialShapes.Cookie7Sided,
        MaterialShapes.Clover4Leaf,
        MaterialShapes.Oval,
        MaterialShapes.SoftBurst,
        MaterialShapes.Pill
    )
    return shapes[kotlin.math.abs(index) % shapes.size].toShape()
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveCategoryBadge(
    iconKey: String,
    colorArgb: Long,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    iconSize: Dp = 24.dp,
    useExpressivePolygon: Boolean = false,
    shapeSeed: Int = 0,
    animateChanges: Boolean = false
) {
    val shape = if (useExpressivePolygon) {
        when (kotlin.math.abs(shapeSeed) % 4) {
            0 -> MaterialShapes.Circle.toShape()
            1 -> MaterialShapes.Cookie9Sided.toShape()
            2 -> MaterialShapes.SoftBurst.toShape()
            else -> MaterialShapes.Clover4Leaf.toShape()
        }
    } else {
        MaterialShapes.Circle.toShape()
    }

    val targetColor = Color(colorArgb)
    val backgroundColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = if (animateChanges) 220 else 0),
        label = "badge_bg_color"
    )

    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(if (animateChanges) backgroundColor else targetColor),
        contentAlignment = Alignment.Center
    ) {
        if (animateChanges) {
            AnimatedContent(
                targetState = iconKey,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.78f, animationSpec = tween(180)))
                        .togetherWith(fadeOut(tween(120)))
                },
                label = "badge_icon_anim"
            ) { key ->
                Icon(
                    imageVector = CategoryIcons.resolve(key),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(iconSize)
                )
            }
        } else {
            Icon(
                imageVector = CategoryIcons.resolve(iconKey),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}
