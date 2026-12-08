package de.haushaltsbuch.expressive.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalConfiguration
import de.haushaltsbuch.expressive.data.ChartGranularity
import de.haushaltsbuch.expressive.data.MatchReason
import de.haushaltsbuch.expressive.data.PeriodFilter
import de.haushaltsbuch.expressive.data.PrivacyScope
import de.haushaltsbuch.expressive.data.RecurringPeriod
import de.haushaltsbuch.expressive.data.ThemeMode
import de.haushaltsbuch.expressive.ui.components.ChartMode

@Composable
@ReadOnlyComposable
fun s(key: S, vararg args: Any): String {
    LocalConfiguration.current
    return L10n.get(key, *args)
}

@Composable
@ReadOnlyComposable
fun qty(count: Int, one: S, other: S): String {
    LocalConfiguration.current
    return L10n.qty(count, one, other)
}

@Composable
@ReadOnlyComposable
fun PeriodFilter.localizedLabel(): String {
    LocalConfiguration.current
    return L10n.period(this)
}

@Composable
@ReadOnlyComposable
fun RecurringPeriod.localizedLabel(): String {
    LocalConfiguration.current
    return L10n.recurring(this)
}

@Composable
@ReadOnlyComposable
fun ChartGranularity.localizedLabel(): String {
    LocalConfiguration.current
    return L10n.granularity(this)
}

@Composable
@ReadOnlyComposable
fun ThemeMode.localizedLabel(): String {
    LocalConfiguration.current
    return L10n.theme(this)
}

@Composable
@ReadOnlyComposable
fun PrivacyScope.localizedLabel(): String {
    LocalConfiguration.current
    return L10n.privacy(this)
}

@Composable
@ReadOnlyComposable
fun ChartMode.localizedLabel(): String {
    LocalConfiguration.current
    return L10n.chartMode(this)
}

@Composable
@ReadOnlyComposable
fun MatchReason.localizedLabel(): String {
    LocalConfiguration.current
    return L10n.matchReason(this)
}

@Composable
@ReadOnlyComposable
fun iconText(key: String, forAccount: Boolean = false): String {
    LocalConfiguration.current
    return L10n.iconLabel(key, forAccount)
}
