package com.example.ui.screens

import android.Manifest
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPasteSearch
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.SecGuardSettings
import com.example.ui.components.AiNoticeBanner
import com.example.ui.components.SecGuardSubTopBar
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.secColors

private fun isCallScreeningRoleHeld(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val rm = context.getSystemService(RoleManager::class.java)
        rm?.isRoleHeld(RoleManager.ROLE_CALL_SCREENING) == true
    } else {
        false
    }
}

private fun isDefaultBrowserHeld(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val rm = context.getSystemService(RoleManager::class.java)
        rm?.isRoleHeld(RoleManager.ROLE_BROWSER) == true
    } else {
        false
    }
}

@Composable
fun SettingsScreen(
    settings: SecGuardSettings,
    isGuardRunning: Boolean,
    aiSetupNotice: String,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetLargeText: (Boolean) -> Unit,
    onSetBackgroundGuard: (Boolean) -> Unit,
    onSetAutoStartOnBoot: (Boolean) -> Unit,
    onSetAutoForwardSafeLinks: (Boolean) -> Unit,
    onSetAutoCheckClipboard: (Boolean) -> Unit,
    onSetAutoBlockBlacklist: (Boolean) -> Unit,
    onSetBlockInternational: (Boolean) -> Unit,
    onSetWarnNewApps: (Boolean) -> Unit,
    onSetStrictBrowser: (Boolean) -> Unit,
    onSetFloatingAiBubble: (Boolean) -> Unit,
    onSetNotifications: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var roleHeld by remember { mutableStateOf(isCallScreeningRoleHeld(context)) }
    var notifGranted by remember {
        mutableStateOf(
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var cameraGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var micGranted by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }

    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { roleHeld = isCallScreeningRoleHeld(context) }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { notifGranted = it }
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { cameraGranted = it }
    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { micGranted = it }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SecGuardSubTopBar(title = "Cài đặt", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Text("Tự động hóa & chạy nền", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingSwitchRow(
                            title = "Chạy nền canh gác 24/7",
                            subtitle = if (isGuardRunning) "Đang chạy nền kiểm tra proxy, ADB & thiết bị" else "Hiện thanh trạng thái bảo vệ liên tục",
                            icon = Icons.Rounded.Shield,
                            checked = settings.backgroundGuardEnabled,
                            onCheckedChange = onSetBackgroundGuard,
                            testTag = "setting_background_guard",
                        )
                        SettingSwitchRow(
                            title = "Tự bật sau khi khởi động lại máy",
                            subtitle = "Giữ lá chắn luôn sẵn sàng ngay khi mở máy",
                            icon = Icons.Rounded.PowerSettingsNew,
                            checked = settings.autoStartOnBoot,
                            onCheckedChange = onSetAutoStartOnBoot,
                        )
                        SettingSwitchRow(
                            title = "Tự mở tiếp link an toàn",
                            subtitle = "Link an toàn đi thẳng tới trình duyệt, link nguy hiểm bị chặn",
                            icon = Icons.Rounded.Link,
                            checked = settings.autoForwardSafeLinks,
                            onCheckedChange = onSetAutoForwardSafeLinks,
                        )
                        SettingSwitchRow(
                            title = "Tự quét clipboard khi mở app",
                            subtitle = "Nhắc quét ngay nếu bạn vừa sao chép link/số lạ",
                            icon = Icons.Rounded.ContentPasteSearch,
                            checked = settings.autoCheckClipboard,
                            onCheckedChange = onSetAutoCheckClipboard,
                        )
                    }
                }
            }

            item {
                Text("Dễ nhìn hơn", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingSwitchRow(
                            title = "Chữ to",
                            subtitle = "Phóng to chữ trong SecGuard cho dễ đọc",
                            icon = Icons.Rounded.TextFields,
                            checked = settings.largeText,
                            onCheckedChange = onSetLargeText,
                            testTag = "setting_large_text",
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.DarkMode, null, tint = MaterialTheme.colorScheme.primary)
                            Text("Giao diện", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(
                                ThemeMode.LIGHT to "Sáng",
                                ThemeMode.DARK to "Tối",
                                ThemeMode.SYSTEM to "Hệ thống",
                            ).forEach { (mode, label) ->
                                FilterChip(
                                    selected = settings.themeMode == mode,
                                    onClick = { onSetThemeMode(mode) },
                                    label = { Text(label) },
                                    modifier = Modifier.testTag("theme_chip_${mode.name.lowercase()}"),
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text("Quyền hệ thống", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        PermissionRow(
                            title = "Chặn cuộc gọi lừa đảo",
                            subtitle = "Tự từ chối số trong danh sách đen",
                            icon = Icons.Rounded.Block,
                            granted = roleHeld,
                            onEnable = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                    val rm = context.getSystemService(RoleManager::class.java)
                                    if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
                                        roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
                                    }
                                }
                            },
                        )
                        PermissionRow(
                            title = "Hiện cảnh báo",
                            subtitle = "Báo ngay khi thấy link/cuộc gọi nguy hiểm",
                            icon = Icons.Rounded.NotificationsActive,
                            granted = notifGranted,
                            onEnable = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                        )
                        PermissionRow(
                            title = "Dùng camera",
                            subtitle = "Chỉ để quét mã QR trước khi mở/chuyển tiền",
                            icon = Icons.Rounded.CameraAlt,
                            granted = cameraGranted,
                            onEnable = { cameraLauncher.launch(Manifest.permission.CAMERA) },
                        )
                        PermissionRow(
                            title = "Dùng micro",
                            subtitle = "Cho chế độ trò chuyện giọng nói với trợ lý",
                            icon = Icons.Rounded.Mic,
                            granted = micGranted,
                            onEnable = { micLauncher.launch(Manifest.permission.RECORD_AUDIO) },
                        )
                    }
                }
            }

            item {
                Text("Bật / tắt bảo vệ", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        SettingSwitchRow(
                            title = "Chặn cuộc gọi danh sách đen",
                            subtitle = "Từ chối trực tiếp số bạn đã thêm vào danh sách",
                            icon = Icons.Rounded.Block,
                            checked = settings.autoBlockBlacklist,
                            onCheckedChange = onSetAutoBlockBlacklist,
                        )
                        SettingSwitchRow(
                            title = "Chặn mọi số nước ngoài lạ",
                            subtitle = "Tự từ chối cuộc gọi từ ngoài +84",
                            icon = Icons.Rounded.Shield,
                            checked = settings.blockInternationalCalls,
                            onCheckedChange = onSetBlockInternational,
                        )
                        SettingSwitchRow(
                            title = "Giám sát trình duyệt siêu kỹ",
                            subtitle = "Chặn lỗi SSL và cảnh báo mọi chuyển hướng",
                            icon = Icons.Rounded.Shield,
                            checked = settings.safeBrowserStrictMonitor,
                            onCheckedChange = onSetStrictBrowser,
                        )
                        SettingSwitchRow(
                            title = "Bóng trợ lý AI nổi trong app",
                            subtitle = "Kéo thả để chat & gọi thoại nhanh 24/7",
                            icon = Icons.Rounded.SmartToy,
                            checked = settings.floatingAiBubbleEnabled,
                            onCheckedChange = onSetFloatingAiBubble,
                        )
                        SettingSwitchRow(
                            title = "Thông báo bảo mật cục bộ",
                            subtitle = "Gửi cảnh báo khi phát hiện rủi ro cao",
                            icon = Icons.Rounded.NotificationsActive,
                            checked = settings.notificationsEnabled,
                            onCheckedChange = onSetNotifications,
                        )
                        SettingSwitchRow(
                            title = "Nhắc cảnh giác app lạ",
                            subtitle = "Giữ điểm bảo vệ và nhắc rà soát cài đặt",
                            icon = Icons.Rounded.Shield,
                            checked = settings.warnNewApps,
                            onCheckedChange = onSetWarnNewApps,
                        )
                    }
                }
            }

            item {
                AiNoticeBanner(notice = aiSetupNotice)
            }
        }
    }
}

