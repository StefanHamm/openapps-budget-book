package de.haushaltsbuch.expressive

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import de.haushaltsbuch.expressive.i18n.LocaleHelper
import de.haushaltsbuch.expressive.i18n.S
import de.haushaltsbuch.expressive.i18n.s
import androidx.lifecycle.viewmodel.compose.viewModel
import de.haushaltsbuch.expressive.data.TransactionItem
import de.haushaltsbuch.expressive.data.TransactionType
import de.haushaltsbuch.expressive.ui.MainViewModel
import de.haushaltsbuch.expressive.ui.components.LocalPrivacyScrambleSeed
import de.haushaltsbuch.expressive.ui.components.ShakeToToggleEffect
import de.haushaltsbuch.expressive.ui.screens.*
import de.haushaltsbuch.expressive.ui.theme.HaushaltsbuchTheme
import java.time.LocalDate
import kotlin.random.Random

enum class MainDestination(val labelKey: S, val icon: ImageVector) {
    OVERVIEW(S.NavHome, Icons.Rounded.DonutLarge),
    ACCOUNTS(S.NavAccounts, Icons.Rounded.AccountBalanceWallet),
    CHARTS(S.NavCharts, Icons.Rounded.BarChart),
    CATEGORIES(S.NavCategories, Icons.Rounded.GridView),
    PLANNING(S.NavPlanning, Icons.Rounded.EventRepeat)
}

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: MainViewModel = viewModel()
            val settings by viewModel.settings.collectAsState()
            val context = LocalContext.current

            LaunchedEffect(settings.language) {
                val desired = settings.language.tag
                val mismatch = LocaleHelper.storedTag(context) != desired
                if (mismatch) {
                    LocaleHelper.setTag(context, desired)
                    (context.applicationContext as? Application)?.let { LocaleHelper.apply(it) }
                }
                viewModel.localizeStoredDefaults()
                if (mismatch) {
                    (context as? Activity)?.recreate()
                }
            }

            LaunchedEffect(Unit) {
                val importName = intent?.getStringExtra("import_file")
                if (!importName.isNullOrBlank()) {
                    val file = java.io.File(getExternalFilesDir(null), importName)
                    if (file.exists()) {
                        viewModel.importMmBackupFile(file)
                    }
                    intent?.removeExtra("import_file")
                }
            }

            DisposableEffect(settings.hideBalances, settings.secureScreenInPrivacyMode) {
                if (settings.hideBalances && settings.secureScreenInPrivacyMode) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
                onDispose { }
            }

            HaushaltsbuchTheme(
                themeMode = settings.themeMode,
                dynamicColor = settings.dynamicColor
            ) {
                HaushaltsbuchApp(viewModel)
            }
        }
    }
}

