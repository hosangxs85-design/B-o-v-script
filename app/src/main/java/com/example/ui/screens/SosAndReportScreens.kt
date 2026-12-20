package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.components.SecGuardSubTopBar
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SecBlue
import com.example.ui.theme.SecRed
import com.example.ui.theme.secColors

private fun dialNumber(context: Context, number: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

private fun sendSms156(context: Context, body: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:156")).apply {
                putExtra("sms_body", body)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            },
        )
    }
}

private fun openUrlExternally(context: Context, url: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

@Composable
fun SosScamScreen(
    onOpenAppCheck: () -> Unit,
    onOpenReport: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val ext = MaterialTheme.secColors

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SecGuardSubTopBar(title = "Bị lừa rồi phải làm gì", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = ext.dangerFg,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Bình tĩnh. Làm ngay từng bước.",
                            style = MaterialTheme.typography.titleLarge.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Text(
                            text = "Báo ngân hàng càng sớm, càng có cơ hội giữ lại tiền.",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.92f)),
                        )
                    }
                }
            }

            item {
                StepActionCard(
                    step = 1,
                    title = "Gọi ngay ngân hàng của bạn",
                    body = "Nhờ khóa tài khoản, khóa thẻ. Số tổng đài in ở mặt sau thẻ ATM hoặc trong app ngân hàng.",
                    badgeColor = SecRed,
                )
            }
            item {
                StepActionCard(
                    step = 2,
                    title = "Tắt mạng điện thoại",
                    body = "Bật chế độ máy bay nếu kẻ gian bảo bạn cài app hoặc máy có dấu hiệu tự bấm.",
                    badgeColor = SecRed,
                    actionLabel = "Mở cài đặt chế độ máy bay",
                    onAction = {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_AIRPLANE_MODE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                            )
                        }
                    },
                )
            }
            item {
                StepActionCard(
                    step = 3,
                    title = "Gỡ app lạ vừa cài theo lời họ",
                    body = "Nhất là app giả ngân hàng, thuế, điện lực, dịch vụ công.",
                    badgeColor = SecRed,
                    actionLabel = "Tìm & gỡ app lạ",
                    onAction = onOpenAppCheck,
                )
            }
            item {
                StepActionCard(
                    step = 4,
                    title = "Đổi mật khẩu ngay",
                    body = "Đổi mật khẩu app ngân hàng, Zalo, Facebook, email bằng một máy khác nếu có thể.",
                    badgeColor = SecRed,
                )
            }
            item {
                StepActionCard(
                    step = 5,
                    title = "Báo công an & tổng đài 156",
                    body = "Đến công an nơi gần nhất hoặc gọi 113. Mang theo ảnh chụp tin nhắn, số tài khoản đã chuyển.",
                    badgeColor = SecRed,
                    actionLabel = "Gọi 113",
                    onAction = { dialNumber(context, "113") },
                    secondaryLabel = "Báo 156",
                    onSecondary = onOpenReport,
                )
            }
        }
    }
}

