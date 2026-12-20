package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentPasteSearch
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Sos
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.BlacklistEntry
import com.example.data.BlacklistType
import com.example.data.ScanRecord
import com.example.data.ThreatLevel
import com.example.ui.components.ScoreRing
import com.example.ui.components.SecActionGridCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SecBlue
import com.example.ui.theme.SecGreen
import com.example.ui.theme.SecIndigo
import com.example.ui.theme.SecPurple
import com.example.ui.theme.SecRed
import com.example.ui.theme.SecRose
import com.example.ui.theme.SecTeal
import com.example.ui.theme.secColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    protectionScore: Int,
    activeLayersCount: Int,
    autoBlockEnabled: Boolean,
    strictBrowserEnabled: Boolean,
    isGuardRunning: Boolean,
    autoCleanDays: Int,
    lastCleanTimestamp: Long,
    clipboardDetectedText: String?,
    blacklistCount: Int,
    alertCount: Int,
    recentScans: List<ScanRecord>,
    onScanClipboardText: (String) -> Unit,
    onDismissClipboard: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProtectionSetup: () -> Unit,
    onOpenMessageScan: () -> Unit,
    onOpenPhoneScan: () -> Unit,
    onOpenLinkScan: () -> Unit,
    onOpenQrScan: () -> Unit,
    onOpenTransferCheck: () -> Unit,
    onOpenAppCheck: () -> Unit,
    onOpenAiAssistant: () -> Unit,
    onQuickScanDevice: () -> Unit,
) {
    val context = LocalContext.current
    val ext = MaterialTheme.secColors
    val heroGradient = when {
        protectionScore >= 80 -> Brush.linearGradient(listOf(ext.heroGreenStart, ext.heroGreenEnd))
        protectionScore >= 50 -> Brush.linearGradient(listOf(ext.heroAmberStart, ext.heroAmberEnd))
        else -> Brush.linearGradient(listOf(ext.heroRedStart, ext.heroRedEnd))
    }
    val heroHeadline = when {
        protectionScore >= 80 -> "Hệ thống đang canh gác tối ưu"
        protectionScore >= 50 -> "Cần bật thêm lá chắn tự động"
        else -> "Mức bảo vệ đang thấp"
    }
    val heroSubtitle = when {
        isGuardRunning -> "Đang chạy nền 24/7 giám sát proxy, ADB và liên kết lạ."
        protectionScore >= 80 -> "Các lớp chặn chính đang hoạt động ổn định."
        else -> "Bật chế độ tự động để quét link & bảo vệ liên tục."
    }

    val infiniteTransition = rememberInfiniteTransition(label = "radar")
    val radarAngle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(4200, easing = LinearEasing), RepeatMode.Restart),
        label = "radarAngle",
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Greeting Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(SecBlue, Color(0xFF06B6D4)))),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                    Column {
                        Text(
                            text = "Xin chào!",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "SecGuard",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("home_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Mở cài đặt",
                        tint = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }

        // Smart Clipboard Auto-Scan Banner
        if (!clipboardDetectedText.isNullOrBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.ContentPasteSearch, null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Tự phát hiện nội dung vừa sao chép!",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                ),
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = onDismissClipboard,
                                modifier = Modifier.size(32.dp),
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Bỏ qua", modifier = Modifier.size(18.dp))
                            }
                        }
                        Text(
                            text = clipboardDetectedText,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                        Button(
                            onClick = { onScanClipboardText(clipboardDetectedText) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("clipboard_auto_scan_button"),
                        ) {
                            Text("Kiểm tra an toàn ngay")
                        }
                    }
                }
            }
        }

        // Animated Radar Hero Card
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(heroGradient),
            ) {
                // Ambient sweeping radar rings
                Canvas(modifier = Modifier.matchParentSize()) {
                    val center = Offset(size.width * 0.86f, size.height * 0.30f)
                    listOf(58.dp, 98.dp, 138.dp).forEach { r ->
                        drawCircle(
                            color = Color.White.copy(alpha = 0.09f),
                            radius = r.toPx(),
                            center = center,
                            style = Stroke(width = 1.5.dp.toPx()),
                        )
                    }
                    val sweepRadius = 115.dp.toPx()
                    drawArc(
                        color = Color.White.copy(alpha = 0.12f),
                        startAngle = radarAngle,
                        sweepAngle = 55f,
                        useCenter = true,
                        topLeft = Offset(center.x - sweepRadius, center.y - sweepRadius),
                        size = Size(sweepRadius * 2, sweepRadius * 2),
                    )
                }

                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        ScoreRing(score = protectionScore, size = 90.dp)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White.copy(alpha = 0.22f),
                            ) {
                                Text(
                                    text = if (isGuardRunning) "● ĐANG CHẠY NỀN 24/7" else "ĐANG BẬT $activeLayersCount/6 LỚP",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                            Text(
                                text = heroHeadline,
                                style = MaterialTheme.typography.titleLarge.copy(
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                ),
                            )
                            Text(
                                text = heroSubtitle,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    color = Color.White.copy(alpha = 0.92f),
                                ),
                            )
                        }
                    }

                    Button(
                        onClick = onOpenProtectionSetup,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = when {
                                protectionScore >= 80 -> Color(0xFF15803D)
                                protectionScore >= 50 -> Color(0xFFB45309)
                                else -> Color(0xFFB91C32)
                            },
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 50.dp)
                            .testTag("enable_full_protection_button"),
                    ) {
                        Icon(Icons.Rounded.VerifiedUser, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isGuardRunning) "Quản lý lá chắn tự động" else "Bật bảo vệ tự động 24/7",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }

        // Live Telemetry Strip
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                LiveMetricCard("Đã quét", "${recentScans.size}", SecBlue, Modifier.weight(1f))
                LiveMetricCard("Đang chặn", "$blacklistCount", SecRed, Modifier.weight(1f))
                LiveMetricCard("Cảnh báo", "$alertCount", Color(0xFFD97706), Modifier.weight(1f))
            }
        }

        // Quick 24/7 Live Shield Status Strip
        item {
            val dfShort = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Lá chắn tự động",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = if (lastCleanTimestamp > 0L) {
                                "Quét: ${dfShort.format(Date(lastCleanTimestamp))}"
                            } else {
                                "Chưa quét lần nào"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MiniStatusPill("Nền 24/7", isGuardRunning, Modifier.weight(1f))
                        MiniStatusPill("Chặn số", autoBlockEnabled, Modifier.weight(1f))
                        MiniStatusPill("Quét web", strictBrowserEnabled, Modifier.weight(1f))
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = onQuickScanDevice,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .testTag("home_quick_scan_button"),
                        ) {
                            Icon(Icons.Rounded.Shield, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Quét & dọn ngay")
                        }
                        OutlinedButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(
                                        Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                    )
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.Security, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Hệ thống")
                        }
                    }
                }
            }
        }

        // 2x3 Action Grid
        item {
            Text(
                text = "Kiểm tra nhanh",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onBackground,
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SecActionGridCard(
                        title = "Tin nhắn lạ",
                        subtitle = "Dán tin để xem có lừa không",
                        icon = Icons.Rounded.ChatBubbleOutline,
                        iconTint = Color.White,
                        iconBg = SecBlue,
                        onClick = onOpenMessageScan,
                        testTag = "grid_message_scan",
                        modifier = Modifier.weight(1f),
                    )
                    SecActionGridCard(
                        title = "Số điện thoại lạ",
                        subtitle = "Xem số gọi đến có đáng tin",
                        icon = Icons.Rounded.Call,
                        iconTint = Color.White,
                        iconBg = SecGreen,
                        onClick = onOpenPhoneScan,
                        testTag = "grid_phone_scan",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SecActionGridCard(
                        title = "Đường link",
                        subtitle = "Soi link trước khi truy cập",
                        icon = Icons.Rounded.Link,
                        iconTint = Color.White,
                        iconBg = SecPurple,
                        onClick = onOpenLinkScan,
                        testTag = "grid_link_scan",
                        modifier = Modifier.weight(1f),
                    )
                    SecActionGridCard(
                        title = "Quét mã QR",
                        subtitle = "Kiểm tra trước khi trả tiền",
                        icon = Icons.Rounded.QrCodeScanner,
                        iconTint = Color.White,
                        iconBg = SecTeal,
                        onClick = onOpenQrScan,
                        testTag = "grid_qr_scan",
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SecActionGridCard(
                        title = "Trước khi chuyển tiền",
                        subtitle = "Trả lời vài câu hỏi nhanh",
                        icon = Icons.Rounded.AccountBalanceWallet,
                        iconTint = Color.White,
                        iconBg = SecRose,
                        onClick = onOpenTransferCheck,
                        testTag = "grid_transfer_check",
                        modifier = Modifier.weight(1f),
                    )
                    SecActionGridCard(
                        title = "App trong máy",
                        subtitle = "Tìm app lạ, app nguy hiểm",
                        icon = Icons.Rounded.Apps,
                        iconTint = Color.White,
                        iconBg = SecIndigo,
                        onClick = onOpenAppCheck,
                        testTag = "grid_app_check",
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }

        // Quick AI Assistant Banner
        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .clickable(onClick = onOpenAiAssistant)
                    .testTag("home_ai_banner"),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Trợ lý SecGuard 24/7",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        Text(
                            text = "Chat & Chat Call giọng nói, cập nhật trạng thái live",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                        )
                    }
                    Icon(
                        Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }

        // Recent Scans
        if (recentScans.isNotEmpty()) {
            item {
                Text(
                    text = "Kiểm tra gần đây",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
            items(recentScans.take(3), key = { it.id }) { rec ->
                RecentScanRow(rec)
            }
        }
    }
}

@Composable
private fun LiveMetricCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    color = color,
                    fontWeight = FontWeight.Bold,
                ),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun RecentScanRow(rec: ScanRecord) {
    val ext = MaterialTheme.secColors
    val badgeColor = when (rec.level) {
        ThreatLevel.DANGER -> ext.dangerFg
        ThreatLevel.CAUTION -> ext.cautionFg
        ThreatLevel.SAFE -> ext.safeFg
    }
    val df = remember { SimpleDateFormat("HH:mm, dd/MM", Locale.getDefault()) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(badgeColor),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = rec.target,
                    style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = rec.headline,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = df.format(Date(rec.timestamp)),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MiniStatusPill(label: String, active: Boolean, modifier: Modifier = Modifier) {
    val ext = MaterialTheme.secColors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = if (active) ext.safeBg else MaterialTheme.colorScheme.surfaceVariant,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(if (active) ext.safeFg else MaterialTheme.colorScheme.onSurfaceVariant),
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (active) ext.safeFg else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun CheckHubScreen(
    blacklistEntries: List<BlacklistEntry>,
    onOpenMessageScan: () -> Unit,
    onOpenPhoneScan: () -> Unit,
    onOpenLinkScan: () -> Unit,
    onOpenQrScan: () -> Unit,
    onOpenTransferCheck: () -> Unit,
    onOpenAppCheck: () -> Unit,
    onOpenSosScam: () -> Unit,
    onOpenReportScam: () -> Unit,
    onOpenLostPhone: () -> Unit,
    onAddBlacklistPhone: (String) -> Unit,
    onAddBlacklistDomain: (String) -> Unit,
    onRemoveBlacklist: (BlacklistEntry) -> Unit,
) {
    var blacklistInput by remember { mutableStateOf("") }
    var addMode by remember { mutableStateOf(BlacklistType.PHONE) }
    var listFilter by remember { mutableStateOf("ALL") }
    val filteredEntries = remember(blacklistEntries, listFilter) {
        when (listFilter) {
            "PHONE" -> blacklistEntries.filter { it.type == BlacklistType.PHONE }
            "DOMAIN" -> blacklistEntries.filter { it.type == BlacklistType.DOMAIN }
            else -> blacklistEntries
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Column {
                Text(
                    text = "Kiểm tra",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                )
                Text(
                    text = "Không chắc chắn? Kiểm tra trước, làm sau.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column {
                    CheckListItem("Tin nhắn lạ", "Dán tin để xem có lừa không", Icons.Rounded.ChatBubbleOutline, SecBlue, onOpenMessageScan, "hub_message")
                    CheckListItem("Số điện thoại lạ", "Xem số gọi đến có đáng tin", Icons.Rounded.Call, SecGreen, onOpenPhoneScan, "hub_phone")
                    CheckListItem("Đường link", "Xem link có an toàn không", Icons.Rounded.Link, SecPurple, onOpenLinkScan, "hub_link")
                    CheckListItem("Quét mã QR", "Kiểm tra trước khi quét trả tiền", Icons.Rounded.QrCodeScanner, SecTeal, onOpenQrScan, "hub_qr")
                    CheckListItem("Trước khi chuyển tiền", "Trả lời vài câu hỏi nhanh", Icons.Rounded.AccountBalanceWallet, SecRose, onOpenTransferCheck, "hub_transfer")
                    CheckListItem("App trong máy", "Tìm app lạ, app nguy hiểm", Icons.Rounded.Apps, SecIndigo, onOpenAppCheck, "hub_app")
                }
            }
        }

        item {
            Text(
                text = "Khi gặp chuyện",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
        }
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column {
                    CheckListItem("Bị lừa rồi phải làm gì", "Các bước giữ tiền, khóa tài khoản", Icons.Rounded.Sos, SecRed, onOpenSosScam, "hub_sos")
                    CheckListItem("Báo lừa đảo, tin rác", "Gọi hoặc nhắn 156 miễn phí", Icons.Rounded.Campaign, Color(0xFFD97706), onOpenReportScam, "hub_report")
                    CheckListItem("Mất điện thoại", "Tìm máy, khóa máy từ xa", Icons.Rounded.PhoneAndroid, SecBlue, onOpenLostPhone, "hub_lost_phone")
                }
            }
        }

        item {
            Text(
                text = "Danh sách chặn (${blacklistEntries.size})",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
        }
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = addMode == BlacklistType.PHONE,
                            onClick = { addMode = BlacklistType.PHONE },
                            label = { Text("Thêm số điện thoại") },
                        )
                        FilterChip(
                            selected = addMode == BlacklistType.DOMAIN,
                            onClick = { addMode = BlacklistType.DOMAIN },
                            label = { Text("Thêm tên miền") },
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedTextField(
                            value = blacklistInput,
                            onValueChange = { blacklistInput = it },
                            placeholder = {
                                Text(
                                    if (addMode == BlacklistType.PHONE) "Nhập số muốn chặn..."
                                    else "vd: web-lua-dao.top",
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("blacklist_phone_input"),
                        )
                        Button(
                            onClick = {
                                if (blacklistInput.isNotBlank()) {
                                    if (addMode == BlacklistType.PHONE) {
                                        onAddBlacklistPhone(blacklistInput)
                                    } else {
                                        onAddBlacklistDomain(blacklistInput)
                                    }
                                    blacklistInput = ""
                                }
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .heightIn(min = 52.dp)
                                .testTag("blacklist_add_button"),
                        ) {
                            Text("Chặn")
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = listFilter == "ALL", onClick = { listFilter = "ALL" }, label = { Text("Tất cả (${blacklistEntries.size})") })
                        FilterChip(selected = listFilter == "PHONE", onClick = { listFilter = "PHONE" }, label = { Text("Số") })
                        FilterChip(selected = listFilter == "DOMAIN", onClick = { listFilter = "DOMAIN" }, label = { Text("Web") })
                    }

                    if (filteredEntries.isEmpty()) {
                        Text(
                            text = "Chưa có mục nào trong bộ lọc này. Thêm số làm phiền hoặc tên miền độc hại để tự động chặn.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        filteredEntries.forEach { entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                                    .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (entry.type == BlacklistType.PHONE) Icons.Rounded.Block else Icons.Rounded.Link,
                                    contentDescription = null,
                                    tint = SecRed,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.value,
                                        style = MaterialTheme.typography.titleSmall.copy(fontFamily = JetBrainsMono),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = "${entry.reason} • Đã chặn ${entry.blockedCount} lần",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                IconButton(onClick = { onRemoveBlacklist(entry) }) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = "Bỏ chặn",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CheckListItem(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
