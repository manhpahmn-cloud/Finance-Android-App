package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.TransactionEntity
import com.example.data.model.AiProviderPriority
import com.example.service.BankNotificationListenerService
import com.example.ui.components.AddEditTransactionSheet
import com.example.ui.components.QuickAddSpeedDialFab
import com.example.ui.components.SettingsDialog
import com.example.ui.components.SmartAiInputSheet
import com.example.ui.screens.AiCoachScreen
import com.example.ui.screens.BudgetsGoalsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.TransactionsScreen
import com.example.ui.theme.FinanceTheme
import com.example.ui.theme.TaiChinhAiTheme
import com.example.util.configureAppCheck
import com.example.viewmodel.FinanceViewModel

enum class AppTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    DASHBOARD("dashboard", "Tổng quan", Icons.Rounded.Dashboard, Icons.Outlined.Dashboard),
    TRANSACTIONS("transactions", "Giao dịch", Icons.Rounded.ReceiptLong, Icons.Outlined.ReceiptLong),
    BUDGETS("budgets", "Ngân sách", Icons.Rounded.PieChart, Icons.Outlined.PieChart),
    AI_COACH("ai_coach", "Trợ lý AI", Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent BEFORE Compose UI or ViewModels.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            val viewModel: FinanceViewModel = viewModel()
            val isDarkMode by viewModel.isDarkMode.collectAsStateWithLifecycle()

            LaunchedEffect(isDarkMode) {
                enableEdgeToEdge(
                    statusBarStyle = if (isDarkMode) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    },
                    navigationBarStyle = if (isDarkMode) {
                        SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT
                        )
                    }
                )
            }

            TaiChinhAiTheme(darkTheme = isDarkMode) {
                TaiChinhAiApp(
                    viewModel = viewModel,
                    isDarkMode = isDarkMode
                )
            }
        }
    }
}

