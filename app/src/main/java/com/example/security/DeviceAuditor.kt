package com.example.security

import android.app.KeyguardManager
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Build
import android.provider.Settings
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DeviceCheckItem(
    val id: String,
    val title: String,
    val description: String,
    val isSafe: Boolean,
    val fixActionLabel: String? = null,
    val settingsAction: String? = null,
)

data class DeviceAuditResult(
    val score: Int,
    val safeCount: Int,
    val totalCount: Int,
    val items: List<DeviceCheckItem>,
    val cacheBytes: Long,
    val securityPatch: String,
)

object DeviceAuditor {
    fun audit(context: Context): DeviceAuditResult {
        val items = mutableListOf<DeviceCheckItem>()

        // 1. Android Security Patch level
        val patch = Build.VERSION.SECURITY_PATCH.ifBlank { "Không rõ" }
        val isPatchRecent = runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val patchDate = sdf.parse(patch) ?: return@runCatching false
            val daysOld = (Date().time - patchDate.time) / (1000L * 60 * 60 * 24)
            daysOld <= 365
        }.getOrDefault(false)
        items += DeviceCheckItem(
            id = "os_patch",
            title = if (isPatchRecent) "Máy đã cập nhật bản vá gần đây" else "Nên kiểm tra cập nhật hệ điều hành",
            description = "Bản vá bảo mật Android hiện tại: $patch. Cập nhật định kỳ giúp vá lỗ hổng từ xa.",
            isSafe = isPatchRecent,
            fixActionLabel = if (isPatchRecent) null else "Kiểm tra",
            settingsAction = Settings.ACTION_SETTINGS,
        )

