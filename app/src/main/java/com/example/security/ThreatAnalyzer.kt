package com.example.security

import com.example.data.AlertType
import com.example.data.ThreatLevel
import java.net.URI
import java.util.Locale

data class ThreatReport(
    val type: AlertType,
    val target: String,
    val displayTarget: String,
    val level: ThreatLevel,
    val riskScore: Int,
    val headline: String,
    val reasons: List<String>,
    val hiddenRisks: List<String>,
    val recommendations: List<String>,
    val extractedDomain: String? = null,
    val safeUrlToOpen: String? = null,
    val extractedLinks: List<String> = emptyList(),
    val extractedPhones: List<String> = emptyList(),
    val isHttps: Boolean = false,
)

object ThreatAnalyzer {
    private val suspiciousTlds = setOf(
        "top", "xyz", "click", "tk", "ml", "ga", "cf", "vip", "cc", "icu",
        "work", "buzz", "rest", "zip", "mov", "gq", "shop", "club", "loan", "bid", "site", "online",
    )

    private val shorteners = setOf(
        "bit.ly", "tinyurl.com", "t.co", "cutt.ly", "rb.gy", "is.gd", "s.id", "goo.gl", "shorturl.at",
    )

    private val protectedBrands = mapOf(
        "vietcombank" to listOf("vietcombank.com.vn"),
        "techcombank" to listOf("techcombank.com", "techcombank.com.vn"),
        "mbbank" to listOf("mbbank.com.vn"),
        "bidv" to listOf("bidv.com.vn"),
        "agribank" to listOf("agribank.com.vn"),
        "vpbank" to listOf("vpbank.com.vn"),
        "acb" to listOf("acb.com.vn"),
        "sacombank" to listOf("sacombank.com.vn"),
        "tpbank" to listOf("tpb.vn"),
        "momo" to listOf("momo.vn"),
        "zalopay" to listOf("zalopay.vn"),
        "vnpay" to listOf("vnpay.vn"),
        "vneid" to listOf("vneid.gov.vn"),
        "dichvucong" to listOf("dichvucong.gov.vn"),
        "thuedientu" to listOf("thuedientu.gdt.gov.vn"),
        "shopee" to listOf("shopee.vn"),
        "facebook" to listOf("facebook.com", "fb.com"),
        "zalo" to listOf("zalo.me"),
        "viettel" to listOf("viettel.vn", "vietteltelecom.vn"),
        "mobifone" to listOf("mobifone.vn"),
        "vinaphone" to listOf("vinaphone.com.vn"),
    )

    private val dangerousUrlKeywords = listOf(
        "login", "signin", "verify", "update", "account", "otp", "banking", "bank",
        "unlock", "security", "reward", "gift", "prize", "trungthuong", "khuyenmai",
        "xacminh", "khoataikhoan", "capnhat", "hoantien", "vayvon", "napthe",
    )

    private val highRiskInternationalPrefixes = mapOf(
        "+224" to "Guinea (+224)",
        "+231" to "Liberia (+231)",
        "+232" to "Sierra Leone (+232)",
        "+252" to "Somalia (+252)",
        "+370" to "Lithuania (+370)",
        "+371" to "Latvia (+371)",
        "+373" to "Moldova (+373)",
        "+375" to "Belarus (+375)",
        "+381" to "Serbia (+381)",
        "+674" to "Nauru (+674)",
        "+685" to "Samoa (+685)",
        "+881" to "Vệ tinh toàn cầu (+881)",
        "+882" to "Mạng quốc tế (+882)",
        "+2" to "Châu Phi / quốc tế lạ",
    )

    private val urlRegex = Regex("""(?:https?://|www\.)[^\s<>"')]+|[a-zA-Z0-9-]+(?:\.[a-zA-Z0-9-]+)*\.(?:com|vn|net|org|top|xyz|click|tk|vip|cc|icu|ly|me|io|info)(?:/[^\s<>"')]*)?""")
    private val phoneRegex = Regex("""(?:\+?\d[\d\s.\-]{7,14}\d)""")
    private val ipHostRegex = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")

    fun normalizePhone(raw: String): String {
        val trimmed = raw.trim()
        val hasPlus = trimmed.startsWith("+")
        val digits = trimmed.filter { it.isDigit() }
        return if (hasPlus) "+$digits" else digits
    }

