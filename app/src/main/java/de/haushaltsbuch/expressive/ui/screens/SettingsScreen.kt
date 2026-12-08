package de.haushaltsbuch.expressive.ui.screens

import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import de.haushaltsbuch.expressive.data.PrivacyScope
import de.haushaltsbuch.expressive.data.ThemeMode
import de.haushaltsbuch.expressive.ui.MainViewModel
import de.haushaltsbuch.expressive.ui.components.PrivacyMoneyText

@OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onBack: () -> Unit,
    onImportMmBackup: () -> Unit,
    onImportJson: () -> Unit,
    onExportJson: () -> Unit,
    onExportCsv: () -> Unit
) {
    val settings by viewModel.settings.collectAsState()
    val accounts by viewModel.accounts.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val recurring by viewModel.recurringPayments.collectAsState()

    var showClearConfirm by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Einstellungen", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Zurück")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Erscheinungsbild
            item {
                Text(
                    "Erscheinungsbild",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 6.dp)
                )
            }
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Material You Dynamische Farben", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "Farben automatisch an dein Hintergrundbild anpassen (aus = Forest-Theme)",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(12.dp))
                                Switch(
                                    checked = settings.dynamicColor,
                                    onCheckedChange = { enabled ->
                                        viewModel.updateSettings { it.copy(dynamicColor = enabled) }
                                    }
                                )
                            }
                            HorizontalDivider()
                        }

                        Text("Farbschema", style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                        ) {
                            ThemeMode.entries.forEachIndexed { idx, mode ->
                                val shapes = when (idx) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    ThemeMode.entries.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                                }
                                ToggleButton(
                                    checked = settings.themeMode == mode,
                                    onCheckedChange = { if (it) viewModel.updateSettings { s -> s.copy(themeMode = mode) } },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp),
                                    shapes = shapes,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Text(mode.labelDe, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                    }
                }
            }

            // Privatsphäre-Modus
            item {
                Text(
                    "Privatsphäre",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 6.dp, top = 4.dp)
                )
            }
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("Privatsphäre-Modus", style = MaterialTheme.typography.titleSmall)
                                    if (settings.hideBalances) {
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.primaryContainer
                                        ) {
                                            PrivacyMoneyText(
                                                cents = 123456L,
                                                currencyCode = settings.currencyCode,
                                                hideBalances = true,
                                                compactMask = false,
                                                scrambleSeed = 42,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    "Ersetzt sensible Zahlen durch zufällige Buchstaben im Hacker-Stil",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = settings.hideBalances,
                                onCheckedChange = { hide ->
                                    viewModel.updateSettings { it.copy(hideBalances = hide) }
                                }
                            )
                        }

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Schütteln zum Umschalten", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Handy schütteln, um den Kontostand sofort zu verschleiern oder wieder anzuzeigen",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = settings.shakeToHideEnabled,
                                onCheckedChange = { enabled ->
                                    viewModel.updateSettings { it.copy(shakeToHideEnabled = enabled) }
                                }
                            )
                        }

                        HorizontalDivider()

                        Text("Was wird verschleiert?", style = MaterialTheme.typography.titleSmall)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
                        ) {
                            PrivacyScope.entries.forEachIndexed { idx, scope ->
                                val shapes = when (idx) {
                                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                                    else -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                                }
                                ToggleButton(
                                    checked = settings.privacyScope == scope,
                                    onCheckedChange = {
                                        if (it) viewModel.updateSettings { s -> s.copy(privacyScope = scope) }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(40.dp),
                                    shapes = shapes,
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Text(scope.labelDe, maxLines = 1, softWrap = false)
                                }
                            }
                        }
                        Text(
                            text = when (settings.privacyScope) {
                                PrivacyScope.MAIN_BALANCE -> "Ersetzt den Hauptkontostand und Kontosalden; einzelne Ausgaben bleiben sichtbar."
                                PrivacyScope.ALL_AMOUNTS -> "Ersetzt alle Kontostände, Buchungen, Budgets und Diagrammwerte überall in der App."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        HorizontalDivider()

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Screenshots & App-Vorschau sperren", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Verhindert Screenshots und blendet Inhalte im App-Umschalter aus, solange der Privatsphäre-Modus aktiv ist",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Switch(
                                checked = settings.secureScreenInPrivacyMode,
                                onCheckedChange = { secure ->
                                    viewModel.updateSettings { it.copy(secureScreenInPrivacyMode = secure) }
                                }
                            )
                        }
                    }
                }
            }

            // Daten & Speicherung
            item {
                Text(
                    "Daten und Speicherung",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 6.dp, top = 4.dp)
                )
            }
            item {
                Card(
                    shape = RoundedCornerShape(26.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Column(modifier = Modifier.padding(vertical = 6.dp)) {
                        SettingsActionRow(
                            icon = Icons.Rounded.UploadFile,
                            title = "Backup (.mmbackup) importieren",
                            subtitle = "Original-Sicherheitskopie direkt aus Downloads laden",
                            onClick = onImportMmBackup
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsActionRow(
                            icon = Icons.Rounded.Backup,
                            title = "JSON-Sicherheitskopie erstellen",
                            subtitle = "Vollständige Kopie aller Daten als JSON speichern",
                            onClick = onExportJson
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsActionRow(
                            icon = Icons.Rounded.Restore,
                            title = "JSON-Sicherheitskopie wiederherstellen",
                            subtitle = "Gespeicherte JSON-Datei importieren",
                            onClick = onImportJson
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsActionRow(
                            icon = Icons.Rounded.TableChart,
                            title = "Buchungen als CSV exportieren",
                            subtitle = "Excel-kompatible Tabelle (Semikolon, UTF-8)",
                            onClick = onExportCsv
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsActionRow(
                            icon = Icons.Rounded.Refresh,
                            title = "Bilanz neu berechnen",
                            subtitle = "Kontostände exakt aus allen Buchungen & Transfers berechnen",
                            onClick = { viewModel.recalculateBalances() }
                        )
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                        SettingsActionRow(
                            icon = Icons.Rounded.DeleteForever,
                            title = "Alle Daten löschen",
                            subtitle = "Datenbank zurücksetzen und Standardkategorien laden",
                            tint = MaterialTheme.colorScheme.error,
                            onClick = { showClearConfirm = true }
                        )
                    }
                }
            }

            // Stats Card
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Datenbank-Status", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${accounts.size} Konten · ${categories.size} Kategorien · ${transactions.size} Buchungen · ${recurring.size} regelmäßige Zahlungen",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            "Haushaltsbuch Expressive · Material 3 Expressive",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                }
            }
        }
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Alle Daten löschen?") },
            text = { Text("Alle Konten, Buchungen und regelmäßigen Zahlungen werden unwiderruflich entfernt.") },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.clearAllData()
                        showClearConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) { Text("Löschen") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Abbrechen") }
            }
        )
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color = MaterialTheme.colorScheme.primary,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (tint == MaterialTheme.colorScheme.error) tint else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.width(6.dp))
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