@Composable
fun TaiChinhAiApp(
    viewModel: FinanceViewModel,
    isDarkMode: Boolean
) {
    val context = LocalContext.current
    val financeColors = FinanceTheme.colors
    var currentTab by rememberSaveable { mutableStateOf(AppTab.DASHBOARD) }
    var showAddEditSheet by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }
    var showSmartAiSheet by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var isFabExpanded by remember { mutableStateOf(false) }

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val aiSettings by viewModel.aiSettings.collectAsStateWithLifecycle()
    val transactions by viewModel.transactions.collectAsStateWithLifecycle()
    val budgetProgress by viewModel.budgetProgressList.collectAsStateWithLifecycle()
    val goals by viewModel.goals.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val recurringTransactions by viewModel.recurringTransactions.collectAsStateWithLifecycle()
    val pendingNotifications by viewModel.pendingNotifications.collectAsStateWithLifecycle()
    val smartParseState by viewModel.smartParseState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val backupJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                val json = viewModel.buildJsonBackup()
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    }
                    snackbarHostState.showSnackbar("Đã sao lưu JSON thành công")
                }.onFailure {
                    snackbarHostState.showSnackbar("Không thể ghi file sao lưu")
                }
            }
        }
    }

    val restoreJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            coroutineScope.launch {
                runCatching {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                }.getOrNull()?.let { content ->
                    viewModel.restoreFromJsonBackup(content)
                }
            }
        }
    }
    val healthCheckState by viewModel.healthCheckState.collectAsStateWithLifecycle()
    val streamingReply by viewModel.streamingReply.collectAsStateWithLifecycle()
    val isChatSending by viewModel.isChatSending.collectAsStateWithLifecycle()
    val chatError by viewModel.chatError.collectAsStateWithLifecycle()
    val feedbackMsg by viewModel.userFeedbackMessage.collectAsStateWithLifecycle()

    LaunchedEffect(feedbackMsg) {
        feedbackMsg?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedbackMessage()
        }
    }

    // Collapse FAB when leaving tabs that show it
    LaunchedEffect(currentTab) {
        isFabExpanded = false
    }

    // Back from secondary tabs returns to Dashboard
    BackHandler(enabled = isFabExpanded || currentTab != AppTab.DASHBOARD) {
        if (isFabExpanded) {
            isFabExpanded = false
        } else {
            currentTab = AppTab.DASHBOARD
        }
    }

    val exportCsvAction: () -> Unit = {
        val csvContent = viewModel.buildCsvExport()
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_SUBJECT, "Bao_cao_giao_dich_Tai_Chinh_AI.csv")
            putExtra(Intent.EXTRA_TEXT, csvContent)
        }
        context.startActivity(Intent.createChooser(sendIntent, "Xuất dữ liệu giao dịch CSV"))
    }

    if (showAddEditSheet) {
        AddEditTransactionSheet(
            editing = editingTransaction,
            onDismiss = {
                showAddEditSheet = false
                editingTransaction = null
            },
            onSave = { id, amt, type, cat, pm, note, dateMillis ->
                viewModel.addOrUpdateTransaction(id, amt, type, cat, pm, note, dateMillis)
            },
            onDelete = { tx ->
                viewModel.deleteTransaction(tx)
            }
        )
    }

    if (showSmartAiSheet) {
        SmartAiInputSheet(
            state = smartParseState,
            onParseText = viewModel::parseTextWithAi,
            onParseReceipt = viewModel::parseReceiptWithAi,
            onToggleDraft = viewModel::toggleDraftSelection,
            onUpdateDraft = viewModel::updateDraft,
            onSaveSelected = viewModel::saveParsedDrafts,
            onResetState = viewModel::resetSmartParseState,
            onDismiss = { showSmartAiSheet = false }
        )
    }

    if (showSettingsDialog) {
        val isNotifEnabled = BankNotificationListenerService.isNotificationListenerEnabled(context)
        SettingsDialog(
            isDarkMode = isDarkMode,
            aiSettings = aiSettings,
            isNotifListenerEnabled = isNotifEnabled,
            onOpenNotifListenerSettings = {
                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
            },
            onToggleDarkMode = viewModel::toggleDarkMode,
            onSaveAiSettings = viewModel::saveAiSettings,
            onExportCsv = exportCsvAction,
            onBackupJson = {
                backupJsonLauncher.launch("TaiChinhAI_Backup.json")
            },
            onRestoreJson = {
                restoreJsonLauncher.launch(arrayOf("application/json", "text/plain", "*/*"))
            },
            onResetDemoData = viewModel::resetDemoData,
            onClearAllData = viewModel::clearAllData,
            onDismiss = { showSettingsDialog = false }
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val useNavRail = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            containerColor = MaterialTheme.colorScheme.background,
            floatingActionButton = {
                if (currentTab == AppTab.DASHBOARD || currentTab == AppTab.TRANSACTIONS) {
                    QuickAddSpeedDialFab(
                        expanded = isFabExpanded,
                        onToggleExpanded = { isFabExpanded = !isFabExpanded },
                        onAddManual = {
                            editingTransaction = null
                            showAddEditSheet = true
                        },
                        onAddWithAi = {
                            viewModel.resetSmartParseState()
                            showSmartAiSheet = true
                        }
                    )
                }
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars,
                        tonalElevation = 0.dp
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val activeColor = if (tab == AppTab.AI_COACH) financeColors.aiAccent else financeColors.income
                            val showAlertBadge = tab == AppTab.BUDGETS && dashboardState.budgetAlertsCount > 0
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (showAlertBadge) {
                                                Badge(containerColor = financeColors.expense) {
                                                    Text("${dashboardState.budgetAlertsCount}")
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = activeColor,
                                    selectedTextColor = activeColor,
                                    indicatorColor = activeColor.copy(alpha = 0.14f)
                                ),
                                modifier = Modifier.testTag("nav_${tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val activeColor = if (tab == AppTab.AI_COACH) financeColors.aiAccent else financeColors.income
                            val showAlertBadge = tab == AppTab.BUDGETS && dashboardState.budgetAlertsCount > 0
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (showAlertBadge) {
                                                Badge(containerColor = financeColors.expense) {
                                                    Text("${dashboardState.budgetAlertsCount}")
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = activeColor,
                                    selectedTextColor = activeColor,
                                    indicatorColor = activeColor.copy(alpha = 0.14f)
                                ),
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = {
                            val movingRight = targetState.ordinal > initialState.ordinal
                            val slideEnter = slideInHorizontally(
                                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                                initialOffsetX = { fullWidth -> if (movingRight) fullWidth / 12 else -fullWidth / 12 }
                            )
                            val slideExit = slideOutHorizontally(
                                animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
                                targetOffsetX = { fullWidth -> if (movingRight) -fullWidth / 18 else fullWidth / 18 }
                            )
                            (fadeIn(tween(220)) + slideEnter)
                                .togetherWith(fadeOut(tween(150)) + slideExit)
                        },
                        modifier = Modifier.widthIn(max = 960.dp).fillMaxSize(),
                        label = "tab_transition"
                    ) { tab ->
                        when (tab) {
                            AppTab.DASHBOARD -> DashboardScreen(
                                state = dashboardState,
                                healthCheckState = healthCheckState,
                                isDarkMode = isDarkMode,
                                onToggleDarkMode = viewModel::toggleDarkMode,
                                onOpenSettings = { showSettingsDialog = true },
                                onAddTransactionClick = {
                                    editingTransaction = null
                                    showAddEditSheet = true
                                },
                                onSmartAiInputClick = {
                                    viewModel.resetSmartParseState()
                                    showSmartAiSheet = true
                                },
                                onAnalyzeHealthClick = viewModel::generateAiHealthCheck,
                                onViewAllTransactions = { currentTab = AppTab.TRANSACTIONS },
                                onTransactionClick = { tx ->
                                    editingTransaction = tx
                                    showAddEditSheet = true
                                },
                                onPreviousMonth = viewModel::selectPreviousMonth,
                                onNextMonth = viewModel::selectNextMonth
                            )

                            AppTab.TRANSACTIONS -> TransactionsScreen(
                                transactions = transactions,
                                pendingNotifications = pendingNotifications,
                                onConfirmPending = viewModel::confirmPendingNotification,
                                onDismissPending = viewModel::dismissPendingNotification,
                                onConfirmAllPending = viewModel::confirmAllPendingNotifications,
                                onAddClick = {
                                    editingTransaction = null
                                    showAddEditSheet = true
                                },
                                onSmartAiClick = {
                                    viewModel.resetSmartParseState()
                                    showSmartAiSheet = true
                                },
                                onExportCsv = exportCsvAction,
                                onTransactionClick = { tx ->
                                    editingTransaction = tx
                                    showAddEditSheet = true
                                }
                            )

                            AppTab.BUDGETS -> BudgetsGoalsScreen(
                                budgets = budgetProgress,
                                goals = goals,
                                recurringTransactions = recurringTransactions,
                                onUpsertBudget = viewModel::upsertBudget,
                                onDeleteBudget = viewModel::deleteBudget,
                                onSaveGoal = viewModel::saveGoal,
                                onContributeGoal = viewModel::contributeToGoal,
                                onDeleteGoal = viewModel::deleteGoal,
                                onAddRecurring = viewModel::addRecurringTransaction,
                                onToggleRecurring = viewModel::toggleRecurringEnabled,
                                onDeleteRecurring = viewModel::deleteRecurringTransaction
                            )

                            AppTab.AI_COACH -> AiCoachScreen(
                                messages = chatMessages,
                                streamingReply = streamingReply,
                                isSending = isChatSending,
                                errorMessage = chatError,
                                onSendMessage = viewModel::sendChatMessage,
                                onClearHistory = viewModel::clearChatHistory,
                                aiProviderLabel = when {
                                    aiSettings.priority == AiProviderPriority.BACKUP_FIRST && aiSettings.hasBackupProvider ->
                                        aiSettings.backupModel
                                    aiSettings.hasGeminiApiKey ->
                                        "Gemini REST"
                                    aiSettings.hasBackupProvider ->
                                        "Firebase + Backup"
                                    else ->
                                        "Firebase AI"
                                },
                                onQuickAddTransaction = { amt, type, cat, pm, note ->
                                    viewModel.addOrUpdateTransaction(
                                        existingId = null,
                                        amount = amt,
                                        type = type,
                                        category = cat,
                                        paymentMethod = pm,
                                        note = note,
                                        dateMillis = System.currentTimeMillis()
                                    )
                                }
                            )
                        }
                    }
                }
            }
                AnimatedVisibility(
                    visible = isFabExpanded,
                    enter = fadeIn(tween(180)),
                    exit = fadeOut(tween(140))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.32f))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = { isFabExpanded = false }
                            )
                    )
                }
            }
        }
    }
}