    fun normalizeDomain(raw: String): String {
        val candidate = raw.trim().lowercase(Locale.ROOT)
        val withScheme = if (candidate.startsWith("http://") || candidate.startsWith("https://")) {
            candidate
        } else {
            "https://$candidate"
        }
        return runCatching { URI(withScheme).host?.removePrefix("www.") ?: candidate }.getOrDefault(candidate)
    }

    fun analyzeUrl(rawInput: String, blockedDomains: Set<String> = emptySet()): ThreatReport {
        val cleaned = rawInput.trim()
        val lower = cleaned.lowercase(Locale.ROOT)
        val reasons = mutableListOf<String>()
        val hiddenRisks = mutableListOf<String>()
        val recs = mutableListOf<String>()
        var score = 0

        if (lower.startsWith("javascript:") || lower.startsWith("data:") || lower.startsWith("file:") || lower.startsWith("intent:")) {
            return ThreatReport(
                type = AlertType.LINK,
                target = cleaned,
                displayTarget = cleaned.take(80),
                level = ThreatLevel.DANGER,
                riskScore = 98,
                headline = "Nguy hiểm cực độ — giao thức thực thi bị chặn!",
                reasons = listOf("Đường dẫn dùng giao thức nguy hiểm (${lower.substringBefore(":")}:) có thể chạy mã độc hoặc mở ứng dụng trái phép."),
                hiddenRisks = listOf("Có nguy cơ chiếm quyền điều khiển trình duyệt, đánh cắp cookie/phiên đăng nhập hoặc tự kích hoạt lệnh hệ thống."),
                recommendations = listOf("Đóng ngay và không sao chép mở lại ở bất kỳ trình duyệt nào.", "Xóa tin nhắn chứa liên kết này."),
                safeUrlToOpen = null,
            )
        }

        val withScheme = if (lower.startsWith("http://") || lower.startsWith("https://")) cleaned else "https://$cleaned"
        val isHttps = withScheme.lowercase(Locale.ROOT).startsWith("https://")
        val parsed = runCatching { URI(withScheme) }.getOrNull()
        val rawHost = parsed?.host?.lowercase(Locale.ROOT)?.removePrefix("www.")
            ?: withScheme.substringAfter("://").substringBefore("/").substringBefore("?").lowercase(Locale.ROOT)
        val actualHost = if (rawHost.contains("@")) rawHost.substringAfterLast("@") else rawHost
        val pathAndQuery = ((parsed?.path.orEmpty()) + "?" + (parsed?.query.orEmpty())).lowercase(Locale.ROOT)
        val tld = actualHost.substringAfterLast(".", "")

        if (blockedDomains.any { actualHost == it || actualHost.endsWith(".$it") }) {
            score += 95
            reasons += "Tên miền này nằm trong Danh sách chặn của bạn."
            hiddenRisks += "Đã từng bị đánh dấu làm phiền hoặc lừa đảo trên thiết bị."
        }

        if (cleaned.contains("@")) {
            score += 45
            reasons += "Link có dấu @ để đánh lừa mắt, trang thật nằm sau dấu @"
            hiddenRisks += "Bạn nghĩ mình đang mở trang uy tín nhưng thực chất bị chuyển hướng sang máy chủ giả mạo."
        }

        if (!isHttps) {
            score += 22
            reasons += "Trang dùng kết nối HTTP không mã hóa (thiếu ổ khóa bảo mật HTTPS)."
            hiddenRisks += "Mật khẩu, mã OTP và thông tin cá nhân truyền qua mạng Wi-Fi có thể bị nghe lén."
        }

        if (ipHostRegex.matches(actualHost)) {
            score += 40
            reasons += "Địa chỉ dùng trực tiếp số IP ($actualHost) thay vì tên miền chính thức."
            hiddenRisks += "Trang lừa đảo và máy chủ phát tán mã độc thường ẩn dưới địa chỉ IP để né kiểm duyệt."
        }

        if (actualHost.startsWith("xn--") || actualHost.contains(".xn--")) {
            score += 45
            reasons += "Phát hiện mã hóa ký tự Punycode (giả mạo chữ cái quốc tế nhìn giống hệt tên miền thật)."
            hiddenRisks += "Dễ đánh lừa người dùng nhập thông tin ngân hàng/mạng xã hội."
        }

        if (tld in suspiciousTlds) {
            score += 28
            reasons += "Đuôi tên miền .$tld thường bị kẻ gian dùng cho trang giả mạo ngắn hạn."
            hiddenRisks += "Website dạng này dễ đóng cửa sau khi chiếm đoạt tiền hoặc tài khoản."
        }

        if (actualHost in shorteners) {
            score += 25
            reasons += "Đây là link rút gọn ($actualHost), che giấu địa chỉ đích thật sự."
            hiddenRisks += "Có thể dẫn ngầm tới trang lừa đảo hoặc tệp tải về chứa mã độc."
        }

        val dotCount = actualHost.count { it == '.' }
        if (dotCount >= 3) {
            score += 18
            reasons += "Tên miền có quá nhiều tầng phụ ($dotCount dấu chấm) — dấu hiệu giả mạo thương hiệu."
        }

        val normalizedHostForBrand = actualHost
            .replace('0', 'o')
            .replace('1', 'i')
            .replace('3', 'e')
            .replace('4', 'a')
            .replace('5', 's')
        val matchedBrand = protectedBrands.entries.firstOrNull { (brand, officialDomains) ->
            (actualHost.contains(brand) || normalizedHostForBrand.contains(brand) || cleaned.lowercase(Locale.ROOT).contains("$brand-")) &&
                officialDomains.none { official -> actualHost == official || actualHost.endsWith(".$official") }
        }
        if (matchedBrand != null) {
            score += 55
            val extra = if (!actualHost.contains(matchedBrand.key) && normalizedHostForBrand.contains(matchedBrand.key)) {
                " (dùng chữ số giả mạo ký tự)"
            } else {
                ""
            }
            reasons += "Dấu hiệu giả mạo thương hiệu ${matchedBrand.key.uppercase(Locale.ROOT)}$extra (tên miền thật: ${matchedBrand.value.first()})."
            hiddenRisks += "Trang giả có thể yêu cầu đăng nhập tài khoản, nhập số thẻ hoặc mã OTP để rút sạch tiền."
        }

        // Open-redirect parameter traps
        val redirectMatch = Regex("""(?:redirect|url|next|goto|target|return_url|dest)=((?:https?://|%2f%2f)[^&\s]+)""").find(pathAndQuery)
        if (redirectMatch != null) {
            score += 28
            reasons += "Liên kết chứa tham số chuyển hướng ẩn sang một website khác."
            hiddenRisks += "Kẻ gian dùng trang trung gian uy tín để che giấu trang lừa đảo thật ở bước sau."
            val embeddedTarget = redirectMatch.groupValues.getOrNull(1).orEmpty()
            if (suspiciousTlds.any { embeddedTarget.contains(".$it") }) {
                score += 22
                reasons += "Đích chuyển hướng ẩn dùng đuôi tên miền đáng ngờ."
            }
        }

        if (cleaned.length >= 160) {
            score += 14
            reasons += "Đường dẫn dài bất thường (${cleaned.length} ký tự), có thể nhằm che giấu tham số theo dõi hoặc mã hóa lừa đảo."
        }

        if (Regex("""\.(apk|exe|scr|msi|bat|cmd|sh)(\?|$)""").containsMatchIn(pathAndQuery)) {
            score += 60
            reasons += "Liên kết tải trực tiếp tệp cài đặt nguy hiểm (ví dụ .apk) ngoài Google Play."
            hiddenRisks += "Tệp APK lạ có thể chứa phần mềm gián điệp, đọc trộm mã OTP hoặc chiếm quyền điều khiển điện thoại."
        }

        val hitKeywords = dangerousUrlKeywords.filter { pathAndQuery.contains(it) || actualHost.contains(it) }
        if (hitKeywords.isNotEmpty() && matchedBrand != null) {
            score += 20
            reasons += "Đường dẫn chứa từ khóa nhạy cảm về đăng nhập/xác minh/khuyến mãi (${hitKeywords.take(3).joinToString(", ")})."
        } else if (hitKeywords.size >= 2 && score > 0) {
            score += 15
            reasons += "Chứa nhiều từ khóa kích thích đăng nhập/nhận thưởng (${hitKeywords.take(3).joinToString(", ")})."
        }

        if (actualHost.contains("-")) {
            val hyphenCount = actualHost.count { it == '-' }
            if (hyphenCount >= 2) {
                score += 12
                reasons += "Tên miền chứa nhiều dấu gạch ngang (-), thường gặp ở trang nhái."
            }
        }

        score = score.coerceIn(0, 100)
        val level = when {
            score >= 55 -> ThreatLevel.DANGER
            score >= 22 -> ThreatLevel.CAUTION
            else -> ThreatLevel.SAFE
        }

        if (reasons.isEmpty()) {
            reasons += "Không phát hiện dấu hiệu giả mạo thương hiệu, đuôi tên miền lạ hay tệp cài đặt nguy hiểm."
            reasons += "Cấu trúc liên kết rõ ràng${if (isHttps) ", có mã hóa HTTPS" else ""}."
        }

        if (hiddenRisks.isEmpty()) {
            when (level) {
                ThreatLevel.DANGER -> {
                    hiddenRisks += "Nguy cơ mất tài khoản ngân hàng, mạng xã hội hoặc lộ mã OTP."
                    hiddenRisks += "Có thể tự động chuyển hướng tới trang tải mã độc hoặc gọi điện lừa đảo."
                }
                ThreatLevel.CAUTION -> {
                    hiddenRisks += "Trang chưa đủ độ tin cậy, có thể thu thập dữ liệu duyệt web hoặc chuyển hướng tiếp."
                }
                ThreatLevel.SAFE -> {
                    hiddenRisks += "Luôn kiểm tra lại địa chỉ trên thanh trình duyệt trước khi nhập mật khẩu hoặc chuyển tiền."
                }
            }
        }

        when (level) {
            ThreatLevel.DANGER -> {
                recs += "Đừng mở liên kết này nếu bạn không chắc 100% người gửi."
                recs += "Tuyệt đối không nhập mật khẩu, mã OTP, số thẻ hay tải tệp APK."
                recs += "Bấm \"Chặn trang này\" để lần sau được cảnh báo ngay lập tức."
            }
            ThreatLevel.CAUTION -> {
                recs += "Xác minh trực tiếp với người gửi qua cuộc gọi thông thường."
                recs += "Nếu vẫn muốn xem, hãy mở bằng Trình duyệt giám sát của SecGuard để theo dõi chuyển hướng."
            }
            ThreatLevel.SAFE -> {
                recs += "Cấu trúc URL an toàn bước đầu. Bạn có thể mở qua Trình duyệt giám sát để thêm lớp bảo vệ."
            }
        }

        val headline = when (level) {
            ThreatLevel.DANGER -> "Nguy hiểm — đừng làm theo!"
            ThreatLevel.CAUTION -> "Cần cẩn thận trước khi mở"
            ThreatLevel.SAFE -> "Chưa thấy dấu hiệu nguy hiểm"
        }

        return ThreatReport(
            type = AlertType.LINK,
            target = withScheme,
            displayTarget = actualHost.ifBlank { cleaned.take(60) },
            level = level,
            riskScore = score,
            headline = headline,
            reasons = reasons.distinct(),
            hiddenRisks = hiddenRisks.distinct(),
            recommendations = recs,
            extractedDomain = actualHost.ifBlank { null },
            safeUrlToOpen = withScheme,
            isHttps = isHttps,
        )
    }

