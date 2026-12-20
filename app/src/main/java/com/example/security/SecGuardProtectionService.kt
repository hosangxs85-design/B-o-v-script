package com.example.security

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.AlertType
import com.example.data.SecGuardDatabase
import com.example.data.SecurityAlert
import com.example.data.ThreatLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Persistent 24/7 foreground security guard service.
 * Continuously checks device posture (ADB, unknown install permission, HTTP proxy,
 * screen lock, OS integrity) and raises immediate local alerts if a risky change occurs.
 */
class SecGuardProtectionService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var monitorJob: Job? = null
    private var lastKnownRiskIds: Set<String> = emptySet()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ensureGuardChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }

        val initialAudit = runCatching { DeviceAuditor.audit(applicationContext) }.getOrNull()
        val initialScore = initialAudit?.score ?: 0
        val initialNotification = buildPersistentNotification(
            score = initialScore,
            status = "Đang canh gác 24/7 • Chống proxy, ADB & liên kết lạ",
        )

        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    NOTIFICATION_ID,
                    initialNotification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
                )
            } else {
                startForeground(NOTIFICATION_ID, initialNotification)
            }
        }
        _isRunning.value = true

        if (monitorJob?.isActive != true) {
            monitorJob = serviceScope.launch {
                while (isActive) {
                    runSecurityCheckCycle()
                    delay(CHECK_INTERVAL_MS)
                }
            }
        }
        return START_STICKY
    }

    private suspend fun runSecurityCheckCycle() {
        val audit = runCatching { DeviceAuditor.audit(applicationContext) }.getOrNull() ?: return
        val riskyItems = audit.items.filter { !it.isSafe }
        val currentRiskIds = riskyItems.map { it.id }.toSet()

        // Detect newly appeared risks (e.g., proxy injected, ADB toggled on, unknown APK enabled)
        val newlyAppeared = if (lastKnownRiskIds.isEmpty()) emptySet() else currentRiskIds - lastKnownRiskIds
        if (newlyAppeared.isNotEmpty()) {
            val db = SecGuardDatabase.getInstance(applicationContext)
            riskyItems.filter { it.id in newlyAppeared }.forEach { risk ->
                db.alertDao().insert(
                    SecurityAlert(
                        type = AlertType.DEVICE,
                        severity = ThreatLevel.DANGER,
                        title = "Cảnh báo nền: ${risk.title}",
                        description = risk.description,
                        source = "Canh gác 24/7",
                    ),
                )
                SecurityNotifier.showThreatNotification(
                    applicationContext,
                    "Phát hiện rủi ro mới!",
                    risk.title,
                )
            }
        }
        lastKnownRiskIds = currentRiskIds

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        val statusText = if (riskyItems.isEmpty()) {
            "Máy an toàn (${audit.score}/100) • Chưa phát hiện dấu hiệu bất thường"
        } else {
            "Điểm máy ${audit.score}/100 • ${riskyItems.size} mục cần kiểm tra"
        }
        nm?.notify(NOTIFICATION_ID, buildPersistentNotification(audit.score, statusText))
    }

    private fun buildPersistentNotification(score: Int, status: String): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val openPi = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val stopIntent = Intent(this, SecGuardProtectionService::class.java).apply {
            action = ACTION_STOP
        }
        val stopPi = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_secguard_logo_1797750177846)
            .setContentTitle("SecGuard đang bảo vệ ($score/100)")
            .setContentText(status)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPi)
            .addAction(0, "Mở app", openPi)
            .addAction(0, "Tắt", stopPi)
            .build()
    }

    override fun onDestroy() {
        _isRunning.value = false
        monitorJob?.cancel()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "secguard_live_guard"
        private const val CHANNEL_NAME = "Canh gác bảo vệ 24/7"
        private const val NOTIFICATION_ID = 41001
        private const val CHECK_INTERVAL_MS = 60_000L
        const val ACTION_STOP = "com.example.security.ACTION_STOP_GUARD"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        fun ensureGuardChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    CHANNEL_NAME,
                    NotificationManager.IMPORTANCE_LOW,
                ).apply {
                    description = "Hiển thị trạng thái lá chắn bảo vệ chạy nền của SecGuard."
                    setShowBadge(false)
                }
                val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                nm?.createNotificationChannel(channel)
            }
        }

        fun start(context: Context) {
            ensureGuardChannel(context)
            val intent = Intent(context, SecGuardProtectionService::class.java)
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, SecGuardProtectionService::class.java).apply {
                action = ACTION_STOP
            }
            runCatching { context.stopService(intent) }
            _isRunning.value = false
        }
    }
}
