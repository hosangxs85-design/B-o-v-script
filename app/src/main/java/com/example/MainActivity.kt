package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.security.SecurityNotifier
import com.example.ui.components.AiAssistantSheet
import com.example.ui.components.FloatingAiBubble
import com.example.ui.screens.AlertsScreen
import com.example.ui.screens.AppCheckScreen
import com.example.ui.screens.CheckHubScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LinkScanScreen
import com.example.ui.screens.LostPhoneScreen
import com.example.ui.screens.MessageScanScreen
import com.example.ui.screens.MyDeviceScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.PhoneScanScreen
import com.example.ui.screens.ProtectionSetupScreen
import com.example.ui.screens.QrScannerScreen
import com.example.ui.screens.ReportScamScreen
import com.example.ui.screens.SafeBrowserScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SosScamScreen
import com.example.ui.screens.TransferCheckScreen
import com.example.ui.theme.SecGuardTheme
import com.example.viewmodel.SecGuardViewModel

private object Routes {
    const val HOME = "home"
    const val CHECK = "check"
    const val DEVICE = "device"
    const val ALERTS = "alerts"
    const val MESSAGE_SCAN = "message_scan"
    const val PHONE_SCAN = "phone_scan"
    const val LINK_SCAN = "link_scan"
    const val QR_SCAN = "qr_scan"
    const val TRANSFER_CHECK = "transfer_check"
    const val APP_CHECK = "app_check"
    const val SOS_SCAM = "sos_scam"
    const val REPORT_SCAM = "report_scam"
    const val LOST_PHONE = "lost_phone"
    const val SETTINGS = "settings"
    const val PROTECTION_SETUP = "protection_setup"
}

private data class BottomTab(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

class MainActivity : ComponentActivity() {
    private val viewModel: SecGuardViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        SecurityNotifier.ensureChannel(this)
        handleShareIntent(intent)

        setContent {
            val isLoaded by viewModel.isSettingsLoaded.collectAsStateWithLifecycle()
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            SecGuardTheme(
                themeMode = settings.themeMode,
                largeText = settings.largeText,
            ) {
                when {
                    !isLoaded -> Surface(
                        modifier = Modifier.fillMaxSize(),
                        color = MaterialTheme.colorScheme.background,
                    ) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                    !settings.onboardingCompleted -> OnboardingScreen(
                        onFinished = { viewModel.completeOnboarding() },
                    )
                    else -> SecGuardApp(viewModel = viewModel)
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShareIntent(intent)
    }

    private fun handleShareIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val shared = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!shared.isNullOrBlank()) {
                viewModel.handleIncomingShareText(shared)
            }
        }
    }
}