    fun analyzeMessage(text: String, blockedDomains: Set<String> = emptySet()): ThreatReport {
        val lower = text.lowercase(Locale.ROOT)
        val links = urlRegex.findAll(text).map { it.value }.distinct().toList()
        val phones = phoneRegex.findAll(text).map { normalizePhone(it.value) }.filter { it.length >= 9 }.distinct().toList()
        val reasons = mutableListOf<String>()
        val hiddenRisks = mutableListOf<String>()
        val recs = mutableListOf<String>()
        var score = 0

        if (listOf("tài khoản bị khóa", "tai khoan bi khoa", "khóa thẻ", "khoa the", "tạm khóa", "ngừng hoạt động").any { lower.contains(it) }) {
            score += 35
            reasons += "Dọa khóa tài khoản/thẻ để gây hoảng loạn buộc bạn bấm link gấp."
        }
        if (listOf("otp", "mã xác nhận", "ma xac nhan", "mật khẩu", "mat khau", "cvv", "pin").any { lower.contains(it) }) {
            score += 40
            reasons += "Nhắc tới mã OTP / mật khẩu / thông tin bảo mật ngân hàng."
            hiddenRisks += "Bất kỳ ai có mã OTP đều có thể đăng nhập và chuyển sạch tiền trong tài khoản."
        }
        if (listOf("công an", "cong an", "tòa án", "toa an", "viện kiểm sát", "cục thuế", "vneid", "thuế điện tử").any { lower.contains(it) }) {
            score += 35
            reasons += "Mạo danh cơ quan nhà nước (Công an, Tòa án, Thuế, VNeID)."
            hiddenRisks += "Cơ quan chức năng không bao giờ làm việc qua tin nhắn Zalo/SMS hoặc gửi link cài ứng dụng."
        }
        if (listOf("trúng thưởng", "trung thuong", "nhận quà", "nhan qua", "việc nhẹ lương cao", "hoa hồng", "cộng tác viên", "chốt đơn").any { lower.contains(it) }) {
            score += 30
            reasons += "Mồi chài trúng thưởng, nhận quà miễn phí hoặc việc nhẹ lương cao."
            hiddenRisks += "Thường dẫn dụ đóng phí trước hoặc nạp tiền làm nhiệm vụ rồi chiếm đoạt."
        }
        if (listOf("chuyển tiền", "chuyen tien", "vay nhanh", "giải ngân", "lãi suất 0%", "nợ xấu", "chỉ cần cccd").any { lower.contains(it) }) {
            score += 20
            reasons += "Chứa lời mời gọi chuyển tiền hoặc vay vốn bất thường."
        }
        if (listOf("phạt nguội", "phat nguoi", "tiền điện", "tien dien", "cắt điện", "cat dien", "sinh trắc học", "sinh trac hoc", "cập nhật khuôn mặt", "cap nhat khuon mat", "cập nhật cccd", "cap nhat cccd", "tích hợp bhyt", "tich hop bhyt").any { lower.contains(it) }) {
            score += 36
            reasons += "Sử dụng kịch bản lừa đảo phổ biến (phạt nguội, cắt điện, cập nhật sinh trắc học/CCCD)."
            hiddenRisks += "Trang giả mạo yêu cầu quét khuôn mặt/CCCD hoặc cài file APK chiếm quyền điều khiển điện thoại."
        }

        // Analyze embedded links
        var worstLinkReport: ThreatReport? = null
        links.forEach { link ->
            val rep = analyzeUrl(link, blockedDomains)
            if (worstLinkReport == null || rep.riskScore > worstLinkReport!!.riskScore) {
                worstLinkReport = rep
            }
        }
        worstLinkReport?.let { lr ->
            if (lr.level == ThreatLevel.DANGER) {
                score += 45
                reasons += "Chứa đường link nguy hiểm: ${lr.displayTarget}"
                hiddenRisks.addAll(lr.hiddenRisks)
            } else if (lr.level == ThreatLevel.CAUTION) {
                score += 20
                reasons += "Chứa đường link cần kiểm tra kỹ: ${lr.displayTarget}"
            }
        }

        score = score.coerceIn(0, 100)
        val level = when {
            score >= 55 -> ThreatLevel.DANGER
            score >= 22 -> ThreatLevel.CAUTION
            else -> ThreatLevel.SAFE
        }

        if (reasons.isEmpty()) {
            reasons += "Không thấy mẫu câu đe dọa, giả mạo ngân hàng hay yêu cầu OTP."
        }
        if (hiddenRisks.isEmpty() && level != ThreatLevel.SAFE) {
            hiddenRisks += "Dễ mất tiền hoặc bị đánh cắp danh tính nếu làm theo hướng dẫn trong tin nhắn."
        } else if (hiddenRisks.isEmpty()) {
            hiddenRisks += "Vẫn cần thận trọng nếu người gửi bất ngờ nhờ chuyển tiền."
        }

        if (level == ThreatLevel.DANGER) {
            recs += "Đừng bấm vào bất kỳ liên kết nào trong tin nhắn."
            recs += "Không gọi lại số lạ và tuyệt đối không đọc mã OTP."
            recs += "Xóa tin nhắn và báo miễn phí tới tổng đài 156."
        } else if (level == ThreatLevel.CAUTION) {
            recs += "Gọi trực tiếp đến số tổng đài chính thức in trên thẻ/website để xác minh."
            recs += "Không chuyển tiền trước khi kiểm tra người nhận."
        } else {
            recs += "Nội dung chưa có dấu hiệu lừa đảo rõ ràng."
        }

        return ThreatReport(
            type = AlertType.MESSAGE,
            target = text.trim(),
            displayTarget = text.trim().take(72),
            level = level,
            riskScore = score,
            headline = when (level) {
                ThreatLevel.DANGER -> "Nguy hiểm — đừng làm theo!"
                ThreatLevel.CAUTION -> "Cần cẩn thận với tin nhắn này"
                ThreatLevel.SAFE -> "Chưa phát hiện dấu hiệu lừa đảo"
            },
            reasons = reasons.distinct(),
            hiddenRisks = hiddenRisks.distinct(),
            recommendations = recs,
            extractedDomain = worstLinkReport?.extractedDomain,
            safeUrlToOpen = worstLinkReport?.safeUrlToOpen,
            extractedLinks = links,
            extractedPhones = phones,
        )
    }

