package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AlertType
import com.example.data.CleanRecord
import com.example.data.SecurityAlert
import com.example.data.ThreatLevel
import com.example.security.DeviceAuditResult
import com.example.security.DeviceAuditor
import com.example.ui.components.ScoreRing
import com.example.ui.theme.secColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MyDeviceScreen(
    audit: DeviceAuditResult,
    isScanning: Boolean,
    scanProgress: Float,
    scanStatusText: String,
    lastCleanSummary: String?,
    autoCleanDays: Int,
    cleanRecords: List<CleanRecord>,
    onRefreshAudit: () -> Unit,
    onRunScanAndClean: () -> Unit,
    onChangeAutoCleanDays: (Int) -> Unit,
) {
    val context = LocalContext.current
    val ext = MaterialTheme.secColors
    val riskyItems = audit.items.filter { !it.isSafe }
    val safeItems = audit.items.filter { it.isSafe }
    val heroGradient = when {
        audit.score >= 80 -> Brush.linearGradient(listOf(ext.heroGreenStart, ext.heroGreenEnd))
        audit.score >= 55 -> Brush.linearGradient(listOf(ext.heroAmberStart, ext.heroAmberEnd))
        else -> Brush.linearGradient(listOf(ext.heroRedStart, ext.heroRedEnd))
    }
    val df = remember { SimpleDateFormat("HH:mm, dd/MM", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Máy của tôi",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "Kiểm tra máy đã được khóa chặt chưa",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(
                    onClick = onRefreshAudit,
                    modifier = Modifier.testTag("device_refresh_button"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Kiểm tra lại")
                }
            }
        }

        // Device Score Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(heroGradient)
                    .padding(18.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    ScoreRing(score = audit.score)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = if (riskyItems.isEmpty()) "Máy đang rất ổn định!" else "Còn ${riskyItems.size} việc cần sửa",
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Text(
                            text = "${audit.safeCount} trên ${audit.totalCount} mục đã ổn. Bấm \"Sửa\" ở từng mục, app sẽ mở đúng chỗ cần chỉnh.",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.92f)),
                        )
                    }
                }
            }
        }

        // Periodic Virus & Junk Clean Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.CleaningServices,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Quét mã độc & dọn rác",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = "Bộ nhớ đệm tạm của SecGuard: ${DeviceAuditor.formatBytes(audit.cacheBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }

                    if (isScanning) {
                        LinearProgressIndicator(
                            progress = { scanProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp)),
                        )
                        Text(
                            text = scanStatusText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    } else if (lastCleanSummary != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ext.safeBg,
                        ) {
                            Text(
                                text = lastCleanSummary,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = ext.safeFg,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                            )
                        }
                    }

                    Button(
                        onClick = onRunScanAndClean,
                        enabled = !isScanning,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("run_scan_clean_button"),
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, null, Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (isScanning) "Đang quét..." else "Quét & Dọn dẹp ngay")
                    }

                    Text(
                        text = "Lịch nhắc quét tự động định kỳ:",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(1 to "Hàng ngày", 3 to "3 ngày", 7 to "Hàng tuần").forEach { (days, label) ->
                            FilterChip(
                                selected = autoCleanDays == days,
                                onClick = { onChangeAutoCleanDays(days) },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }
        }

        // Needs Attention
        if (riskyItems.isNotEmpty()) {
            item {
                Text(
                    text = "Cần sửa (${riskyItems.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
            items(riskyItems, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, ext.dangerFg.copy(alpha = 0.3f)),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Rounded.Warning, null, tint = ext.dangerFg, modifier = Modifier.size(22.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                                Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (item.settingsAction != null && item.fixActionLabel != null) {
                            Button(
                                onClick = { DeviceAuditor.openSettingsSafely(context, item.settingsAction) },
                                colors = ButtonDefaults.buttonColors(containerColor = ext.dangerFg),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.Build, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(item.fixActionLabel)
                            }
                        }
                    }
                }
            }
        }

        // Safe Items
        if (safeItems.isNotEmpty()) {
            item {
                Text(
                    text = "Đã an toàn (${safeItems.size})",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
            items(safeItems, key = { it.id }) { item ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = ext.safeFg, modifier = Modifier.size(22.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                            Text(item.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        if (cleanRecords.isNotEmpty()) {
            item {
                Text(
                    text = "Lịch sử quét gần đây",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
            items(cleanRecords.take(3), key = { it.id }) { rec ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(rec.scanType, style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Đã dọn ${DeviceAuditor.formatBytes(rec.freedBytes)} • ${rec.threatsFound} mục cần chú ý",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(
                            df.format(Date(rec.timestamp)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AlertsScreen(
    alerts: List<SecurityAlert>,
    onMarkResolved: (Long) -> Unit,
    onDeleteAlert: (Long) -> Unit,
    onClearAll: () -> Unit,
) {
    val ext = MaterialTheme.secColors
    var selectedFilter by remember { mutableStateOf("ALL") }
    val dangerCount = alerts.count { it.severity == ThreatLevel.DANGER }
    val cautionCount = alerts.count { it.severity == ThreatLevel.CAUTION }
    val filtered = remember(alerts, selectedFilter) {
        when (selectedFilter) {
            "CALL" -> alerts.filter { it.type == AlertType.CALL }
            "MESSAGE" -> alerts.filter { it.type == AlertType.MESSAGE }
            "LINK" -> alerts.filter { it.type == AlertType.LINK || it.type == AlertType.QR }
            "DEVICE" -> alerts.filter { it.type == AlertType.DEVICE || it.type == AlertType.APP }
            else -> alerts
        }
    }
    val df = remember { SimpleDateFormat("HH:mm, dd/MM", Locale.getDefault()) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = "Cảnh báo",
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "Những gì SecGuard đã phát hiện",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (alerts.isNotEmpty()) {
                    TextButton(onClick = onClearAll) {
                        Text("Xóa hết")
                    }
                }
            }
        }

        // Danger / Caution Counters
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    color = ext.dangerBg,
                    border = BorderStroke(1.dp, ext.dangerFg.copy(alpha = 0.25f)),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Icon(Icons.Rounded.Cancel, null, tint = ext.dangerFg)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "$dangerCount",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                color = ext.dangerFg,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Text("Nguy hiểm", style = MaterialTheme.typography.bodySmall, color = ext.dangerFg)
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(20.dp),
                    color = ext.cautionBg,
                    border = BorderStroke(1.dp, ext.cautionFg.copy(alpha = 0.25f)),
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Icon(Icons.Rounded.Warning, null, tint = ext.cautionFg)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "$cautionCount",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                color = ext.cautionFg,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Text("Cần cẩn thận", style = MaterialTheme.typography.bodySmall, color = ext.cautionFg)
                    }
                }
            }
        }

        // Filter Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val filters = listOf(
                    "ALL" to "Tất cả (${alerts.size})",
                    "CALL" to "Cuộc gọi",
                    "MESSAGE" to "Tin nhắn",
                    "LINK" to "Link / QR",
                    "DEVICE" to "Thiết bị",
                )
                items(filters) { (key, label) ->
                    FilterChip(
                        selected = selectedFilter == key,
                        onClick = { selectedFilter = key },
                        label = { Text(label) },
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = ext.safeFg,
                            modifier = Modifier.size(48.dp),
                        )
                        Text(
                            text = "Chưa có cảnh báo nào",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = "Khi bạn kiểm tra link, tin nhắn, mã QR hoặc chặn cuộc gọi làm phiền, mọi cảnh báo sẽ lưu tại đây.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        } else {
            items(filtered, key = { it.id }) { alert ->
                val fg = when (alert.severity) {
                    ThreatLevel.DANGER -> ext.dangerFg
                    ThreatLevel.CAUTION -> ext.cautionFg
                    ThreatLevel.SAFE -> ext.safeFg
                }
                val icon = when (alert.type) {
                    AlertType.CALL -> Icons.Rounded.Call
                    AlertType.MESSAGE -> Icons.Rounded.ChatBubbleOutline
                    AlertType.LINK, AlertType.QR -> Icons.Rounded.Link
                    AlertType.DEVICE, AlertType.APP -> Icons.Rounded.PhoneAndroid
                    AlertType.NOTIFICATION -> Icons.Rounded.NotificationsActive
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(fg.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(icon, null, tint = fg, modifier = Modifier.size(20.dp))
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = alert.title,
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = if (alert.isResolved) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = alert.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${alert.source} • ${df.format(Date(alert.timestamp))}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            if (!alert.isResolved) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = { onMarkResolved(alert.id) },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                        modifier = Modifier.heightIn(min = 40.dp),
                                    ) {
                                        Text("Đã xử lý", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                        IconButton(onClick = { onDeleteAlert(alert.id) }) {
                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Xóa cảnh báo")
                        }
                    }
                }
            }
        }
    }
}
