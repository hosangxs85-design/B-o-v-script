package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CallEnd
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.ai.AiChatMessage
import com.example.ai.VoiceAssistantManager
import com.example.ui.theme.SecBlue
import com.example.ui.theme.SecGreen
import com.example.ui.theme.SecRed
import kotlin.math.roundToInt

@Composable
fun FloatingAiBubble(
    protectionScore: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val infinite = rememberInfiniteTransition(label = "aiPulse")
    val pulse by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(tween(1400), RepeatMode.Reverse),
        label = "pulse",
    )

    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val bubblePx = with(density) { 60.dp.toPx() }
        val maxX = with(density) { maxWidth.toPx() } - bubblePx - with(density) { 12.dp.toPx() }
        val maxY = with(density) { maxHeight.toPx() } - bubblePx - with(density) { 96.dp.toPx() }

        var offsetX by remember(maxX) { mutableFloatStateOf(maxX.coerceAtLeast(12f)) }
        var offsetY by remember(maxY) { mutableFloatStateOf((maxY * 0.88f).coerceAtLeast(120f)) }

        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .size(60.dp)
                .scale(pulse)
                .shadow(10.dp, CircleShape)
                .clip(CircleShape)
                .background(Brush.linearGradient(listOf(Color(0xFF2563EB), Color(0xFF06B6D4))))
                .border(2.dp, Color.White, CircleShape)
                .pointerInput(maxX, maxY) {
                    detectDragGestures { change, dragAmount ->
                        change.consume()
                        offsetX = (offsetX + dragAmount.x).coerceIn(12f, maxX.coerceAtLeast(12f))
                        offsetY = (offsetY + dragAmount.y).coerceIn(80f, maxY.coerceAtLeast(80f))
                    }
                }
                .clickable(onClick = onClick)
                .testTag("floating_ai_bubble"),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_ai_assistant_1797750176994),
                contentDescription = "Mở bóng trợ lý AI SecGuard",
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape),
                contentScale = ContentScale.Crop,
            )
            // Small live score dot
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(2.dp)
                    .size(16.dp)
                    .clip(CircleShape)
                    .background(if (protectionScore >= 75) SecGreen else Color(0xFFF59E0B))
                    .border(1.5.dp, Color.White, CircleShape),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AiAssistantSheet(
    messages: List<AiChatMessage>,
    isReplying: Boolean,
    setupNotice: String,
    protectionScore: Int,
    blacklistCount: Int,
    alertCount: Int,
    onSendMessage: (String, onReply: ((String) -> Unit)?) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Chat, 1 = Chat Call (Voice)
    var inputText by remember { mutableStateOf("") }
    var isCallActive by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }
    var voiceStatus by remember { mutableStateOf("Nhấn \"Bắt đầu gọi\" để trò chuyện bằng giọng nói") }
    val listState = rememberLazyListState()

    val voiceManager = remember {
        VoiceAssistantManager(
            context = context,
            onResult = { spoken ->
                voiceStatus = "Bạn vừa nói: \"$spoken\""
                onSendMessage(spoken) { reply ->
                    // Spoken automatically inside callback
                    voiceStatus = reply.replace("[Phản hồi mẫu]", "").trim()
                }
            },
            onListeningChanged = { listening ->
                isListening = listening
                if (listening) {
                    voiceStatus = "Đang nghe bạn nói..."
                }
            },
            onError = { msg ->
                voiceStatus = msg
            },
        )
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
            val last = messages.last()
            if (!last.isUser && isCallActive) {
                voiceManager.speak(last.text)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { voiceManager.release() }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            isCallActive = true
            voiceManager.startListening()
        } else {
            voiceStatus = "Chưa có quyền Micro. Bạn vẫn có thể gõ câu hỏi ở tab Chat."
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            voiceManager.stopListening()
            voiceManager.stopSpeaking()
            onDismiss()
        },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 480.dp, max = 660.dp)
                .padding(horizontal = 16.dp)
                .padding(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_ai_assistant_1797750176994),
                    contentDescription = "Trợ lý AI",
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape),
                    contentScale = ContentScale.Crop,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Trợ lý SecGuard 24/7",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    )
                    Text(
                        text = "Bảo vệ: $protectionScore/100 • Chặn: $blacklistCount • Cảnh báo: $alertCount",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Đóng")
                }
            }

            AiNoticeBanner(notice = setupNotice)

            TabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = {
                        selectedTab = 0
                        voiceManager.stopListening()
                    },
                    text = { Text("Chat nhanh") },
                    icon = { Icon(Icons.Rounded.ChatBubble, null, Modifier.size(18.dp)) },
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Chat Call (Live)") },
                    icon = { Icon(Icons.Rounded.Call, null, Modifier.size(18.dp)) },
                )
            }

            if (selectedTab == 0) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    val chips = listOf(
                        "Trạng thái máy live",
                        "Cách kiểm tra link giả",
                        "Chặn cuộc gọi rác",
                        "Nghi bị lừa chuyển tiền",
                    )
                    items(chips) { prompt ->
                        AssistChip(
                            onClick = { onSendMessage(prompt, null) },
                            label = { Text(prompt, style = MaterialTheme.typography.labelMedium) },
                        )
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(messages, key = { it.id }) { msg ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(
                                    topStart = 18.dp,
                                    topEnd = 18.dp,
                                    bottomStart = if (msg.isUser) 18.dp else 4.dp,
                                    bottomEnd = if (msg.isUser) 4.dp else 18.dp,
                                ),
                                color = if (msg.isUser) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                },
                                modifier = Modifier.fillMaxWidth(0.84f),
                            ) {
                                Text(
                                    text = msg.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (msg.isUser) Color.White else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }
                    }
                    if (isReplying) {
                        item {
                            Text(
                                text = "Trợ lý đang soạn trả lời...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 4.dp),
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { inputText = it },
                        placeholder = { Text("Hỏi về link, số lạ, virus...") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("ai_chat_input"),
                    )
                    FilledIconButton(
                        onClick = {
                            if (inputText.isNotBlank()) {
                                val text = inputText
                                inputText = ""
                                onSendMessage(text, null)
                            }
                        },
                        modifier = Modifier.testTag("ai_chat_send"),
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Gửi câu hỏi")
                    }
                }
            } else {
                // Live Voice Call Mode + Live Phone Status
                val pulseTransition = rememberInfiniteTransition(label = "callPulse")
                val ringScale by pulseTransition.animateFloat(
                    initialValue = 1f,
                    targetValue = if (isListening || isCallActive) 1.22f else 1f,
                    animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
                    label = "ringScale",
                )

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    // Live Telemetry Card
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            LiveStat("Điểm an toàn", "$protectionScore/100", SecBlue)
                            LiveStat("Đang chặn", "$blacklistCount số", SecRed)
                            LiveStat("Cảnh báo", "$alertCount mục", Color(0xFFD97706))
                        }
                    }

                    Box(contentAlignment = Alignment.Center) {
                        Box(
                            modifier = Modifier
                                .size(136.dp)
                                .scale(ringScale)
                                .clip(CircleShape)
                                .background(
                                    (if (isCallActive) SecGreen else SecBlue).copy(alpha = 0.16f),
                                ),
                        )
                        Image(
                            painter = painterResource(id = R.drawable.img_ai_assistant_1797750176994),
                            contentDescription = "Gọi trợ lý AI",
                            modifier = Modifier
                                .size(104.dp)
                                .clip(CircleShape)
                                .border(
                                    3.dp,
                                    if (isCallActive) SecGreen else SecBlue,
                                    CircleShape,
                                ),
                            contentScale = ContentScale.Crop,
                        )
                    }

                    Text(
                        text = voiceStatus,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (!isCallActive) {
                            Button(
                                onClick = {
                                    val granted = ContextCompat.checkSelfPermission(
                                        context,
                                        Manifest.permission.RECORD_AUDIO,
                                    ) == PackageManager.PERMISSION_GRANTED
                                    if (granted) {
                                        isCallActive = true
                                        voiceManager.startListening()
                                    } else {
                                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SecGreen),
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier
                                    .heightIn(min = 52.dp)
                                    .testTag("start_voice_call_button"),
                            ) {
                                Icon(Icons.Rounded.Mic, null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Bắt đầu nói chuyện")
                            }
                        } else {
                            Button(
                                onClick = { voiceManager.startListening() },
                                colors = ButtonDefaults.buttonColors(containerColor = SecBlue),
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.heightIn(min = 52.dp),
                            ) {
                                Icon(Icons.Rounded.Mic, null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(if (isListening) "Đang nghe..." else "Nói tiếp")
                            }
                            Button(
                                onClick = {
                                    isCallActive = false
                                    voiceManager.stopListening()
                                    voiceManager.stopSpeaking()
                                    voiceStatus = "Đã kết thúc cuộc trò chuyện giọng nói."
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = SecRed),
                                shape = RoundedCornerShape(24.dp),
                                modifier = Modifier.heightIn(min = 52.dp),
                            ) {
                                Icon(Icons.Rounded.CallEnd, null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Kết thúc")
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            Icons.Rounded.VolumeUp,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "Dùng SpeechRecognizer & TTS trực tiếp trên thiết bị",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                color = color,
            ),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