    fun analyzePhone(rawPhone: String, isBlacklisted: Boolean = false): ThreatReport {
        val norm = normalizePhone(rawPhone)
        val reasons = mutableListOf<String>()
        val hiddenRisks = mutableListOf<String>()
        val recs = mutableListOf<String>()
        var score = 0

        if (isBlacklisted) {
            score += 95
            reasons += "Số điện thoại này đang nằm trong Danh sách chặn của bạn."
            hiddenRisks += "Đã từng bị đánh dấu làm phiền hoặc lừa đảo."
        }

        val matchedPrefix = highRiskInternationalPrefixes.entries.firstOrNull { (prefix, _) ->
            norm.startsWith(prefix) && !norm.startsWith("+84")
        }
        if (matchedPrefix != null) {
            score += 48
            reasons += "Đầu số nước ngoài khả nghi: ${matchedPrefix.value}."
            hiddenRisks += "Kẻ gian thường nháy máy từ số quốc tế để bạn gọi lại và bị trừ cước rất cao."
        } else if (norm.startsWith("+") && !norm.startsWith("+84")) {
            score += 35
            reasons += "Số điện thoại quốc tế ngoài Việt Nam."
            hiddenRisks += "Nếu bạn không có người thân ở nước ngoài, khả năng cao là cuộc gọi rác/lừa đảo."
        }

        if (norm.startsWith("1900") || norm.startsWith("00")) {
            score += 30
            reasons += "Đầu số dịch vụ tính phí hoặc gọi quốc tế."
            hiddenRisks += "Gọi lại có thể bị trừ cước viễn thông cao."
        }

        val digitsOnly = norm.filter { it.isDigit() }
        if (digitsOnly.length < 7) {
            score += 25
            reasons += "Độ dài số bất thường (${digitsOnly.length} chữ số)."
        }

        val officialShort = digitsOnly in setOf("113", "114", "115", "156", "18008098", "18001091", "18001090")
        if (officialShort) {
            score = 0
            reasons.clear()
            reasons += "Đây là tổng đài khẩn cấp / nhà mạng chính thức tại Việt Nam."
        }

        score = score.coerceIn(0, 100)
        val level = when {
            score >= 55 -> ThreatLevel.DANGER
            score >= 25 -> ThreatLevel.CAUTION
            else -> ThreatLevel.SAFE
        }

        if (reasons.isEmpty()) {
            reasons += "Định dạng số điện thoại thông thường tại Việt Nam, chưa có trong Danh sách chặn."
        }
        if (hiddenRisks.isEmpty() && level != ThreatLevel.SAFE) {
            hiddenRisks += "Có thể giả danh ngân hàng, công an hoặc shipper để lừa chuyển tiền/cài app."
        } else if (hiddenRisks.isEmpty()) {
            hiddenRisks += "Luôn cảnh giác nếu người gọi hối thúc chuyển tiền hoặc hỏi mã OTP."
        }

        if (level != ThreatLevel.SAFE) {
            recs += "Đừng gọi lại số này."
            recs += "Không làm theo yêu cầu chuyển tiền, cài app hay đọc OTP."
            recs += "Chặn số và báo miễn phí lên tổng đài 156."
        } else {
            recs += "Bạn vẫn có thể thêm số vào Danh sách chặn nếu cảm thấy bị làm phiền."
        }

        return ThreatReport(
            type = AlertType.CALL,
            target = norm,
            displayTarget = rawPhone.trim(),
            level = level,
            riskScore = score,
            headline = when (level) {
                ThreatLevel.DANGER -> "Nguy hiểm — nên chặn ngay"
                ThreatLevel.CAUTION -> "Cần cẩn thận"
                ThreatLevel.SAFE -> "Chưa thấy dấu hiệu rủi ro"
            },
            reasons = reasons.distinct(),
            hiddenRisks = hiddenRisks.distinct(),
            recommendations = recs,
        )
    }

