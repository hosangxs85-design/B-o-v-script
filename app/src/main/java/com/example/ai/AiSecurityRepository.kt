package com.example.ai

import com.example.security.ThreatReport
import kotlinx.coroutines.delay

data class AiChatMessage(
    val id: Long = System.nanoTime(),
    val isUser: Boolean,
    val text: String,
    val isPlaceholderSample: Boolean = false,
    val timestamp: Long = System.currentTimeMillis(),
)

data class AiThreatExplanation(
    val summary: String,
    val deepWarnings: List<String>,
    val isPlaceholderSample: Boolean = true,
)

/**
 * Single interface for all generative AI security assistance features.
 * When Firebase AI Logic is enabled, replace PlaceholderAiSecurityRepository
 * with a Firebase.ai implementation.
 */
interface AiSecurityRepository {
    val isLiveGeminiConnected: Boolean
    val setupNotice: String

    suspend fun explainThreat(report: ThreatReport): AiThreatExplanation
    suspend fun chatWithAssistant(
        userMessage: String,
        protectionScore: Int,
        blacklistCount: Int,
        alertCount: Int,
    ): AiChatMessage
}

/**
 * Placeholder implementation used because Firebase setup was declined.
 * All outputs are clearly labeled as sample responses and include a notice
 * that live Gemini AI requires Firebase AI Logic.
 */
class PlaceholderAiSecurityRepository : AiSecurityRepository {
    override val isLiveGeminiConnected: Boolean = false
    override val setupNotice: String =
        "Phản hồi mẫu ngoại tuyến — Tính năng Gemini AI trực tuyến cần bật Firebase AI Logic."

    override suspend fun explainThreat(report: ThreatReport): AiThreatExplanation {
        delay(350)
        val summary = buildString {
            append("[Phản hồi mẫu] Đánh giá nhanh cho \"${report.displayTarget}\": ")
            append("mức rủi ro cục bộ ${report.riskScore}/100 (${report.headline}). ")
            append("Dựa trên kiểm tra cấu trúc cục bộ, bạn nên: ")
            append(report.recommendations.firstOrNull() ?: "cẩn trọng trước khi thao tác.")
        }
        return AiThreatExplanation(
            summary = summary,
            deepWarnings = report.hiddenRisks,
            isPlaceholderSample = true,
        )
    }

    override suspend fun chatWithAssistant(
        userMessage: String,
        protectionScore: Int,
        blacklistCount: Int,
        alertCount: Int,
    ): AiChatMessage {
        delay(450)
        val q = userMessage.lowercase()
        val body = when {
            q.contains("link") || q.contains("đường dẫn") || q.contains("url") ->
                "[Phản hồi mẫu] Để kiểm tra link nghi ngờ, hãy dán vào mục \"Đường link\" hoặc chia sẻ trực tiếp từ Zalo/Messenger sang SecGuard. Tôi sẽ soi dấu @, tên miền giả ngân hàng và cho phép mở qua Trình duyệt giám sát nếu bạn muốn."
            q.contains("chặn") || q.contains("cuộc gọi") || q.contains("số") ->
                "[Phản hồi mẫu] Hiện có $blacklistCount mục trong Danh sách chặn. Bạn có thể bật vai trò \"Chặn cuộc gọi lừa đảo\" trong mục Cài đặt để SecGuard tự động từ chối cuộc gọi từ số đã chặn."
            q.contains("virus") || q.contains("dọn") || q.contains("chậm") || q.contains("rác") ->
                "[Phản hồi mẫu] Điểm bảo vệ hiện tại là $protectionScore/100. Vào tab \"Máy của tôi\" và bấm \"Quét & Dọn dẹp ngay\" để kiểm tra cài đặt hệ thống và xóa bộ nhớ đệm ứng dụng."
            q.contains("lừa") || q.contains("chuyển tiền") || q.contains("otp") || q.contains("ngân hàng") ->
                "[Phản hồi mẫu] Nguyên tắc vàng: Công an, ngân hàng và cơ quan thuế KHÔNG BAO GIỜ yêu cầu đọc mã OTP hoặc cài app qua file .apk. Nếu lỡ chuyển tiền, mở ngay mục \"Bị lừa rồi phải làm gì\" (SOS) trong tab Kiểm tra để khóa thẻ và báo 156/113."
            q.contains("trạng thái") || q.contains("máy") || q.contains("tổng quan") || q.contains("live") ->
                "[Phản hồi mẫu] Tình trạng máy trực tiếp: Điểm bảo vệ $protectionScore/100 • $blacklistCount mục đang chặn • $alertCount cảnh báo đã ghi nhận. Hãy rà soát các mục màu đỏ trong tab \"Máy của tôi\" để tăng điểm lên 100."
            else ->
                "[Phản hồi mẫu] Tôi là Trợ lý SecGuard. Bạn có thể hỏi tôi cách kiểm tra link/QR lừa đảo, chặn số làm phiền, dọn rác hoặc xử lý khẩn cấp khi nghi bị lừa tiền. (Kết nối Gemini AI trực tuyến cần bật Firebase AI Logic.)"
        }
        return AiChatMessage(
            isUser = false,
            text = body,
            isPlaceholderSample = true,
        )
    }
}