        // 2. Unknown sources install capability (read-only check, no prohibited permission)
        val canInstallUnknown = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            runCatching { context.packageManager.canRequestPackageInstalls() }.getOrDefault(false)
        } else {
            false
        }
        items += DeviceCheckItem(
            id = "unknown_apps",
            title = if (!canInstallUnknown) "SecGuard không tự cài thêm app lạ" else "Đang bật quyền cài file APK ngoài",
            description = if (!canInstallUnknown) {
                "Không có quyền tự cài đặt file APK bên ngoài từ ứng dụng này."
            } else {
                "Hãy tắt quyền Cài ứng dụng không rõ nguồn gốc để tránh mã độc giả mạo."
            },
            isSafe = !canInstallUnknown,
            fixActionLabel = if (!canInstallUnknown) null else "Tắt ngay",
            settingsAction = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES
            } else {
                Settings.ACTION_SECURITY_SETTINGS
            },
        )

        // 3. Developer options / ADB debugging
        val adbEnabled = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.ADB_ENABLED, 0) == 1
        }.getOrDefault(false)
        val devModeEnabled = runCatching {
            Settings.Global.getInt(context.contentResolver, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED, 0) == 1
        }.getOrDefault(false)
        items += DeviceCheckItem(
            id = "adb_mode",
            title = if (!adbEnabled) "Đã tắt chế độ gỡ lỗi USB (ADB)" else "Đang bật gỡ lỗi máy tính (ADB)",
            description = if (!adbEnabled) {
                "Máy tính bên ngoài không thể tự ý cài mã độc qua cáp USB."
            } else {
                "Chế độ này cho máy tính điều khiển điện thoại. Nếu bạn không phải thợ sửa máy, hãy tắt đi."
            },
            isSafe = !adbEnabled && !devModeEnabled,
            fixActionLabel = if (!adbEnabled && !devModeEnabled) null else "Mở cài đặt",
            settingsAction = Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS,
        )

        // 4. Device screen lock
        val isDeviceSecure = runCatching {
            val km = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
            km?.isDeviceSecure ?: false
        }.getOrDefault(false)
        items += DeviceCheckItem(
            id = "screen_lock",
            title = if (isDeviceSecure) "Đã bật khóa màn hình bảo vệ" else "Chưa đặt mật khẩu khóa màn hình",
            description = if (isDeviceSecure) {
                "Màn hình khóa bằng PIN/vân tay/khuôn mặt giúp bảo vệ dữ liệu nếu mất máy."
            } else {
                "Người khác cầm máy có thể mở thẳng app ngân hàng, Zalo và email của bạn."
            },
            isSafe = isDeviceSecure,
            fixActionLabel = if (isDeviceSecure) null else "Đặt khóa",
            settingsAction = Settings.ACTION_SECURITY_SETTINGS,
        )

        // 5. Network / Wi-Fi & VPN state
        val (onWifi, onVpn, onCellular) = runCatching {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            val caps = cm?.getNetworkCapabilities(cm.activeNetwork)
            Triple(
                caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true,
                caps?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true,
                caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true,
            )
        }.getOrDefault(Triple(false, false, false))
        val networkSafe = onCellular || onVpn || !onWifi
        items += DeviceCheckItem(
            id = "network",
            title = when {
                onVpn -> "Kết nối đang đi qua VPN bảo vệ"
                onCellular -> "Đang dùng mạng di động 4G/5G an toàn"
                onWifi -> "Đang dùng Wi-Fi — kiểm tra mật khẩu mạng"
                else -> "Chưa kết nối mạng Internet"
            },
            description = when {
                onWifi && !onVpn -> "Hãy chắc chắn mạng Wi-Fi có mật khẩu mạnh, tránh đăng nhập ngân hàng trên Wi-Fi công cộng."
                onVpn -> "Lưu lượng mạng đang được mã hóa qua kênh VPN."
                onCellular -> "Mạng di động an toàn hơn Wi-Fi công cộng miễn phí."
                else -> "Bật mạng khi cần cập nhật bảo vệ hoặc tra cứu liên kết."
            },
            isSafe = networkSafe,
            fixActionLabel = if (networkSafe) null else "Xem Wi-Fi",
            settingsAction = Settings.ACTION_WIFI_SETTINGS,
        )

        // 6. HTTP Proxy / MITM check
        val proxyHost = runCatching { System.getProperty("http.proxyHost").orEmpty() }.getOrDefault("")
        val hasProxy = proxyHost.isNotBlank()
        items += DeviceCheckItem(
            id = "proxy_check",
            title = if (!hasProxy) "Không phát hiện proxy trung gian lạ" else "Phát hiện cấu hình proxy: $proxyHost",
            description = if (!hasProxy) {
                "Kết nối mạng không bị chuyển hướng qua máy chủ proxy HTTP đáng ngờ."
            } else {
                "Proxy lạ có thể nghe lén dữ liệu web hoặc chèn quảng cáo/mã độc. Hãy kiểm tra cài đặt Wi-Fi."
            },
            isSafe = !hasProxy,
            fixActionLabel = if (!hasProxy) null else "Kiểm tra Wi-Fi",
            settingsAction = Settings.ACTION_WIFI_SETTINGS,
        )

        // 7. Encryption / Verified OS Build
        val isDebugBuild = (Build.TAGS ?: "").contains("test-keys")
        items += DeviceCheckItem(
            id = "os_integrity",
            title = if (!isDebugBuild) "Hệ điều hành chuẩn (không dùng bản test-keys)" else "Phát hiện bản ROM không chuẩn",
            description = if (!isDebugBuild) {
                "Bản Android ${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT}) không có dấu hiệu chữ ký test-keys."
            } else {
                "Thiết bị có thể đang chạy ROM tùy biến hoặc giả lập. Hạn chế lưu dữ liệu nhạy cảm."
            },
            isSafe = !isDebugBuild,
            fixActionLabel = null,
            settingsAction = null,
        )

        val safeCount = items.count { it.isSafe }
        val total = items.size
        val score = if (total > 0) ((safeCount.toFloat() / total.toFloat()) * 100f).toInt() else 100
        val cacheBytes = runCatching {
            calculateDirSize(context.cacheDir) + calculateDirSize(context.codeCacheDir)
        }.getOrDefault(0L)

        return DeviceAuditResult(
            score = score,
            safeCount = safeCount,
            totalCount = total,
            items = items,
            cacheBytes = cacheBytes,
            securityPatch = patch,
        )
    }

    fun clearAppCache(context: Context): Long {
        val before = calculateDirSize(context.cacheDir) + calculateDirSize(context.codeCacheDir)
        deleteContents(context.cacheDir)
        deleteContents(context.codeCacheDir)
        val after = calculateDirSize(context.cacheDir) + calculateDirSize(context.codeCacheDir)
        return (before - after).coerceAtLeast(0L)
    }

    fun formatBytes(bytes: Long): String {
        return when {
            bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
            bytes >= 1024L -> "${bytes / 1024L} KB"
            else -> "$bytes B"
        }
    }

    fun openSettingsSafely(context: Context, action: String) {
        val intent = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.onFailure {
            runCatching {
                context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    }

    private fun calculateDirSize(dir: File?): Long {
        if (dir == null || !dir.exists()) return 0L
        var size = 0L
        dir.listFiles()?.forEach { file ->
            size += if (file.isDirectory) calculateDirSize(file) else file.length()
        }
        return size
    }

    private fun deleteContents(dir: File?) {
        dir?.listFiles()?.forEach { file ->
            if (file.isDirectory) {
                deleteContents(file)
                file.delete()
            } else {
                file.delete()
            }
        }
    }
}
