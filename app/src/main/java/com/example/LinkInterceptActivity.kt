package com.example

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.PlaceholderAiSecurityRepository
import com.example.data.AlertType
import com.example.data.BlacklistEntry
import com.example.data.BlacklistType
import com.example.data.PreferencesRepository
import com.example.data.ScanRecord
import com.example.data.SecGuardDatabase
import com.example.data.SecurityAlert
import com.example.data.ThreatLevel
import com.example.security.SecurityNotifier
import com.example.security.ThreatAnalyzer
import com.example.security.ThreatReport
import com.example.ui.components.ThreatReportCard
import com.example.ui.screens.SafeBrowserScreen
import com.example.ui.theme.SecGuardTheme
import com.example.ui.theme.SecRed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Automatic System Link & QR URL Shield Gate.
 * Intercepts http/https links clicked from ANY app (Zalo, Messenger, SMS, QR scanner apps)
 * when SecGuard is chosen as a link handler or default browser, scans BEFORE opening,
 * blocks dangerous links automatically, and lets users choose to exit, block, or proceed
 * inside SecGuard's strictly monitored Safe Browser.
 */
class LinkInterceptActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val incomingUrl = intent?.dataString.orEmpty()
        if (incomingUrl.isBlank()) {
            finish()
            return
        }

        val db = SecGuardDatabase.getInstance(applicationContext)
        val prefsRepo = PreferencesRepository(applicationContext)
        val aiRepo = PlaceholderAiSecurityRepository()

        setContent {
            val scope = rememberCoroutineScope()
            var report by remember { mutableStateOf<ThreatReport?>(null) }
            var strictMonitor by remember { mutableStateOf(true) }
            var themeMode by remember { mutableStateOf(com.example.ui.theme.ThemeMode.LIGHT) }
            var openInSafeBrowserUrl by remember { mutableStateOf<String?>(null) }

            LaunchedEffect(incomingUrl) {
                val settings = withContext(Dispatchers.IO) { prefsRepo.getSnapshot() }
                themeMode = settings.themeMode
                strictMonitor = settings.safeBrowserStrictMonitor

                val domain = ThreatAnalyzer.normalizeDomain(incomingUrl)
                val isBlocked = withContext(Dispatchers.IO) {
                    db.blacklistDao().findMatch(domain, BlacklistType.DOMAIN) != null
                }
                val blockedSet = if (isBlocked) setOf(domain) else emptySet()
                val analyzed = ThreatAnalyzer.analyzeUrl(incomingUrl, blockedSet)

                // Record scan & risky alert
                withContext(Dispatchers.IO) {
                    db.scanDao().insert(
                        ScanRecord(
                            type = AlertType.LINK,
                            target = analyzed.displayTarget,
                            riskScore = analyzed.riskScore,
                            level = analyzed.level,
                            headline = analyzed.headline,
                            summary = analyzed.reasons.firstOrNull().orEmpty(),
                        ),
                    )
                    if (analyzed.level != ThreatLevel.SAFE) {
                        db.alertDao().insert(
                            SecurityAlert(
                                type = AlertType.LINK,
                                severity = analyzed.level,
                                title = "Chặn trước khi mở: ${analyzed.displayTarget}",
                                description = analyzed.reasons.joinToString(" • "),
                                source = "Lá chắn hệ thống",
                            ),
                        )
                        if (analyzed.level == ThreatLevel.DANGER && settings.notificationsEnabled) {
                            SecurityNotifier.showThreatNotification(
                                applicationContext,
                                "SecGuard đã chặn trang nguy hiểm",
                                analyzed.displayTarget,
                            )
                        }
                    }
                }

                // Auto-forward SAFE links seamlessly to an external browser when user opted in
                if (analyzed.level == ThreatLevel.SAFE && settings.autoForwardSafeLinks) {
                    val forwarded = forwardToExternalBrowser(incomingUrl)
                    if (forwarded) {
                        finish()
                        return@LaunchedEffect
                    }
                }

                report = analyzed
            }

            SecGuardTheme(themeMode = themeMode) {
                Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { padding ->
                    if (openInSafeBrowserUrl != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(padding),
                        ) {
                            SafeBrowserScreen(
                                initialUrl = openInSafeBrowserUrl!!,
                                strictMonitor = strictMonitor,
                                onBlockDomain = { dom ->
                                    scope.launch(Dispatchers.IO) {
                                        if (db.blacklistDao().findMatch(dom, BlacklistType.DOMAIN) == null) {
                                            db.blacklistDao().insert(
                                                BlacklistEntry(
                                                    value = dom,
                                                    normalizedValue = dom,
                                                    type = BlacklistType.DOMAIN,
                                                    reason = "Chặn từ Lá chắn liên kết",
                                                ),
                                            )
                                        }
                                    }
                                },
                                onClose = { finish() },
                            )
                        }
                    } else if (report == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                                .padding(padding),
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                CircularProgressIndicator()
                                Text(
                                    text = "SecGuard đang kiểm tra liên kết trước khi mở...",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                        }
                    } else {
                        val currentReport = report!!
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.background)
                                .padding(padding),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Icon(
                                            Icons.Rounded.Shield,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(28.dp),
                                        )
                                        Column {
                                            Text(
                                                text = "SecGuard đã chặn kiểm tra trước",
                                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            )
                                            Text(
                                                text = "Liên kết được phân tích tự động trước khi mở trình duyệt.",
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                    }
                                }
                            }

                            item {
                                ThreatReportCard(
                                    report = currentReport,
                                    aiExplanation = null,
                                    isAiExplaining = false,
                                    aiSetupNotice = aiRepo.setupNotice,
                                    onBlockTarget = currentReport.extractedDomain?.let { dom ->
                                        {
                                            scope.launch(Dispatchers.IO) {
                                                if (db.blacklistDao().findMatch(dom, BlacklistType.DOMAIN) == null) {
                                                    db.blacklistDao().insert(
                                                        BlacklistEntry(
                                                            value = dom,
                                                            normalizedValue = dom,
                                                            type = BlacklistType.DOMAIN,
                                                            reason = "Chặn tự động từ liên kết",
                                                        ),
                                                    )
                                                }
                                            }
                                            finish()
                                        }
                                    },
                                    blockButtonLabel = "Chặn & thoát",
                                    onSecondaryAction = { finish() },
                                    secondaryActionLabel = "Không mở",
                                    onOpenInSafeBrowser = { url -> openInSafeBrowserUrl = url },
                                )
                            }

                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Button(
                                        onClick = { finish() },
                                        colors = ButtonDefaults.buttonColors(containerColor = SecRed),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .weight(1f)
                                            .heightIn(min = 52.dp),
                                    ) {
                                        Icon(Icons.Rounded.Close, null, Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Thoát an toàn")
                                    }
                                    if (currentReport.level == ThreatLevel.SAFE) {
                                        OutlinedButton(
                                            onClick = {
                                                forwardToExternalBrowser(incomingUrl)
                                                finish()
                                            },
                                            shape = RoundedCornerShape(14.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .heightIn(min = 52.dp),
                                        ) {
                                            Icon(Icons.Rounded.OpenInBrowser, null, Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Trình duyệt")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private fun forwardToExternalBrowser(url: String): Boolean {
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase()
        if (scheme != "http" && scheme != "https") return false

        val baseIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val candidates = packageManager.queryIntentActivities(baseIntent, 0)
            .map { it.activityInfo.packageName }
            .distinct()
            .filter { it != packageName }

        val targetPackage = candidates.firstOrNull() ?: return false
        baseIntent.setPackage(targetPackage)
        return runCatching {
            startActivity(baseIntent)
            true
        }.getOrDefault(false)
    }
}