@Composable
fun ProtectionSetupScreen(
    settings: SecGuardSettings,
    isGuardRunning: Boolean,
    onSetBackgroundGuard: (Boolean) -> Unit,
    onSetAutoForwardSafeLinks: (Boolean) -> Unit,
    onSetAutoCheckClipboard: (Boolean) -> Unit,
    onSetAutoBlockBlacklist: (Boolean) -> Unit,
    onSetNotifications: (Boolean) -> Unit,
    onSetStrictBrowser: (Boolean) -> Unit,
    onSetFloatingAiBubble: (Boolean) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val ext = MaterialTheme.secColors
    var roleHeld by remember { mutableStateOf(isCallScreeningRoleHeld(context)) }
    var browserHeld by remember { mutableStateOf(isDefaultBrowserHeld(context)) }

    val roleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        roleHeld = isCallScreeningRoleHeld(context)
        browserHeld = isDefaultBrowserHeld(context)
    }

    val doneCount = listOf(
        settings.backgroundGuardEnabled || isGuardRunning,
        browserHeld,
        roleHeld || settings.autoBlockBlacklist,
        settings.autoCheckClipboard,
        settings.safeBrowserStrictMonitor,
    ).count { it }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SecGuardSubTopBar(title = "Trung tâm Bảo vệ Tự động", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = if (doneCount >= 4) ext.safeBg else MaterialTheme.colorScheme.primaryContainer,
                    border = BorderStroke(
                        1.dp,
                        (if (doneCount >= 4) ext.safeFg else MaterialTheme.colorScheme.primary).copy(alpha = 0.35f),
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Đã kích hoạt $doneCount/5 lớp tự động",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        )
                        Text(
                            text = "Bật đầy đủ để mỗi link từ Zalo/SMS/QR đều được quét trước và máy được canh gác chạy nền 24/7.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            item {
                WizardStepCard(
                    title = "Bước 1: Chạy nền canh gác 24/7",
                    subtitle = "Tự kiểm tra ADB, proxy HTTP, quyền cài APK ngoài và báo động tức thời qua thông báo.",
                    done = settings.backgroundGuardEnabled || isGuardRunning,
                    buttonLabel = "Bật canh gác nền",
                    onClick = { onSetBackgroundGuard(true) },
                )
            }

            item {
                WizardStepCard(
                    title = "Bước 2: Lá chắn mở Link & QR toàn máy",
                    subtitle = "Chọn SecGuard làm ứng dụng mở liên kết mặc định để tự quét MỌI link bấm từ Zalo, Messenger, SMS hoặc app QR.",
                    done = browserHeld,
                    buttonLabel = "Mở cài đặt mặc định",
                    onClick = {
                        onSetAutoForwardSafeLinks(true)
                        onSetStrictBrowser(true)
                        val intent = Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { roleLauncher.launch(intent) }.onFailure {
                            runCatching {
                                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                            }
                        }
                    },
                )
            }

            item {
                WizardStepCard(
                    title = "Bước 3: Chặn cuộc gọi lừa đảo mặc định",
                    subtitle = "Số trong Danh sách đen bị chặn trực tiếp trước khi đổ chuông và ghi vào Cảnh báo.",
                    done = roleHeld,
                    buttonLabel = "Đặt làm chặn cuộc gọi",
                    onClick = {
                        onSetAutoBlockBlacklist(true)
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                            val rm = context.getSystemService(RoleManager::class.java)
                            if (rm != null && rm.isRoleAvailable(RoleManager.ROLE_CALL_SCREENING)) {
                                roleLauncher.launch(rm.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
                            }
                        }
                    },
                )
            }

            item {
                WizardStepCard(
                    title = "Bước 4: Tự quét Clipboard & Thông báo",
                    subtitle = "Tự nhắc quét ngay khi bạn sao chép link/số điện thoại lạ và bật đầy đủ thông báo nguy hiểm.",
                    done = settings.autoCheckClipboard && settings.notificationsEnabled,
                    buttonLabel = "Bật tự động",
                    onClick = {
                        onSetAutoCheckClipboard(true)
                        onSetNotifications(true)
                        onSetFloatingAiBubble(true)
                    },
                )
            }

            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Security, null, tint = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "Phối hợp với bảo mật Android",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                        Text(
                            text = "Kết hợp SecGuard với Google Play Protect và cập nhật hệ thống Android để tăng tối đa lớp bảo vệ khỏi mã độc.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Text("Bảo mật máy")
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent("com.google.android.gms.security.settings.VerifyAppsSettingsActivity")
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                        )
                                    }.onFailure {
                                        runCatching {
                                            context.startActivity(
                                                Intent(Settings.ACTION_SECURITY_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                            )
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Text("Play Protect")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (testTag != null) Modifier.testTag(testTag) else Modifier,
        )
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    granted: Boolean,
    onEnable: () -> Unit,
) {
    val ext = MaterialTheme.secColors
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (granted) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Icon(Icons.Rounded.CheckCircle, null, tint = ext.safeFg, modifier = Modifier.size(18.dp))
                Text("Đã bật", style = MaterialTheme.typography.labelMedium, color = ext.safeFg)
            }
        } else {
            Button(
                onClick = onEnable,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.heightIn(min = 40.dp),
            ) {
                Text("Bật")
            }
        }
    }
}

@Composable
private fun WizardStepCard(
    title: String,
    subtitle: String,
    done: Boolean,
    buttonLabel: String,
    onClick: () -> Unit,
) {
    val ext = MaterialTheme.secColors
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (done) ext.safeFg.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold), modifier = Modifier.weight(1f))
                if (done) {
                    Spacer(Modifier.width(8.dp))
                    Text("Xong", style = MaterialTheme.typography.labelLarge.copy(color = ext.safeFg, fontWeight = FontWeight.Bold))
                }
            }
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (!done) {
                Button(
                    onClick = onClick,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Text(buttonLabel)
                }
            }
        }
    }
}
