package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageFormat
import android.net.http.SslError
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Javascript
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.ai.AiThreatExplanation
import com.example.data.AlertType
import com.example.data.ThreatLevel
import com.example.security.ThreatAnalyzer
import com.example.security.ThreatReport
import com.example.ui.components.SecGuardSubTopBar
import com.example.ui.components.ThreatReportCard
import com.example.ui.theme.JetBrainsMono
import com.example.ui.theme.SecRed
import com.example.ui.theme.secColors
import com.google.zxing.BinaryBitmap
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.RGBLuminanceSource
import com.google.zxing.common.HybridBinarizer
import java.util.concurrent.Executors

private fun decodeQrFromBitmap(bitmap: Bitmap): String? {
    return runCatching {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val source = RGBLuminanceSource(width, height, pixels)
        val binary = BinaryBitmap(HybridBinarizer(source))
        MultiFormatReader().decode(binary).text
    }.getOrNull()
}

private fun decodeQrFromImageProxy(imageProxy: ImageProxy): String? {
    if (imageProxy.format != ImageFormat.YUV_420_888 &&
        imageProxy.format != ImageFormat.YUV_422_888 &&
        imageProxy.format != ImageFormat.YUV_444_888
    ) {
        return null
    }
    val plane = imageProxy.planes[0]
    val buffer = plane.buffer
    val data = ByteArray(buffer.remaining())
    buffer.get(data)
    val source = PlanarYUVLuminanceSource(
        data,
        plane.rowStride,
        imageProxy.height,
        0,
        0,
        imageProxy.width,
        imageProxy.height,
        false,
    )
    return runCatching {
        MultiFormatReader().decode(BinaryBitmap(HybridBinarizer(source))).text
    }.getOrNull()
}