@Composable
fun ReportScamScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var category by remember { mutableStateOf("LD") } // LD, S, V
    var phone by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    val smsPreview = "$category ${phone.trim()} ${content.trim()}".trim()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SecGuardSubTopBar(title = "Báo lừa đảo, tin rác", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFD97706),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Cách nhanh nhất: gọi 156",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                            ),
                        )
                        Text(
                            text = "Miễn phí, gọi được từ mọi nhà mạng. Kể lại cho tổng đài viên số điện thoại và nội dung lừa đảo.",
                            style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.92f)),
                        )
                        Button(
                            onClick = { dialNumber(context, "156") },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color(0xFFB45309),
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("call_156_button"),
                        ) {
                            Icon(Icons.Rounded.Call, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Gọi 156 (miễn phí)")
                        }
                    }
                }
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
                        Text("Hoặc nhắn tin báo (miễn phí)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("LD" to "Lừa đảo", "S" to "Tin rác", "V" to "Gọi rác").forEach { (code, label) ->
                                FilterChip(
                                    selected = category == code,
                                    onClick = { category = code },
                                    label = { Text(label) },
                                )
                            }
                        }
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text("Số điện thoại của kẻ gian") },
                            placeholder = { Text("0812345678") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMono),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = content,
                            onValueChange = { content = it },
                            label = { Text("Họ nói gì, nhắn gì? (ngắn gọn)") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                        ) {
                            Text(
                                text = "Tin sẽ gửi 156: $smsPreview",
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                            )
                        }
                        Button(
                            onClick = { sendSms156(context, smsPreview) },
                            enabled = phone.isNotBlank() || content.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("sms_156_button"),
                        ) {
                            Icon(Icons.Rounded.Send, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Soạn tin gửi 156")
                        }
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Cách khác", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        OutlinedButton(
                            onClick = { dialNumber(context, "113") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.Call, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Gọi công an 113")
                        }
                        OutlinedButton(
                            onClick = { openUrlExternally(context, "https://canhbao.khonggianmang.vn") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Icon(Icons.Rounded.Language, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Báo trên canhbao.khonggianmang.vn")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LostPhoneScreen(onBack: () -> Unit) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SecGuardSubTopBar(title = "Mất điện thoại", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                TipCard("Dùng máy của người thân hoặc máy tính để làm ngay các bước dưới đây.")
            }
            item {
                StepActionCard(
                    step = 1,
                    title = "Tìm máy trên bản đồ",
                    body = "Vào trang Tìm thiết bị của Google, đăng nhập bằng tài khoản Gmail trên máy bị mất.",
                    badgeColor = SecBlue,
                    actionLabel = "Mở trang Tìm thiết bị",
                    onAction = { openUrlExternally(context, "https://www.google.com/android/find/") },
                )
            }
            item {
                StepActionCard(
                    step = 2,
                    title = "Khóa máy hoặc xóa dữ liệu từ xa",
                    body = "Trên trang đó chọn \"Khóa thiết bị\". Nếu không lấy lại được, chọn \"Xóa dữ liệu\".",
                    badgeColor = SecBlue,
                )
            }
            item {
                StepActionCard(
                    step = 3,
                    title = "Gọi ngân hàng khóa app ngân hàng",
                    body = "Ngăn kẻ gian truy cập và chuyển tiền ngay lập tức.",
                    badgeColor = SecBlue,
                )
            }
            item {
                StepActionCard(
                    step = 4,
                    title = "Gọi nhà mạng khóa SIM",
                    body = "Kẻ gian có SIM là nhận được mã OTP. Chọn nhà mạng của bạn ở bên dưới.",
                    badgeColor = SecBlue,
                )
            }
            item {
                StepActionCard(
                    step = 5,
                    title = "Đổi mật khẩu Gmail, Zalo, Facebook",
                    body = "Đăng xuất tất cả thiết bị cũ khỏi tài khoản quan trọng.",
                    badgeColor = SecBlue,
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
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("Gọi nhà mạng (miễn phí)", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        CarrierButton("Viettel", "18008098") { dialNumber(context, "18008098") }
                        CarrierButton("VinaPhone", "18001091") { dialNumber(context, "18001091") }
                        CarrierButton("MobiFone", "18001090") { dialNumber(context, "18001090") }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepActionCard(
    step: Int,
    title: String,
    body: String,
    badgeColor: Color,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(badgeColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "$step",
                        style = MaterialTheme.typography.labelLarge.copy(
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                        ),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                    Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (actionLabel != null && onAction != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onAction,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Text(actionLabel)
                    }
                    if (secondaryLabel != null && onSecondary != null) {
                        Button(
                            onClick = onSecondary,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(secondaryLabel)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CarrierButton(name: String, hotline: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(name, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
            Text(hotline, style = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono))
        }
    }
}