    fun analyzeQrContent(rawQr: String, blockedDomains: Set<String> = emptySet()): ThreatReport {
        val trimmed = rawQr.trim()
        val upper = trimmed.uppercase(Locale.ROOT)

        // Wi-Fi QR
        if (upper.startsWith("WIFI:")) {
            val isOpen = upper.contains("T:NOPASS") || !upper.contains("P:")
            val ssid = Regex("S:([^;]+)").find(trimmed)?.groupValues?.getOrNull(1) ?: "Không rõ tên"
            return if (isOpen) {
                ThreatReport(
                    type = AlertType.QR,
                    target = trimmed,
                    displayTarget = "Wi-Fi: $ssid",
                    level = ThreatLevel.CAUTION,
                    riskScore = 48,
                    headline = "Cẩn thận: mạng Wi-Fi không mật khẩu!",
                    reasons = listOf("Mã QR kết nối vào mạng Wi-Fi \"$ssid\" không có mật khẩu bảo vệ."),
                    hiddenRisks = listOf(
                        "Người lạ cùng mạng có thể theo dõi lưu lượng truy cập không mã hóa.",
                        "Dễ bị tấn công giả mạo trang đăng nhập (Evil Twin).",
                    ),
                    recommendations = listOf(
                        "Không đăng nhập ngân hàng hay nhập OTP trên mạng Wi-Fi công cộng.",
                        "Nên dùng 4G/5G cho giao dịch quan trọng.",
                    ),
                )
            } else {
                ThreatReport(
                    type = AlertType.QR,
                    target = trimmed,
                    displayTarget = "Wi-Fi: $ssid",
                    level = ThreatLevel.SAFE,
                    riskScore = 10,
                    headline = "Mã QR Wi-Fi có mật khẩu",
                    reasons = listOf("Kết nối tới mạng \"$ssid\" có mã hóa bảo vệ."),
                    hiddenRisks = listOf("Chỉ kết nối nếu bạn nhận mã QR trực tiếp từ chủ quán/nhà."),
                    recommendations = listOf("Kiểm tra đúng tên mạng trước khi xác nhận kết nối."),
                )
            }
        }

        // VietQR / EMVCo banking QR (starts with 000201)
        if (trimmed.startsWith("000201")) {
            val isStatic = trimmed.contains("010211")
            val amountMatch = Regex("54\\d{2}(\\d+(?:\\.\\d+)?)").find(trimmed)?.groupValues?.getOrNull(1)
            val reasons = mutableListOf(
                "Đây là mã QR thanh toán ngân hàng (chuẩn VietQR / EMVCo).",
                if (isStatic) "Mã tĩnh (bạn tự nhập số tiền khi chuyển)." else "Mã động có gắn sẵn thông tin giao dịch.",
            )
            if (amountMatch != null) {
                reasons += "Số tiền gắn trong mã: $amountMatch VND."
            }
            return ThreatReport(
                type = AlertType.QR,
                target = trimmed,
                displayTarget = "Mã VietQR Thanh toán",
                level = ThreatLevel.CAUTION,
                riskScore = 26,
                headline = "Kiểm tra kỹ tên người nhận trước khi trả!",
                reasons = reasons,
                hiddenRisks = listOf(
                    "Kẻ gian thường dán đè mã QR giả lên mã thật tại quán ăn, cửa hàng.",
                    "Chuyển nhầm sang tài khoản cá nhân lạ rất khó thu hồi.",
                ),
                recommendations = listOf(
                    "Đối chiếu tên chủ tài khoản hiện trên app ngân hàng với người bán.",
                    "Quan sát xem mã QR giấy có dấu hiệu bị dán chồng không.",
                ),
            )
        }

        // URL QR
        if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true) || trimmed.contains(".")) {
            return analyzeUrl(trimmed, blockedDomains).copy(type = AlertType.QR)
        }

        // Phone / SMS QR
        if (upper.startsWith("TEL:") || upper.startsWith("SMSTO:")) {
            return ThreatReport(
                type = AlertType.QR,
                target = trimmed,
                displayTarget = trimmed.take(60),
                level = ThreatLevel.CAUTION,
                riskScore = 40,
                headline = "Mã QR kích hoạt cuộc gọi / tin nhắn",
                reasons = listOf("Quét mã này sẽ yêu cầu điện thoại gọi hoặc soạn tin tới số lạ."),
                hiddenRisks = listOf("Nguy cơ bị dụ gửi tin nhắn tới đầu số trừ tiền hoặc đăng ký dịch vụ."),
                recommendations = listOf("Kiểm tra kỹ số điện thoại và nội dung trước khi bấm gửi."),
            )
        }

        return ThreatReport(
            type = AlertType.QR,
            target = trimmed,
            displayTarget = trimmed.take(64),
            level = ThreatLevel.SAFE,
            riskScore = 5,
            headline = "Mã QR dạng văn bản thường",
            reasons = listOf("Nội dung không chứa đường link hay lệnh tự động."),
            hiddenRisks = listOf("Cảnh giác nếu văn bản yêu cầu liên hệ Zalo/chuyển tiền."),
            recommendations = listOf("Chỉ làm theo nếu bạn tin tưởng nguồn gốc mã QR."),
        )
    }

    fun analyzeAppName(appQuery: String): ThreatReport {
        val lower = appQuery.trim().lowercase(Locale.ROOT)
        val reasons = mutableListOf<String>()
        val hiddenRisks = mutableListOf<String>()
        var score = 0

        if (listOf("thuế điện tử", "thuedientu", "vneid", "dịch vụ công", "dichvucong", "công an", "evn", "bảo hiểm").any { lower.contains(it) }) {
            score += 55
            reasons += "Tên ứng dụng trùng nhóm hay bị giả mạo cơ quan nhà nước."
            hiddenRisks += "Kẻ gian thường dụ cài bản APK giả mạo ngoài CH Play để đọc màn hình và rút tiền ngân hàng."
        }
        if (listOf("mod", "hack", "crack", "cheat", "unlock", "auto click", "vip free").any { lower.contains(it) }) {
            score += 45
            reasons += "Tên ứng dụng có từ khóa bản bẻ khóa / mod không chính thống."
            hiddenRisks += "Tệp mod thường bị chèn mã độc quảng cáo ngầm hoặc đánh cắp tài khoản game/Google."
        }
        if (listOf("vay nhanh", "giải ngân", "tín dụng đen", "kiếm tiền online", "app nhiệm vụ").any { lower.contains(it) }) {
            score += 40
            reasons += "Nhóm ứng dụng rủi ro cao về quyền danh bạ và lừa đảo tài chính."
            hiddenRisks += "Có thể yêu cầu quyền đọc danh bạ, hình ảnh hoặc phí bảo hiểm giả."
        }

        score = score.coerceIn(0, 100)
        val level = when {
            score >= 50 -> ThreatLevel.DANGER
            score >= 25 -> ThreatLevel.CAUTION
            else -> ThreatLevel.SAFE
        }

        if (reasons.isEmpty()) {
            reasons += "Không phát hiện từ khóa giả mạo phổ biến."
            reasons += "Vui lòng xác minh nguồn tải là Google Play (CH Play) chính thức."
        }
        if (hiddenRisks.isEmpty()) {
            hiddenRisks += "Nếu app đòi quyền Trợ năng (Accessibility) hoặc Đọc thông báo không cần thiết, hãy gỡ ngay."
        }

        return ThreatReport(
            type = AlertType.APP,
            target = appQuery.trim(),
            displayTarget = appQuery.trim(),
            level = level,
            riskScore = score,
            headline = when (level) {
                ThreatLevel.DANGER -> "Nguy hiểm — nên kiểm tra và gỡ bỏ!"
                ThreatLevel.CAUTION -> "Cần xem lại nguồn cài đặt"
                ThreatLevel.SAFE -> "Chưa thấy dấu hiệu rủi ro rõ ràng"
            },
            reasons = reasons,
            hiddenRisks = hiddenRisks,
            recommendations = listOf(
                "Chỉ tải ứng dụng từ Google Play (CH Play), tuyệt đối tránh file .apk gửi qua Zalo/SMS.",
                "Mở Cài đặt ứng dụng để kiểm tra và thu hồi các quyền nhạy cảm bất thường.",
            ),
        )
    }
}
