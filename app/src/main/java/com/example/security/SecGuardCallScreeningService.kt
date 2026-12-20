package com.example.security

import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import com.example.data.AlertType
import com.example.data.BlacklistType
import com.example.data.PreferencesRepository
import com.example.data.SecGuardDatabase
import com.example.data.SecurityAlert
import com.example.data.ThreatLevel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class SecGuardCallScreeningService : CallScreeningService() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onScreenCall(callDetails: Call.Details) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            callDetails.callDirection != Call.Details.DIRECTION_INCOMING
        ) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }

        val rawNumber = callDetails.handle?.schemeSpecificPart.orEmpty()
        val normalized = ThreatAnalyzer.normalizePhone(rawNumber)

        serviceScope.launch {
            val db = SecGuardDatabase.getInstance(applicationContext)
            val prefs = PreferencesRepository(applicationContext).getSnapshot()

            val blacklistMatch = if (prefs.autoBlockBlacklist && normalized.isNotBlank()) {
                db.blacklistDao().findMatch(normalized, BlacklistType.PHONE)
            } else {
                null
            }

            val isInternationalSpam = prefs.blockInternationalCalls &&
                normalized.startsWith("+") && !normalized.startsWith("+84")

            val shouldBlock = blacklistMatch != null || isInternationalSpam

            if (shouldBlock) {
                val reasonText = if (blacklistMatch != null) {
                    "Đã chặn cuộc gọi từ danh sách đen: $rawNumber (${blacklistMatch.reason})."
                } else {
                    "Đã chặn tự động số nước ngoài lạ: $rawNumber."
                }
                if (blacklistMatch != null) {
                    db.blacklistDao().incrementBlockedCount(blacklistMatch.id)
                }
                db.alertDao().insert(
                    SecurityAlert(
                        type = AlertType.CALL,
                        severity = ThreatLevel.DANGER,
                        title = "Đã chặn cuộc gọi: $rawNumber",
                        description = reasonText,
                        source = rawNumber,
                    ),
                )
                if (prefs.notificationsEnabled) {
                    SecurityNotifier.showThreatNotification(
                        applicationContext,
                        "SecGuard đã chặn cuộc gọi",
                        reasonText,
                    )
                }

                val response = CallResponse.Builder()
                    .setDisallowCall(true)
                    .setRejectCall(true)
                    .setSkipCallLog(false)
                    .setSkipNotification(true)
                    .build()
                respondToCall(callDetails, response)
            } else {
                respondToCall(callDetails, CallResponse.Builder().build())
            }
        }
    }
}
