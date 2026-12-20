package com.example.security

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Restarts the 24/7 SecGuard background monitor after device reboot
 * when the user has enabled both background protection and auto-start on boot.
 */
class SecGuardBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val prefs = PreferencesRepository(context.applicationContext).getSnapshot()
                if (prefs.backgroundGuardEnabled && prefs.autoStartOnBoot) {
                    SecGuardProtectionService.start(context.applicationContext)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