@Composable
fun QrScannerScreen(
    activeReport: ThreatReport?,
    aiExplanation: AiThreatExplanation?,
    isAiExplaining: Boolean,
    aiSetupNotice: String,
    onScanQr: (String) -> Unit,
    onBlockDomain: (String) -> Unit,
    onOpenSafeBrowser: (String) -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED,
        )
    }
    var cameraActive by remember { mutableStateOf(false) }
    var manualInput by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var lastDecoded by remember { mutableStateOf<String?>(null) }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasCameraPermission = granted
        cameraActive = granted
        if (!granted) {
            statusMessage = "Bạn chưa cấp quyền Camera. Hãy chọn ảnh QR từ thư viện hoặc dán nội dung mã."
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            val decoded = runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)?.let { decodeQrFromBitmap(it) }
                }
            }.getOrNull()
            if (!decoded.isNullOrBlank()) {
                lastDecoded = decoded
                manualInput = decoded
                statusMessage = "Đã giải mã QR từ ảnh!"
                onScanQr(decoded)
            } else {
                statusMessage = "Không tìm thấy mã QR rõ nét trong ảnh này."
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        SecGuardSubTopBar(title = "Quét mã QR", onBack = onBack)

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                TipCard("Quét mã QR trước khi mở link hoặc chuyển tiền! SecGuard kiểm tra link giả mạo, Wi-Fi không mật khẩu và mã VietQR bị dán đè.")
            }

            // Camera Preview Card
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Color(0xFF0E1726),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(250.dp),
                ) {
                    if (cameraActive && hasCameraPermission) {
                        val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
                        DisposableEffect(Unit) {
                            onDispose { cameraExecutor.shutdown() }
                        }
                        Box(modifier = Modifier.fillMaxSize()) {
                            AndroidView(
                                factory = { ctx ->
                                    val previewView = PreviewView(ctx)
                                    val future = ProcessCameraProvider.getInstance(ctx)
                                    future.addListener({
                                        runCatching {
                                            val provider = future.get()
                                            val preview = Preview.Builder().build().also {
                                                it.surfaceProvider = previewView.surfaceProvider
                                            }
                                            val analysis = ImageAnalysis.Builder()
                                                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                                .build()
                                                .also { ia ->
                                                    ia.setAnalyzer(cameraExecutor) { proxy ->
                                                        try {
                                                            val res = decodeQrFromImageProxy(proxy)
                                                            if (!res.isNullOrBlank() && res != lastDecoded) {
                                                                lastDecoded = res
                                                                previewView.post {
                                                                    manualInput = res
                                                                    cameraActive = false
                                                                    statusMessage = "Đã quét mã QR thành công!"
                                                                    onScanQr(res)
                                                                }
                                                            }
                                                        } finally {
                                                            proxy.close()
                                                        }
                                                    }
                                                }
                                            provider.unbindAll()
                                            provider.bindToLifecycle(
                                                lifecycleOwner,
                                                CameraSelector.DEFAULT_BACK_CAMERA,
                                                preview,
                                                analysis,
                                            )
                                        }
                                    }, ContextCompat.getMainExecutor(ctx))
                                    previewView
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .size(164.dp)
                                    .align(Alignment.Center)
                                    .border(2.5.dp, Color(0xFF38BDF8), RoundedCornerShape(18.dp)),
                            )
                            IconButton(
                                onClick = { cameraActive = false },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp),
                            ) {
                                Icon(Icons.Rounded.Close, "Tắt camera", tint = Color.White)
                            }
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.QrCodeScanner,
                                contentDescription = null,
                                tint = Color(0xFF60A5FA),
                                modifier = Modifier.size(56.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "Đưa camera vào mã QR hoặc chọn ảnh",
                                style = MaterialTheme.typography.bodyMedium,
                                color = Color.White.copy(alpha = 0.9f),
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = {
                                        if (hasCameraPermission) {
                                            cameraActive = true
                                        } else {
                                            cameraLauncher.launch(Manifest.permission.CAMERA)
                                        }
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("qr_camera_button"),
                                ) {
                                    Icon(Icons.Rounded.CameraAlt, null, Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Bật camera")
                                }
                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly),
                                        )
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.6f)),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("qr_gallery_button"),
                                ) {
                                    Icon(Icons.Rounded.PhotoLibrary, null, Modifier.size(18.dp), tint = Color.White)
                                    Spacer(Modifier.width(6.dp))
                                    Text("Chọn ảnh", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }

            if (statusMessage != null) {
                item {
                    Text(
                        text = statusMessage!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            // Manual QR paste/check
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
                        Text("Hoặc dán nội dung mã QR", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold))
                        OutlinedTextField(
                            value = manualInput,
                            onValueChange = { manualInput = it },
                            placeholder = { Text("https://... hoặc WIFI:T:nopass;S:... hoặc 000201...") },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMono),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("qr_manual_input"),
                        )
                        Button(
                            onClick = { if (manualInput.isNotBlank()) onScanQr(manualInput) },
                            enabled = manualInput.isNotBlank(),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("qr_check_button"),
                        ) {
                            Icon(Icons.Rounded.Search, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Phân tích mã QR")
                        }
                    }
                }
            }

            if (activeReport != null && activeReport.type == AlertType.QR) {
                item {
                    ThreatReportCard(
                        report = activeReport,
                        aiExplanation = aiExplanation,
                        isAiExplaining = isAiExplaining,
                        aiSetupNotice = aiSetupNotice,
                        onBlockTarget = activeReport.extractedDomain?.let { dom ->
                            {
                                onBlockDomain(dom)
                                statusMessage = "Đã chặn tên miền $dom từ mã QR."
                            }
                        },
                        blockButtonLabel = "Chặn trang QR",
                        onOpenInSafeBrowser = onOpenSafeBrowser,
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun SafeBrowserScreen(
    initialUrl: String,
    strictMonitor: Boolean,
    onBlockDomain: (String) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler { onClose() }

    val safeInitial = remember(initialUrl) {
        val lower = initialUrl.trim().lowercase()
        if (lower.startsWith("http://") || lower.startsWith("https://")) initialUrl.trim() else "https://${initialUrl.trim()}"
    }

    var currentUrl by remember { mutableStateOf(safeInitial) }
    var pageTitle by remember { mutableStateOf("") }
    var currentReport by remember { mutableStateOf(ThreatAnalyzer.analyzeUrl(safeInitial)) }
    var loadProgress by remember { mutableIntStateOf(0) }
    var sslWarning by remember { mutableStateOf(false) }
    var redirectCount by remember { mutableIntStateOf(0) }
    val visitedDomains = remember { mutableStateListOf<String>() }
    var showMonitorLogs by remember { mutableStateOf(false) }
    var jsEnabled by remember { mutableStateOf(currentReport.level != ThreatLevel.DANGER) }
    var webViewRef by remember { mutableStateOf<WebView?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            runCatching {
                webViewRef?.stopLoading()
                webViewRef?.destroy()
                webViewRef = null
            }
        }
    }

    val ext = MaterialTheme.secColors
    val barColor = when {
        sslWarning || currentReport.level == ThreatLevel.DANGER -> ext.dangerFg
        currentReport.level == ThreatLevel.CAUTION -> ext.cautionFg
        else -> ext.safeFg
    }
    val domain = remember(currentUrl) { ThreatAnalyzer.normalizeDomain(currentUrl) }

    LaunchedEffect(domain) {
        if (domain.isNotBlank() && domain !in visitedDomains) {
            visitedDomains.add(domain)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        // Strict Security Monitoring Header
        Surface(color = barColor, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("safe_browser_close"),
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Thoát khẩn cấp", tint = Color.White)
                    }
                    Icon(
                        imageVector = if (currentReport.isHttps && !sslWarning) Icons.Rounded.Lock else Icons.Rounded.LockOpen,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = domain,
                            style = MaterialTheme.typography.titleSmall.copy(
                                color = Color.White,
                                fontFamily = JetBrainsMono,
                                fontWeight = FontWeight.Bold,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = buildString {
                                append(if (strictMonitor) "Giám sát siêu kỹ" else "Trình duyệt an toàn")
                                append(" • Chuyển hướng: $redirectCount")
                                if (sslWarning) append(" • LỖI SSL!")
                            },
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White.copy(alpha = 0.92f)),
                        )
                    }
                    IconButton(
                        onClick = {
                            onBlockDomain(domain)
                            onClose()
                        },
                        modifier = Modifier.testTag("safe_browser_block"),
                    ) {
                        Icon(Icons.Rounded.Block, contentDescription = "Chặn và thoát", tint = Color.White)
                    }
                }

                if (loadProgress in 1..99) {
                    LinearProgressIndicator(
                        progress = { loadProgress / 100f },
                        color = Color.White,
                        trackColor = Color.White.copy(alpha = 0.25f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                }
            }
        }

        // Real-time warning strip for risky sites
        if (currentReport.level != ThreatLevel.SAFE || sslWarning) {
            Surface(
                color = ext.dangerBg,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Rounded.Warning, null, tint = ext.dangerFg, modifier = Modifier.size(18.dp))
                    Text(
                        text = if (sslWarning) {
                            "CẢNH BÁO: Chứng chỉ bảo mật SSL không hợp lệ! Không nhập mật khẩu hoặc OTP."
                        } else {
                            "Đang giám sát trang ${currentReport.riskScore}% rủi ro — Tuyệt đối không nhập OTP/thẻ!"
                        },
                        style = MaterialTheme.typography.bodySmall.copy(
                            color = ext.dangerFg,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = onClose,
                        colors = ButtonDefaults.buttonColors(containerColor = SecRed),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                        modifier = Modifier.heightIn(min = 36.dp),
                    ) {
                        Text("Thoát", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }

        // Sandboxed WebView
        AndroidView(
            factory = { ctx ->
                WebView(ctx).apply {
                    settings.javaScriptEnabled = jsEnabled
                    settings.domStorageEnabled = false
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.setSupportMultipleWindows(false)
                    webChromeClient = object : WebChromeClient() {
                        override fun onProgressChanged(view: WebView?, newProgress: Int) {
                            loadProgress = newProgress
                        }

                        override fun onReceivedTitle(view: WebView?, title: String?) {
                            if (!title.isNullOrBlank()) pageTitle = title
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                            val next = request?.url?.toString().orEmpty()
                            val lower = next.lowercase()
                            if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
                                return true
                            }
                            redirectCount++
                            currentUrl = next
                            currentReport = ThreatAnalyzer.analyzeUrl(next)
                            val nextDom = ThreatAnalyzer.normalizeDomain(next)
                            if (nextDom.isNotBlank() && nextDom !in visitedDomains) {
                                visitedDomains.add(nextDom)
                            }
                            return false
                        }

                        override fun onPageFinished(view: WebView?, url: String?) {
                            super.onPageFinished(view, url)
                            loadProgress = 100
                            if (!url.isNullOrBlank()) {
                                currentUrl = url
                                currentReport = ThreatAnalyzer.analyzeUrl(url)
                            }
                        }

                        @SuppressLint("WebViewClientOnReceivedSslError")
                        override fun onReceivedSslError(view: WebView?, handler: SslErrorHandler?, error: SslError?) {
                            sslWarning = true
                            handler?.cancel()
                        }
                    }
                    webViewRef = this
                    loadUrl(safeInitial)
                }
            },
            update = { view ->
                if (view.settings.javaScriptEnabled != jsEnabled) {
                    view.settings.javaScriptEnabled = jsEnabled
                }
            },
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        )

        // Bottom Monitor Control Bar
        Surface(
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                if (pageTitle.isNotBlank()) {
                    Text(
                        text = pageTitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                    )
                }
                if (showMonitorLogs) {
                    Text(
                        text = "Đã đi qua (${visitedDomains.size}): ${visitedDomains.joinToString(" → ")}",
                        style = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMono),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = { if (webViewRef?.canGoBack() == true) webViewRef?.goBack() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Trang trước")
                    }
                    IconButton(onClick = { if (webViewRef?.canGoForward() == true) webViewRef?.goForward() }) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = "Trang sau")
                    }
                    IconButton(onClick = { webViewRef?.reload() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Tải lại")
                    }
                    IconButton(
                        onClick = {
                            jsEnabled = !jsEnabled
                            webViewRef?.reload()
                        },
                    ) {
                        Icon(
                            Icons.Rounded.Javascript,
                            contentDescription = if (jsEnabled) "Tắt JavaScript" else "Bật JavaScript",
                            tint = if (jsEnabled) MaterialTheme.colorScheme.primary else ext.safeFg,
                        )
                    }
                    OutlinedButton(
                        onClick = { showMonitorLogs = !showMonitorLogs },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Icon(Icons.Rounded.Shield, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${visitedDomains.size}")
                    }
                    Button(
                        onClick = {
                            onBlockDomain(domain)
                            onClose()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SecRed),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Chặn")
                    }
                }
            }
        }
    }
}
