package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiChatMessage
import com.example.ai.AiSecurityRepository
import com.example.ai.AiThreatExplanation
import com.example.ai.PlaceholderAiSecurityRepository
import com.example.data.AlertType
import com.example.data.BlacklistEntry
import com.example.data.BlacklistType
import com.example.data.CleanRecord
import com.example.data.PreferencesRepository
import com.example.data.ScanRecord
import com.example.data.SecGuardDatabase
import com.example.data.SecGuardSettings
import com.example.data.SecurityAlert
import com.example.data.ThreatLevel
import com.example.security.DeviceAuditResult
import com.example.security.DeviceAuditor
import com.example.security.SecGuardProtectionService
import com.example.security.SecurityNotifier
import com.example.security.ThreatAnalyzer
import com.example.security.ThreatReport
import com.example.ui.theme.ThemeMode
import android.content.ClipboardManager
import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class SecGuardViewModel(
    application: Application,
    val aiRepository: AiSecurityRepository,
) : AndroidViewModel(application) {
    /** Required by AndroidViewModelFactory when instantiated via `by viewModels()`. */
    constructor(application: Application) : this(application, PlaceholderAiSecurityRepository())

    private val context = application.applicationContext
    private val db = SecGuardDatabase.getInstance(context)
    private val prefs = PreferencesRepository(context)

    private val _isSettingsLoaded = MutableStateFlow(false)
    val isSettingsLoaded: StateFlow<Boolean> = _isSettingsLoaded.asStateFlow()

    val settings: StateFlow<SecGuardSettings> = prefs.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = SecGuardSettings(),
        )

    val isGuardRunning: StateFlow<Boolean> = SecGuardProtectionService.isRunning

    private val _clipboardDetectedText = MutableStateFlow<String?>(null)
    val clipboardDetectedText: StateFlow<String?> = _clipboardDetectedText.asStateFlow()
    private var lastSeenClipboard: String = ""

    init {
        viewModelScope.launch {
            val snap = runCatching { prefs.getSnapshot() }.getOrNull()
            if (snap?.backgroundGuardEnabled == true) {
                SecGuardProtectionService.start(context)
            }
            _isSettingsLoaded.value = true
            refreshDeviceAudit()
        }
    }

    val blacklistEntries: StateFlow<List<BlacklistEntry>> = db.blacklistDao().observeAll().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val alerts: StateFlow<List<SecurityAlert>> = db.alertDao().observeAll().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val recentScans: StateFlow<List<ScanRecord>> = db.scanDao().observeRecent().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    val cleanRecords: StateFlow<List<CleanRecord>> = db.cleanDao().observeRecent().stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
    )

    private val _deviceAudit = MutableStateFlow(
        runCatching { DeviceAuditor.audit(context) }.getOrElse {
            DeviceAuditResult(
                score = 0,
                safeCount = 0,
                totalCount = 0,
                items = emptyList(),
                cacheBytes = 0L,
                securityPatch = "Đang kiểm tra...",
            )
        },
    )
    val deviceAudit: StateFlow<DeviceAuditResult> = _deviceAudit.asStateFlow()

    private val _isScanningDevice = MutableStateFlow(false)
    val isScanningDevice: StateFlow<Boolean> = _isScanningDevice.asStateFlow()

    private val _scanProgress = MutableStateFlow(0f)
    val scanProgress: StateFlow<Float> = _scanProgress.asStateFlow()

    private val _scanStatusText = MutableStateFlow("")
    val scanStatusText: StateFlow<String> = _scanStatusText.asStateFlow()

    private val _lastCleanSummary = MutableStateFlow<String?>(null)
    val lastCleanSummary: StateFlow<String?> = _lastCleanSummary.asStateFlow()

    private val _activeReport = MutableStateFlow<ThreatReport?>(null)
    val activeReport: StateFlow<ThreatReport?> = _activeReport.asStateFlow()

    private val _aiExplanation = MutableStateFlow<AiThreatExplanation?>(null)
    val aiExplanation: StateFlow<AiThreatExplanation?> = _aiExplanation.asStateFlow()

    private val _isAiExplaining = MutableStateFlow(false)
    val isAiExplaining: StateFlow<Boolean> = _isAiExplaining.asStateFlow()

    private val _sharedIncomingText = MutableStateFlow<String?>(null)
    val sharedIncomingText: StateFlow<String?> = _sharedIncomingText.asStateFlow()

    private val _aiChatMessages = MutableStateFlow(
        listOf(
            AiChatMessage(
                isUser = false,
                text = "[Phản hồi mẫu] Chào bạn! Tôi là Trợ lý SecGuard 24/7. Bạn có thể hỏi về link lạ, mã QR, số gọi làm phiền hoặc trạng thái an toàn của máy bất cứ lúc nào.",
                isPlaceholderSample = true,
            ),
        ),
    )
    val aiChatMessages: StateFlow<List<AiChatMessage>> = _aiChatMessages.asStateFlow()

    private val _isAiReplying = MutableStateFlow(false)
    val isAiReplying: StateFlow<Boolean> = _isAiReplying.asStateFlow()

    val protectionScore: StateFlow<Int> = combine(settings, deviceAudit, isGuardRunning) { s, audit, running ->
        var score = 0
        if (s.autoBlockBlacklist) score += 15
        if (s.blockInternationalCalls) score += 10
        if (s.safeBrowserStrictMonitor) score += 15
        if (s.notificationsEnabled) score += 10
        if (s.backgroundGuardEnabled || running) score += 20
        if (s.autoCheckClipboard) score += 5
        score += (audit.score * 0.25f).toInt()
        score.coerceIn(0, 100)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 68)

    val activeLayersCount: StateFlow<Int> = combine(settings, deviceAudit, isGuardRunning) { s, audit, running ->
        var layers = 0
        if (s.autoBlockBlacklist) layers++
        if (s.blockInternationalCalls) layers++
        if (s.safeBrowserStrictMonitor) layers++
        if (s.notificationsEnabled) layers++
        if (s.backgroundGuardEnabled || running) layers++
        if (audit.safeCount >= 4) layers++
        layers
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 4)

    fun checkClipboardOnResume() {
        if (!settings.value.autoCheckClipboard) return
        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        val text = runCatching {
            cm.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(context)?.toString()?.trim()
        }.getOrNull().orEmpty()

        if (text.isBlank() || text == lastSeenClipboard || text.length < 6) return
        val looksLikeUrl = text.contains("http://", true) || text.contains("https://", true) ||
            Regex("""[a-zA-Z0-9-]+\.(?:com|vn|net|org|top|xyz|click|tk|vip|cc|icu|ly|me|info)""").containsMatchIn(text)
        val looksLikePhone = text.replace(Regex("[\\s.\\-()]"), "").matches(Regex("""\+?\d{8,14}"""))
        val looksLikeOtpScam = listOf("otp", "tài khoản", "tai khoan", "công an", "vietcombank", "phạt nguội", "trúng thưởng")
            .any { text.lowercase().contains(it) }

        if (looksLikeUrl || looksLikePhone || looksLikeOtpScam) {
            lastSeenClipboard = text
            _clipboardDetectedText.value = text.take(200)
        }
    }

    fun dismissClipboardAlert() {
        _clipboardDetectedText.value = null
    }

    fun refreshDeviceAudit() {
        viewModelScope.launch {
            _deviceAudit.value = withContext(Dispatchers.IO) { DeviceAuditor.audit(context) }
        }
    }

    fun runDeviceSecurityScanAndClean(clearCache: Boolean = true) {
        if (_isScanningDevice.value) return
        viewModelScope.launch {
            _isScanningDevice.value = true
            _lastCleanSummary.value = null
            val steps = listOf(
                0.15f to "Đang kiểm tra bản vá bảo mật Android...",
                0.35f to "Đang rà soát cài đặt USB/ADB & nguồn APK ngoài...",
                0.55f to "Đang phân tích bảo mật Wi-Fi & khóa màn hình...",
                0.78f to if (clearCache) "Đang dọn bộ nhớ đệm & tệp rác tạm..." else "Đang tổng hợp kết quả quét...",
                1.0f to "Hoàn tất kiểm tra an toàn!",
            )
            for ((p, label) in steps) {
                _scanProgress.value = p
                _scanStatusText.value = label
                delay(320)
            }
            val freedBytes = if (clearCache) {
                withContext(Dispatchers.IO) { DeviceAuditor.clearAppCache(context) }
            } else {
                0L
            }
            val audit = withContext(Dispatchers.IO) { DeviceAuditor.audit(context) }
            _deviceAudit.value = audit
            val riskyItems = audit.totalCount - audit.safeCount
            val now = System.currentTimeMillis()
            prefs.updateLastScanTimestamp(now)
            if (clearCache) prefs.updateLastCleanTimestamp(now)
            db.cleanDao().insert(
                CleanRecord(
                    freedBytes = freedBytes,
                    threatsFound = riskyItems,
                    scanType = if (clearCache) "Quét bảo mật & dọn rác" else "Quét bảo mật nhanh",
                    timestamp = now,
                ),
            )
            if (riskyItems > 0) {
                db.alertDao().insert(
                    SecurityAlert(
                        type = AlertType.DEVICE,
                        severity = ThreatLevel.CAUTION,
                        title = "Phát hiện $riskyItems mục cài đặt cần xem lại",
                        description = "Điểm an toàn thiết bị: ${audit.score}/100. Mở tab Máy của tôi để xử lý.",
                        source = "Quét thiết bị",
                        timestamp = now,
                    ),
                )
            }
            _lastCleanSummary.value = if (clearCache) {
                "Đã dọn ${DeviceAuditor.formatBytes(freedBytes)} rác tạm • $riskyItems mục cần chú ý."
            } else {
                "Hoàn tất quét • Điểm máy: ${audit.score}/100 • $riskyItems mục cần chú ý."
            }
            _isScanningDevice.value = false
        }
    }

    fun scanUrl(rawUrl: String): ThreatReport {
        val blockedDomains = blacklistEntries.value
            .filter { it.type == BlacklistType.DOMAIN }
            .map { it.normalizedValue }
            .toSet()
        val report = ThreatAnalyzer.analyzeUrl(rawUrl, blockedDomains)
        recordThreatReport(report)
        return report
    }

    fun scanMessage(rawText: String): ThreatReport {
        val blockedDomains = blacklistEntries.value
            .filter { it.type == BlacklistType.DOMAIN }
            .map { it.normalizedValue }
            .toSet()
        val report = ThreatAnalyzer.analyzeMessage(rawText, blockedDomains)
        recordThreatReport(report)
        return report
    }

    fun scanPhone(rawPhone: String): ThreatReport {
        val norm = ThreatAnalyzer.normalizePhone(rawPhone)
        val isBlocked = blacklistEntries.value.any {
            it.type == BlacklistType.PHONE && it.normalizedValue == norm
        }
        val report = ThreatAnalyzer.analyzePhone(rawPhone, isBlocked)
        recordThreatReport(report)
        return report
    }

    fun scanQr(rawQr: String): ThreatReport {
        val blockedDomains = blacklistEntries.value
            .filter { it.type == BlacklistType.DOMAIN }
            .map { it.normalizedValue }
            .toSet()
        val report = ThreatAnalyzer.analyzeQrContent(rawQr, blockedDomains)
        recordThreatReport(report)
        return report
    }

    fun scanApp(appQuery: String): ThreatReport {
        val report = ThreatAnalyzer.analyzeAppName(appQuery)
        recordThreatReport(report)
        return report
    }

    private fun recordThreatReport(report: ThreatReport) {
        _activeReport.value = report
        _aiExplanation.value = null
        viewModelScope.launch {
            db.scanDao().insert(
                ScanRecord(
                    type = report.type,
                    target = report.displayTarget,
                    riskScore = report.riskScore,
                    level = report.level,
                    headline = report.headline,
                    summary = report.reasons.firstOrNull().orEmpty(),
                ),
            )
            if (report.level == ThreatLevel.DANGER || report.level == ThreatLevel.CAUTION) {
                db.alertDao().insert(
                    SecurityAlert(
                        type = report.type,
                        severity = report.level,
                        title = "${report.headline}: ${report.displayTarget}",
                        description = report.reasons.joinToString(" • "),
                        source = when (report.type) {
                            AlertType.LINK -> "Kiểm tra đường link"
                            AlertType.QR -> "Quét mã QR"
                            AlertType.MESSAGE -> "Kiểm tra tin nhắn"
                            AlertType.CALL -> "Kiểm tra số điện thoại"
                            AlertType.APP -> "Kiểm tra ứng dụng"
                            else -> "SecGuard"
                        },
                    ),
                )
                if (report.level == ThreatLevel.DANGER && settings.value.notificationsEnabled) {
                    SecurityNotifier.showThreatNotification(
                        context,
                        "Cảnh báo nguy hiểm: ${report.displayTarget}",
                        report.reasons.firstOrNull() ?: report.headline,
                    )
                }
            }
            // Fetch AI explanation (placeholder repository unless Firebase is enabled)
            _isAiExplaining.value = true
            _aiExplanation.value = runCatching { aiRepository.explainThreat(report) }.getOrNull()
            _isAiExplaining.value = false
        }
    }

    fun addBlacklistPhone(rawPhone: String, reason: String = "Số làm phiền / lừa đảo") {
        val trimmed = rawPhone.trim()
        val norm = ThreatAnalyzer.normalizePhone(trimmed)
        if (norm.length < 3) return
        viewModelScope.launch {
            val existing = db.blacklistDao().findMatch(norm, BlacklistType.PHONE)
            if (existing == null) {
                db.blacklistDao().insert(
                    BlacklistEntry(
                        value = trimmed,
                        normalizedValue = norm,
                        type = BlacklistType.PHONE,
                        reason = reason,
                    ),
                )
                db.alertDao().insert(
                    SecurityAlert(
                        type = AlertType.CALL,
                        severity = ThreatLevel.CAUTION,
                        title = "Đã thêm vào danh sách chặn: $trimmed",
                        description = "Cuộc gọi đến từ số này sẽ bị chặn tự động khi vai trò Chặn cuộc gọi được bật.",
                        source = "Danh sách chặn",
                    ),
                )
            }
        }
    }

    fun addBlacklistDomain(rawDomain: String, reason: String = "Trang web nghi lừa đảo") {
        val norm = ThreatAnalyzer.normalizeDomain(rawDomain)
        if (norm.isBlank()) return
        viewModelScope.launch {
            val existing = db.blacklistDao().findMatch(norm, BlacklistType.DOMAIN)
            if (existing == null) {
                db.blacklistDao().insert(
                    BlacklistEntry(
                        value = norm,
                        normalizedValue = norm,
                        type = BlacklistType.DOMAIN,
                        reason = reason,
                    ),
                )
            }
        }
    }

    fun removeBlacklist(entry: BlacklistEntry) {
        viewModelScope.launch { db.blacklistDao().delete(entry) }
    }

    fun markAlertResolved(id: Long) {
        viewModelScope.launch { db.alertDao().markResolved(id) }
    }

    fun deleteAlert(id: Long) {
        viewModelScope.launch { db.alertDao().deleteById(id) }
    }

    fun clearAllAlerts() {
        viewModelScope.launch { db.alertDao().clearAll() }
    }

    fun handleIncomingShareText(text: String) {
        if (text.isNotBlank()) {
            _sharedIncomingText.value = text.trim()
        }
    }

    fun consumeIncomingShareText(): String? {
        val text = _sharedIncomingText.value
        _sharedIncomingText.value = null
        return text
    }

    fun sendAiMessage(userText: String, onReply: ((String) -> Unit)? = null) {
        val trimmed = userText.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            _aiChatMessages.value = _aiChatMessages.value + AiChatMessage(
                isUser = true,
                text = trimmed,
            )
            _isAiReplying.value = true
            val reply = aiRepository.chatWithAssistant(
                userMessage = trimmed,
                protectionScore = protectionScore.value,
                blacklistCount = blacklistEntries.value.size,
                alertCount = alerts.value.size,
            )
            _aiChatMessages.value = _aiChatMessages.value + reply
            _isAiReplying.value = false
            onReply?.invoke(reply.text)
        }
    }

    // Settings actions
    fun completeOnboarding() = viewModelScope.launch { prefs.setOnboardingCompleted(true) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefs.setThemeMode(mode) }
    fun setLargeText(enabled: Boolean) = viewModelScope.launch { prefs.setLargeText(enabled) }
    fun setAutoBlockBlacklist(enabled: Boolean) = viewModelScope.launch { prefs.setAutoBlockBlacklist(enabled) }
    fun setBlockInternationalCalls(enabled: Boolean) = viewModelScope.launch { prefs.setBlockInternationalCalls(enabled) }
    fun setWarnNewApps(enabled: Boolean) = viewModelScope.launch { prefs.setWarnNewApps(enabled) }
    fun setSafeBrowserStrictMonitor(enabled: Boolean) = viewModelScope.launch { prefs.setSafeBrowserStrictMonitor(enabled) }
    fun setFloatingAiBubbleEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setFloatingAiBubbleEnabled(enabled) }
    fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch { prefs.setNotificationsEnabled(enabled) }
    fun setAutoCleanIntervalDays(days: Int) = viewModelScope.launch { prefs.setAutoCleanIntervalDays(days) }
    fun setBackgroundGuardEnabled(enabled: Boolean) = viewModelScope.launch {
        prefs.setBackgroundGuardEnabled(enabled)
        if (enabled) {
            SecGuardProtectionService.start(context)
        } else {
            SecGuardProtectionService.stop(context)
        }
    }
    fun setAutoForwardSafeLinks(enabled: Boolean) = viewModelScope.launch { prefs.setAutoForwardSafeLinks(enabled) }
    fun setAutoCheckClipboard(enabled: Boolean) = viewModelScope.launch { prefs.setAutoCheckClipboard(enabled) }
    fun setAutoStartOnBoot(enabled: Boolean) = viewModelScope.launch { prefs.setAutoStartOnBoot(enabled) }
}
