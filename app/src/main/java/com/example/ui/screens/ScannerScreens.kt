package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ai.AiThreatExplanation
import com.example.data.AlertType
import com.example.security.ThreatReport
import com.example.ui.components.SecGuardSubTopBar
import com.example.ui.components.ThreatReportCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.secColors

private fun launchSmsReport(context: android.content.Context, body: String) {
    val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:156")).apply {
        putExtra("sms_body", body)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching { context.startActivity(intent) }
}

@Composable
fun MessageScanScreen(
    initialText: String?,
    activeReport: ThreatReport?,
    aiExplanation: AiThreatExplanation?,
    isAiExplaining: Boolean,
    aiSetupNotice: String,
    onScanMessage: (String) -> Unit,
    onBlockDomain: (String) -> Unit,
    onOpenSafeBrowser: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var text by remember { mutableStateOf(initialText.orEmpty()) }
    var feedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialText) {
        if (!initialText.isNullOrBlank()) {
            text = initialText
            onScanMessage(initialText)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SecGuardSubTopBar(title = "Tin nhắn lạ", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                TipCard("Nhận tin lạ qua Zalo, Messenger hay SMS? Bấm giữ vào tin → Sao chép → quay lại đây bấm \"Dán vào\" hoặc chia sẻ thẳng sang SecGuard.")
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
                        Text("Nội dung tin nhắn", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        OutlinedTextField(
                            value = text,
                            onValueChange = { text = it },
                            placeholder = { Text("Dán tin nhắn vào đây...") },
                            minLines = 4,
                            maxLines = 8,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("message_scan_input"),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    clipboard.getText()?.text?.let { text = it }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("message_paste_button"),
                            ) {
                                Icon(Icons.Rounded.ContentPaste, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Dán vào")
                            }
                            Button(
                                onClick = {
                                    if (text.isNotBlank()) {
                                        feedback = null
                                        onScanMessage(text)
                                    }
                                },
                                enabled = text.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("message_check_button"),
                            ) {
                                Icon(Icons.Rounded.Search, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Kiểm tra")
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val samples = listOf(
                                "Mẫu OTP ngân hàng" to "Vietcombank: Tai khoan bi khoa. Vui long nhap ma OTP tai vietcombank-xacthuc.top ngay!",
                                "Mẫu việc nhẹ" to "Tuyen cong tac vien viec nhe luong cao chot don nhan hoa hong ngay hom nay.",
                            )
                            items(samples) { (label, content) ->
                                AssistChip(
                                    onClick = {
                                        text = content
                                        onScanMessage(content)
                                    },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                }
            }

            if (activeReport != null && activeReport.type == AlertType.MESSAGE) {
                item {
                    ThreatReportCard(
                        report = activeReport,
                        aiExplanation = aiExplanation,
                        isAiExplaining = isAiExplaining,
                        aiSetupNotice = aiSetupNotice,
                        onBlockTarget = activeReport.extractedDomain?.let { dom ->
                            {
                                onBlockDomain(dom)
                                feedback = "Đã thêm tên miền $dom vào Danh sách chặn."
                            }
                        },
                        blockButtonLabel = "Chặn link này",
                        onSecondaryAction = {
                            launchSmsReport(context, "LD ${activeReport.target.take(120)}")
                        },
                        secondaryActionLabel = "Báo 156",
                        onOpenInSafeBrowser = onOpenSafeBrowser,
                    )
                }
            }

            if (feedback != null) {
                item {
                    Text(
                        text = feedback!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.secColors.safeFg,
                    )
                }
            }
        }
    }
}

@Composable
fun PhoneScanScreen(
    activeReport: ThreatReport?,
    aiExplanation: AiThreatExplanation?,
    isAiExplaining: Boolean,
    aiSetupNotice: String,
    onScanPhone: (String) -> Unit,
    onBlockPhone: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    var phone by remember { mutableStateOf("") }
    var feedback by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SecGuardSubTopBar(title = "Số điện thoại lạ", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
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
                        Text("Số điện thoại", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            placeholder = { Text("Ví dụ: 0912 345 678 hoặc +224...") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMono),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("phone_scan_input"),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { clipboard.getText()?.text?.let { phone = it.trim() } },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.ContentPaste, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Dán vào")
                            }
                            Button(
                                onClick = {
                                    if (phone.isNotBlank()) {
                                        feedback = null
                                        onScanPhone(phone)
                                    }
                                },
                                enabled = phone.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("phone_check_button"),
                            ) {
                                Icon(Icons.Rounded.Search, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Kiểm tra")
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val samples = listOf(
                                "+224 123 4567" to "+2241234567",
                                "1900 8888" to "19008888",
                                "156 (an toàn)" to "156",
                            )
                            items(samples) { (label, num) ->
                                AssistChip(
                                    onClick = {
                                        phone = num
                                        onScanPhone(num)
                                    },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                }
            }

            if (activeReport != null && activeReport.type == AlertType.CALL) {
                item {
                    ThreatReportCard(
                        report = activeReport,
                        aiExplanation = aiExplanation,
                        isAiExplaining = isAiExplaining,
                        aiSetupNotice = aiSetupNotice,
                        onBlockTarget = {
                            onBlockPhone(activeReport.target)
                            feedback = "Đã thêm ${activeReport.displayTarget} vào Danh sách chặn."
                        },
                        blockButtonLabel = "Chặn số này",
                        onSecondaryAction = {
                            launchSmsReport(context, "LD ${activeReport.displayTarget} goi lua dao")
                        },
                        secondaryActionLabel = "Báo lên 156",
                    )
                }
            }

            if (feedback != null) {
                item {
                    Text(
                        text = feedback!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.secColors.safeFg,
                    )
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("Nhớ kỹ", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text("• Công an không bao giờ gọi điện bắt chuyển tiền hay làm việc qua Zalo.", style = MaterialTheme.typography.bodySmall)
                        Text("• Ngân hàng không bao giờ hỏi mã OTP hoặc mật khẩu qua điện thoại.", style = MaterialTheme.typography.bodySmall)
                        Text("• Cuộc gọi nhỡ từ đầu số nước ngoài lạ: đừng gọi lại kẻo bị trừ tiền.", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}

@Composable
fun LinkScanScreen(
    initialUrl: String?,
    activeReport: ThreatReport?,
    aiExplanation: AiThreatExplanation?,
    isAiExplaining: Boolean,
    aiSetupNotice: String,
    onScanUrl: (String) -> Unit,
    onBlockDomain: (String) -> Unit,
    onOpenSafeBrowser: (String) -> Unit,
    onBack: () -> Unit,
) {
    val clipboard = LocalClipboardManager.current
    var url by remember { mutableStateOf(initialUrl.orEmpty()) }
    var feedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(initialUrl) {
        if (!initialUrl.isNullOrBlank()) {
            url = initialUrl
            onScanUrl(initialUrl)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SecGuardSubTopBar(title = "Đường link", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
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
                        Text("Đường link cần kiểm tra", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        OutlinedTextField(
                            value = url,
                            onValueChange = { url = it },
                            placeholder = { Text("https://...") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMono),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("link_scan_input"),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { clipboard.getText()?.text?.let { url = it.trim() } },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.ContentPaste, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Dán vào")
                            }
                            Button(
                                onClick = {
                                    if (url.isNotBlank()) {
                                        feedback = null
                                        onScanUrl(url)
                                    }
                                },
                                enabled = url.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("link_check_button"),
                            ) {
                                Icon(Icons.Rounded.Search, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Kiểm tra")
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            val samples = listOf(
                                "Thử link giả @" to "https://vietcombank.com.vn@login-verify.top/otp",
                                "Thử link tải APK" to "http://thuedientu-capnhat.xyz/app.apk",
                                "Trang an toàn" to "https://vietcombank.com.vn",
                            )
                            items(samples) { (label, link) ->
                                AssistChip(
                                    onClick = {
                                        url = link
                                        onScanUrl(link)
                                    },
                                    label = { Text(label) },
                                )
                            }
                        }
                    }
                }
            }

            if (activeReport != null && activeReport.type == AlertType.LINK) {
                item {
                    ThreatReportCard(
                        report = activeReport,
                        aiExplanation = aiExplanation,
                        isAiExplaining = isAiExplaining,
                        aiSetupNotice = aiSetupNotice,
                        onBlockTarget = activeReport.extractedDomain?.let { dom ->
                            {
                                onBlockDomain(dom)
                                feedback = "Đã chặn tên miền $dom — các lần quét sau sẽ báo đỏ ngay."
                            }
                        },
                        blockButtonLabel = "Chặn trang này",
                        onOpenInSafeBrowser = onOpenSafeBrowser,
                    )
                }
            }

            if (feedback != null) {
                item {
                    Text(
                        text = feedback!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.secColors.safeFg,
                    )
                }
            }

            item {
                TipCard("Mẹo: Trong Zalo hay Messenger, bấm giữ link → Chia sẻ → chọn SecGuard. Liên kết sẽ được phân tích chi tiết trước khi mở.")
            }
        }
    }
}

@Composable
fun TransferCheckScreen(
    onOpenSos: () -> Unit,
    onBack: () -> Unit,
) {
    val questions = remember {
        listOf(
            "Bạn chưa từng gặp người này ngoài đời?",
            "Họ tự xưng là công an, tòa án, ngân hàng hay cán bộ nhà nước?",
            "Họ hối thúc phải chuyển ngay, dọa sẽ bị bắt hoặc bị khóa tài khoản?",
            "Họ dặn bạn giữ bí mật, không được kể với người nhà?",
            "Họ hứa cho lãi cao, trúng thưởng, hoặc bắt nộp phí trước mới được nhận tiền?",
            "Họ đòi mã OTP, mật khẩu, hoặc bảo bạn cài app, bấm vào link?",
        )
    }
    val answers = remember { mutableStateMapOf<Int, Boolean>() }
    val redFlags = answers.values.count { it }
    val ext = MaterialTheme.secColors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SecGuardSubTopBar(title = "Trước khi chuyển tiền", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = "Trả lời thật lòng từng câu. Chỉ cần một câu \"Có\" ở mục quan trọng là nên dừng lại.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (answers.isNotEmpty()) {
                item {
                    val isRisk = redFlags > 0
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isRisk) ext.dangerBg else ext.safeBg,
                        border = BorderStroke(1.dp, (if (isRisk) ext.dangerFg else ext.safeFg).copy(alpha = 0.4f)),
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
                                Icon(
                                    Icons.Rounded.Warning,
                                    null,
                                    tint = if (isRisk) ext.dangerFg else ext.safeFg,
                                )
                                Text(
                                    text = if (isRisk) "DỪNG LẠI! Có $redFlags dấu hiệu lừa đảo" else "Chưa thấy dấu hiệu cảnh báo",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        color = if (isRisk) ext.dangerFg else ext.safeFg,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                )
                            }
                            Text(
                                text = if (isRisk) {
                                    "Tuyệt đối chưa chuyển tiền ngay. Hãy gọi trực tiếp cho người thân hoặc ngân hàng để xác minh."
                                } else {
                                    "Vẫn hãy kiểm tra kỹ tên người nhận hiển thị trên ứng dụng ngân hàng."
                                },
                                style = MaterialTheme.typography.bodySmall,
                            )
                            if (isRisk) {
                                Button(
                                    onClick = onOpenSos,
                                    colors = ButtonDefaults.buttonColors(containerColor = ext.dangerFg),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text("Xem hướng dẫn SOS ngay")
                                }
                            }
                        }
                    }
                }
            }

            items(questions.size) { index ->
                val current = answers[index]
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "${index + 1}. ${questions[index]}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            val yesSelected = current == true
                            val noSelected = current == false
                            Button(
                                onClick = { answers[index] = true },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (yesSelected) ext.dangerFg else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (yesSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Text("Có")
                            }
                            Button(
                                onClick = { answers[index] = false },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (noSelected) ext.safeFg else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (noSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp),
                            ) {
                                Text("Không")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AppCheckScreen(
    activeReport: ThreatReport?,
    aiExplanation: AiThreatExplanation?,
    isAiExplaining: Boolean,
    aiSetupNotice: String,
    onScanApp: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var query by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SecGuardSubTopBar(title = "Kiểm tra ứng dụng", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                TipCard("Để bảo vệ quyền riêng tư theo chuẩn Google Play, SecGuard không quét ngầm toàn bộ danh sách app. Hãy nhập tên ứng dụng bạn nghi ngờ hoặc mở Cài đặt hệ thống để kiểm tra quyền nhạy cảm.")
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
                        Text("Tên ứng dụng / gói cần kiểm tra", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("Ví dụ: Thuế điện tử, VNeID fake, Game Mod...") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("app_check_input"),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { if (query.isNotBlank()) onScanApp(query) },
                                enabled = query.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("app_check_button"),
                            ) {
                                Icon(Icons.Rounded.Search, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Phân tích rủi ro")
                            }
                            OutlinedButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS)
                                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Icon(Icons.Rounded.SettingsApplications, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Mở Cài đặt App")
                            }
                        }
                    }
                }
            }

            if (activeReport != null && activeReport.type == AlertType.APP) {
                item {
                    ThreatReportCard(
                        report = activeReport,
                        aiExplanation = aiExplanation,
                        isAiExplaining = isAiExplaining,
                        aiSetupNotice = aiSetupNotice,
                        onSecondaryAction = {
                            runCatching {
                                context.startActivity(
                                    Intent(Settings.ACTION_MANAGE_ALL_APPLICATIONS_SETTINGS)
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                                )
                            }
                        },
                        secondaryActionLabel = "Xem & gỡ app",
                    )
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("Dấu hiệu ứng dụng chứa mã độc:", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Text("• Tải từ file .apk gửi qua Zalo/SMS, không có trên Google Play.", style = MaterialTheme.typography.bodySmall)
                        Text("• Đòi quyền Trợ năng (Accessibility) hoặc Đọc thông báo để lấy OTP.", style = MaterialTheme.typography.bodySmall)
                        Text("• Mạo danh Thuế điện tử, VNeID, Công an hoặc EVN.", style = MaterialTheme.typography.bodySmall)
                        Spacer(Modifier.height(4.dp))
                        Text("Mẹo: Vào Cài đặt → Ứng dụng → Quyền truy cập đặc biệt để thu hồi ngay.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}

@Composable
internal fun TipCard(text: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = Icons.Rounded.Info,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }
}