@Composable
private fun SecGuardApp(viewModel: SecGuardViewModel) {
    val navController = rememberNavController()
    val lifecycleOwner = LocalLifecycleOwner.current
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.HOME

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val isGuardRunning by viewModel.isGuardRunning.collectAsStateWithLifecycle()
    val clipboardDetected by viewModel.clipboardDetectedText.collectAsStateWithLifecycle()
    val protectionScore by viewModel.protectionScore.collectAsStateWithLifecycle()
    val activeLayersCount by viewModel.activeLayersCount.collectAsStateWithLifecycle()
    val blacklistEntries by viewModel.blacklistEntries.collectAsStateWithLifecycle()
    val alerts by viewModel.alerts.collectAsStateWithLifecycle()
    val recentScans by viewModel.recentScans.collectAsStateWithLifecycle()
    val cleanRecords by viewModel.cleanRecords.collectAsStateWithLifecycle()
    val deviceAudit by viewModel.deviceAudit.collectAsStateWithLifecycle()
    val isScanningDevice by viewModel.isScanningDevice.collectAsStateWithLifecycle()
    val scanProgress by viewModel.scanProgress.collectAsStateWithLifecycle()
    val scanStatusText by viewModel.scanStatusText.collectAsStateWithLifecycle()
    val lastCleanSummary by viewModel.lastCleanSummary.collectAsStateWithLifecycle()
    val activeReport by viewModel.activeReport.collectAsStateWithLifecycle()
    val aiExplanation by viewModel.aiExplanation.collectAsStateWithLifecycle()
    val isAiExplaining by viewModel.isAiExplaining.collectAsStateWithLifecycle()
    val aiChatMessages by viewModel.aiChatMessages.collectAsStateWithLifecycle()
    val isAiReplying by viewModel.isAiReplying.collectAsStateWithLifecycle()
    val sharedIncoming by viewModel.sharedIncomingText.collectAsStateWithLifecycle()

    var pendingLinkUrl by remember { mutableStateOf<String?>(null) }
    var pendingMessageText by remember { mutableStateOf<String?>(null) }
    var safeBrowserUrl by remember { mutableStateOf<String?>(null) }
    var showAiSheet by remember { mutableStateOf(false) }

    val unreadAlertCount = remember(alerts) { alerts.count { !it.isResolved } }

    // Automatically inspect clipboard & refresh device posture whenever app returns to foreground
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDeviceAudit()
                viewModel.checkClipboardOnResume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Route shared text straight into Link or Message scanner
    LaunchedEffect(sharedIncoming) {
        val text = viewModel.consumeIncomingShareText()
        if (!text.isNullOrBlank()) {
            val trimmed = text.trim()
            if ((trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) && !trimmed.contains(" ")) {
                pendingLinkUrl = trimmed
                navController.navigate(Routes.LINK_SCAN)
            } else {
                pendingMessageText = trimmed
                navController.navigate(Routes.MESSAGE_SCAN)
            }
        }
    }

    val tabs = remember {
        listOf(
            BottomTab(Routes.HOME, "Trang chủ", Icons.Rounded.Home, Icons.Outlined.Home, "tab_home"),
            BottomTab(Routes.CHECK, "Kiểm tra", Icons.Rounded.Search, Icons.Outlined.Search, "tab_check"),
            BottomTab(Routes.DEVICE, "Máy của tôi", Icons.Rounded.PhoneAndroid, Icons.Outlined.PhoneAndroid, "tab_device"),
            BottomTab(Routes.ALERTS, "Cảnh báo", Icons.Rounded.Notifications, Icons.Outlined.Notifications, "tab_alerts"),
        )
    }

    val showBottomBar = currentRoute in tabs.map { it.route } && safeBrowserUrl == null

    if (safeBrowserUrl != null) {
        Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
            ) {
                SafeBrowserScreen(
                    initialUrl = safeBrowserUrl!!,
                    strictMonitor = settings.safeBrowserStrictMonitor,
                    onBlockDomain = { dom -> viewModel.addBlacklistDomain(dom, "Chặn từ Trình duyệt giám sát") },
                    onClose = { safeBrowserUrl = null },
                )
            }
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showBottomBar) {
                    NavigationBar(
                        windowInsets = WindowInsets.navigationBars,
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        tabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = {
                                    if (tab.route == Routes.ALERTS && unreadAlertCount > 0) {
                                        BadgedBox(
                                            badge = {
                                                Badge {
                                                    Text(if (unreadAlertCount > 99) "99+" else "$unreadAlertCount")
                                                }
                                            },
                                        ) {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label,
                                            )
                                        }
                                    } else {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label,
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        maxLines = 1,
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag(tab.testTag),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            NavHost(
                navController = navController,
                startDestination = Routes.HOME,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                composable(Routes.HOME) {
                    HomeScreen(
                        protectionScore = protectionScore,
                        activeLayersCount = activeLayersCount,
                        autoBlockEnabled = settings.autoBlockBlacklist,
                        strictBrowserEnabled = settings.safeBrowserStrictMonitor,
                        isGuardRunning = isGuardRunning || settings.backgroundGuardEnabled,
                        autoCleanDays = settings.autoCleanIntervalDays,
                        lastCleanTimestamp = settings.lastCleanTimestamp,
                        clipboardDetectedText = clipboardDetected,
                        blacklistCount = blacklistEntries.size,
                        alertCount = unreadAlertCount,
                        recentScans = recentScans,
                        onScanClipboardText = { text ->
                            viewModel.dismissClipboardAlert()
                            val trimmed = text.trim()
                            if ((trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) && !trimmed.contains(" ")) {
                                pendingLinkUrl = trimmed
                                navController.navigate(Routes.LINK_SCAN)
                            } else if (trimmed.replace(Regex("[\\s.\\-()]"), "").matches(Regex("""\+?\d{8,14}"""))) {
                                navController.navigate(Routes.PHONE_SCAN)
                                viewModel.scanPhone(trimmed)
                            } else {
                                pendingMessageText = trimmed
                                navController.navigate(Routes.MESSAGE_SCAN)
                            }
                        },
                        onDismissClipboard = { viewModel.dismissClipboardAlert() },
                        onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                        onOpenProtectionSetup = { navController.navigate(Routes.PROTECTION_SETUP) },
                        onOpenMessageScan = { pendingMessageText = null; navController.navigate(Routes.MESSAGE_SCAN) },
                        onOpenPhoneScan = { navController.navigate(Routes.PHONE_SCAN) },
                        onOpenLinkScan = { pendingLinkUrl = null; navController.navigate(Routes.LINK_SCAN) },
                        onOpenQrScan = { navController.navigate(Routes.QR_SCAN) },
                        onOpenTransferCheck = { navController.navigate(Routes.TRANSFER_CHECK) },
                        onOpenAppCheck = { navController.navigate(Routes.APP_CHECK) },
                        onOpenAiAssistant = { showAiSheet = true },
                        onQuickScanDevice = {
                            navController.navigate(Routes.DEVICE)
                            viewModel.runDeviceSecurityScanAndClean(clearCache = true)
                        },
                    )
                }

                composable(Routes.CHECK) {
                    CheckHubScreen(
                        blacklistEntries = blacklistEntries,
                        onOpenMessageScan = { pendingMessageText = null; navController.navigate(Routes.MESSAGE_SCAN) },
                        onOpenPhoneScan = { navController.navigate(Routes.PHONE_SCAN) },
                        onOpenLinkScan = { pendingLinkUrl = null; navController.navigate(Routes.LINK_SCAN) },
                        onOpenQrScan = { navController.navigate(Routes.QR_SCAN) },
                        onOpenTransferCheck = { navController.navigate(Routes.TRANSFER_CHECK) },
                        onOpenAppCheck = { navController.navigate(Routes.APP_CHECK) },
                        onOpenSosScam = { navController.navigate(Routes.SOS_SCAM) },
                        onOpenReportScam = { navController.navigate(Routes.REPORT_SCAM) },
                        onOpenLostPhone = { navController.navigate(Routes.LOST_PHONE) },
                        onAddBlacklistPhone = { viewModel.addBlacklistPhone(it) },
                        onAddBlacklistDomain = { viewModel.addBlacklistDomain(it, "Tên miền chặn thủ công") },
                        onRemoveBlacklist = { viewModel.removeBlacklist(it) },
                    )
                }

                composable(Routes.DEVICE) {
                    MyDeviceScreen(
                        audit = deviceAudit,
                        isScanning = isScanningDevice,
                        scanProgress = scanProgress,
                        scanStatusText = scanStatusText,
                        lastCleanSummary = lastCleanSummary,
                        autoCleanDays = settings.autoCleanIntervalDays,
                        cleanRecords = cleanRecords,
                        onRefreshAudit = { viewModel.refreshDeviceAudit() },
                        onRunScanAndClean = { viewModel.runDeviceSecurityScanAndClean(clearCache = true) },
                        onChangeAutoCleanDays = { viewModel.setAutoCleanIntervalDays(it) },
                    )
                }

                composable(Routes.ALERTS) {
                    AlertsScreen(
                        alerts = alerts,
                        onMarkResolved = { viewModel.markAlertResolved(it) },
                        onDeleteAlert = { viewModel.deleteAlert(it) },
                        onClearAll = { viewModel.clearAllAlerts() },
                    )
                }

                composable(Routes.MESSAGE_SCAN) {
                    MessageScanScreen(
                        initialText = pendingMessageText,
                        activeReport = activeReport,
                        aiExplanation = aiExplanation,
                        isAiExplaining = isAiExplaining,
                        aiSetupNotice = viewModel.aiRepository.setupNotice,
                        onScanMessage = { viewModel.scanMessage(it) },
                        onBlockDomain = { viewModel.addBlacklistDomain(it, "Link độc trong tin nhắn") },
                        onOpenSafeBrowser = { safeBrowserUrl = it },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.PHONE_SCAN) {
                    PhoneScanScreen(
                        activeReport = activeReport,
                        aiExplanation = aiExplanation,
                        isAiExplaining = isAiExplaining,
                        aiSetupNotice = viewModel.aiRepository.setupNotice,
                        onScanPhone = { viewModel.scanPhone(it) },
                        onBlockPhone = { viewModel.addBlacklistPhone(it, "Chặn từ kiểm tra số lạ") },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.LINK_SCAN) {
                    LinkScanScreen(
                        initialUrl = pendingLinkUrl,
                        activeReport = activeReport,
                        aiExplanation = aiExplanation,
                        isAiExplaining = isAiExplaining,
                        aiSetupNotice = viewModel.aiRepository.setupNotice,
                        onScanUrl = { viewModel.scanUrl(it) },
                        onBlockDomain = { viewModel.addBlacklistDomain(it, "Trang web nghi lừa đảo") },
                        onOpenSafeBrowser = { safeBrowserUrl = it },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.QR_SCAN) {
                    QrScannerScreen(
                        activeReport = activeReport,
                        aiExplanation = aiExplanation,
                        isAiExplaining = isAiExplaining,
                        aiSetupNotice = viewModel.aiRepository.setupNotice,
                        onScanQr = { viewModel.scanQr(it) },
                        onBlockDomain = { viewModel.addBlacklistDomain(it, "Chặn từ mã QR nguy hiểm") },
                        onOpenSafeBrowser = { safeBrowserUrl = it },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.TRANSFER_CHECK) {
                    TransferCheckScreen(
                        onOpenSos = { navController.navigate(Routes.SOS_SCAM) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.APP_CHECK) {
                    AppCheckScreen(
                        activeReport = activeReport,
                        aiExplanation = aiExplanation,
                        isAiExplaining = isAiExplaining,
                        aiSetupNotice = viewModel.aiRepository.setupNotice,
                        onScanApp = { viewModel.scanApp(it) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.SOS_SCAM) {
                    SosScamScreen(
                        onOpenAppCheck = { navController.navigate(Routes.APP_CHECK) },
                        onOpenReport = { navController.navigate(Routes.REPORT_SCAM) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.REPORT_SCAM) {
                    ReportScamScreen(onBack = { navController.popBackStack() })
                }

                composable(Routes.LOST_PHONE) {
                    LostPhoneScreen(onBack = { navController.popBackStack() })
                }

                composable(Routes.SETTINGS) {
                    SettingsScreen(
                        settings = settings,
                        isGuardRunning = isGuardRunning,
                        aiSetupNotice = viewModel.aiRepository.setupNotice,
                        onSetThemeMode = { viewModel.setThemeMode(it) },
                        onSetLargeText = { viewModel.setLargeText(it) },
                        onSetBackgroundGuard = { viewModel.setBackgroundGuardEnabled(it) },
                        onSetAutoStartOnBoot = { viewModel.setAutoStartOnBoot(it) },
                        onSetAutoForwardSafeLinks = { viewModel.setAutoForwardSafeLinks(it) },
                        onSetAutoCheckClipboard = { viewModel.setAutoCheckClipboard(it) },
                        onSetAutoBlockBlacklist = { viewModel.setAutoBlockBlacklist(it) },
                        onSetBlockInternational = { viewModel.setBlockInternationalCalls(it) },
                        onSetWarnNewApps = { viewModel.setWarnNewApps(it) },
                        onSetStrictBrowser = { viewModel.setSafeBrowserStrictMonitor(it) },
                        onSetFloatingAiBubble = { viewModel.setFloatingAiBubbleEnabled(it) },
                        onSetNotifications = { viewModel.setNotificationsEnabled(it) },
                        onBack = { navController.popBackStack() },
                    )
                }

                composable(Routes.PROTECTION_SETUP) {
                    ProtectionSetupScreen(
                        settings = settings,
                        isGuardRunning = isGuardRunning,
                        onSetBackgroundGuard = { viewModel.setBackgroundGuardEnabled(it) },
                        onSetAutoForwardSafeLinks = { viewModel.setAutoForwardSafeLinks(it) },
                        onSetAutoCheckClipboard = { viewModel.setAutoCheckClipboard(it) },
                        onSetAutoBlockBlacklist = { viewModel.setAutoBlockBlacklist(it) },
                        onSetNotifications = { viewModel.setNotificationsEnabled(it) },
                        onSetStrictBrowser = { viewModel.setSafeBrowserStrictMonitor(it) },
                        onSetFloatingAiBubble = { viewModel.setFloatingAiBubbleEnabled(it) },
                        onBack = { navController.popBackStack() },
                    )
                }
            }
        }

        if (settings.floatingAiBubbleEnabled && !showAiSheet) {
            FloatingAiBubble(
                protectionScore = protectionScore,
                onClick = { showAiSheet = true },
            )
        }
    }

    if (showAiSheet) {
        AiAssistantSheet(
            messages = aiChatMessages,
            isReplying = isAiReplying,
            setupNotice = viewModel.aiRepository.setupNotice,
            protectionScore = protectionScore,
            blacklistCount = blacklistEntries.size,
            alertCount = alerts.size,
            onSendMessage = { msg, onReply -> viewModel.sendAiMessage(msg, onReply) },
            onDismiss = { showAiSheet = false },
        )
    }
}
