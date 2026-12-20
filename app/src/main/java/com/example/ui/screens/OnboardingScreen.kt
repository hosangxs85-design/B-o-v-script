package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R

private data class OnboardingPage(
    val title: String,
    val description: String,
    val buttonLabel: String,
)

@Composable
fun OnboardingScreen(
    onFinished: () -> Unit,
) {
    val pages = remember {
        listOf(
            OnboardingPage(
                title = "Chào bạn!",
                description = "SecGuard giúp bạn tránh bị lừa qua điện thoại: cuộc gọi lạ, tin nhắn giả, đường link độc và mã QR giả.",
                buttonLabel = "Tiếp tục",
            ),
            OnboardingPage(
                title = "Quét sâu trước khi mở",
                description = "Mỗi đường link hay mã QR đều được phân tích rủi ro chi tiết. Nếu vẫn muốn mở, bạn được giám sát trong Trình duyệt an toàn.",
                buttonLabel = "Tiếp tục",
            ),
            OnboardingPage(
                title = "Chặn số & Trợ lý 24/7",
                description = "Tự động từ chối cuộc gọi trong danh sách đen, dọn rác định kỳ và luôn có Bóng trợ lý sẵn sàng hỗ trợ bằng giọng nói.",
                buttonLabel = "Bắt đầu bảo vệ",
            ),
        )
    }

    var pageIndex by remember { mutableIntStateOf(0) }
    val page = pages[pageIndex]

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF1769E0), Color(0xFF1D7CF2), Color(0xFF0E53BA)),
                ),
            )
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        TextButton(
            onClick = onFinished,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
                .testTag("onboarding_skip_button"),
        ) {
            Text(
                text = "Bỏ qua",
                color = Color.White.copy(alpha = 0.92f),
                style = MaterialTheme.typography.labelLarge,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Spacer(modifier = Modifier.weight(1f))

            Image(
                painter = painterResource(id = R.drawable.img_onboarding_shield_1797750177933),
                contentDescription = "Minh họa khiên bảo vệ SecGuard",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(28.dp)),
                contentScale = ContentScale.Crop,
            )

            Spacer(modifier = Modifier.height(36.dp))

            Text(
                text = page.title,
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                ),
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = page.description,
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = Color.White.copy(alpha = 0.92f),
                ),
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.weight(1f))

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                pages.forEachIndexed { idx, _ ->
                    Box(
                        modifier = Modifier
                            .height(7.dp)
                            .width(if (idx == pageIndex) 26.dp else 7.dp)
                            .clip(CircleShape)
                            .background(
                                if (idx == pageIndex) Color.White else Color.White.copy(alpha = 0.4f),
                            ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    if (pageIndex < pages.lastIndex) {
                        pageIndex++
                    } else {
                        onFinished()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF135DD8),
                ),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 54.dp)
                    .testTag("onboarding_next_button"),
            ) {
                Text(
                    text = page.buttonLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}