@Composable
private fun HaushaltsbuchApp(viewModel: MainViewModel) {
    val accounts by viewModel.accounts.collectAsState()
    val categories by viewModel.categories.collectAsState()
    val transactions by viewModel.transactions.collectAsState()
    val settings by viewModel.settings.collectAsState()
    val selectedAccountUid by viewModel.selectedAccountUid.collectAsState()

    var currentTab by remember { mutableStateOf(MainDestination.OVERVIEW) }
    var showSettings by remember { mutableStateOf(false) }
    var showHistory by remember { mutableStateOf(false) }
    var historyCategoryFilter by remember { mutableStateOf<String?>(null) }

    var showTxEditor by remember { mutableStateOf(false) }
    var editorInitialType by remember { mutableStateOf(TransactionType.EXPENSE) }
    var editingTx by remember { mutableStateOf<TransactionItem?>(null) }

    BackHandler(enabled = showSettings || showHistory) {
        if (showSettings) {
            showSettings = false
        } else if (showHistory) {
            showHistory = false
            historyCategoryFilter = null
        }
    }

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collect { msg ->
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
        }
    }

    // Shake-to-toggle privacy mode across the entire app
    ShakeToToggleEffect(
        enabled = settings.shakeToHideEnabled,
        onShake = { viewModel.togglePrivacyMode(fromShake = true) }
    )

    // Static random seed refreshed once each time Privacy Mode is enabled
    var scrambleSeed by remember { mutableLongStateOf(Random.nextLong()) }
    LaunchedEffect(settings.hideBalances) {
        if (settings.hideBalances) {
            scrambleSeed = Random.nextLong()
        }
    }

    // SAF File Launchers
    val importMmLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importMmBackupUri(uri)
    }
    val importJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) viewModel.importJsonUri(uri)
    }
    val exportJsonLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) viewModel.exportJsonUri(uri)
    }
    val exportCsvLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) viewModel.exportCsvUri(uri)
    }

    CompositionLocalProvider(LocalPrivacyScrambleSeed provides scrambleSeed) {
    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (!showSettings && !showHistory) {
                Surface(
                    tonalElevation = 3.dp,
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer
                ) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer
                    ) {
                        MainDestination.entries.forEach { dest ->
                            val selected = currentTab == dest
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = dest },
                                icon = { Icon(dest.icon, contentDescription = s(dest.labelKey)) },
                                label = { Text(s(dest.labelKey), maxLines = 1) }
                            )
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(bottom = if (showSettings || showHistory) 0.dp else innerPadding.calculateBottomPadding().coerceAtMost(0.dp))
        ) {
            when {
                showSettings -> {
                    SettingsScreen(
                        viewModel = viewModel,
                        onBack = { showSettings = false },
                        onImportMmBackup = { importMmLauncher.launch(arrayOf("*/*")) },
                        onImportJson = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                        onExportJson = {
                            exportJsonLauncher.launch("Haushaltsbuch_Backup_${LocalDate.now()}.json")
                        },
                        onExportCsv = {
                            exportCsvLauncher.launch("Haushaltsbuch_Export_${LocalDate.now()}.csv")
                        }
                    )
                }
                showHistory -> {
                    TransactionHistoryScreen(
                        viewModel = viewModel,
                        initialCategoryUid = historyCategoryFilter,
                        onBack = {
                            showHistory = false
                            historyCategoryFilter = null
                        },
                        onEditTransaction = { tx ->
                            editingTx = tx
                            editorInitialType = tx.type
                            showTxEditor = true
                        }
                    )
                }
                else -> {
                    Crossfade(targetState = currentTab, label = "tabCrossfade") { tab ->
                        when (tab) {
                            MainDestination.OVERVIEW -> OverviewScreen(
                                viewModel = viewModel,
                                onOpenHistory = { catUid ->
                                    historyCategoryFilter = catUid
                                    showHistory = true
                                },
                                onOpenSettings = { showSettings = true },
                                onAddTransaction = { type ->
                                    editingTx = null
                                    editorInitialType = type
                                    showTxEditor = true
                                },
                                onRequestImportMmBackup = { importMmLauncher.launch(arrayOf("*/*")) }
                            )
                            MainDestination.ACCOUNTS -> AccountsScreen(viewModel = viewModel)
                            MainDestination.CHARTS -> ChartsScreen(viewModel = viewModel)
                            MainDestination.CATEGORIES -> CategoriesScreen(viewModel = viewModel)
                            MainDestination.PLANNING -> PlanningScreen(viewModel = viewModel)
                        }
                    }
                }
            }
        }
    }

    if (showTxEditor) {
        TransactionEditorSheet(
            initialType = editorInitialType,
            existing = editingTx,
            accounts = accounts,
            categories = categories,
            transactions = transactions,
            defaultAccountUid = selectedAccountUid,
            currencyCode = settings.currencyCode,
            onDismiss = {
                showTxEditor = false
                editingTx = null
            },
            onSave = { uid, type, amountCents, date, accountUid, categoryUid, comment ->
                viewModel.saveTransaction(uid, type, amountCents, date, accountUid, categoryUid, comment)
                showTxEditor = false
                editingTx = null
            },
            onDelete = { uid ->
                viewModel.deleteTransaction(uid)
                showTxEditor = false
                editingTx = null
            }
        )
    }
    }
}
