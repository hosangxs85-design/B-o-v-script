package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ThreatLevel { SAFE, CAUTION, DANGER }

enum class AlertType { CALL, MESSAGE, NOTIFICATION, LINK, QR, DEVICE, APP }

enum class BlacklistType { PHONE, DOMAIN }

@Entity(tableName = "blacklist_entries")
data class BlacklistEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val value: String,
    val normalizedValue: String,
    val type: BlacklistType,
    val label: String = "",
    val reason: String = "Người dùng thêm thủ công",
    val blockedCount: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "security_alerts")
data class SecurityAlert(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: AlertType,
    val severity: ThreatLevel,
    val title: String,
    val description: String,
    val source: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isResolved: Boolean = false,
)

@Entity(tableName = "scan_records")
data class ScanRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: AlertType,
    val target: String,
    val riskScore: Int,
    val level: ThreatLevel,
    val headline: String,
    val summary: String,
    val timestamp: Long = System.currentTimeMillis(),
)

@Entity(tableName = "clean_records")
data class CleanRecord(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val freedBytes: Long,
    val threatsFound: Int,
    val scanType: String,
    val timestamp: Long = System.currentTimeMillis(),
)
