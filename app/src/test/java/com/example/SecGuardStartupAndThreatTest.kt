package com.example

import android.app.Application
import androidx.lifecycle.ViewModelProvider
import androidx.test.core.app.ApplicationProvider
import com.example.data.ThreatLevel
import com.example.security.ThreatAnalyzer
import com.example.viewmodel.SecGuardViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SecGuardStartupAndThreatTest {

    @Test
    fun `viewModel instantiates via AndroidViewModelFactory without crashing`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val factory = ViewModelProvider.AndroidViewModelFactory.getInstance(app)
        val vm = factory.create(SecGuardViewModel::class.java)
        assertNotNull(vm)
    }

    @Test
    fun `mainActivity launches cleanly without startup crash`() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        assertNotNull(controller.get())
        controller.pause().stop().destroy()
    }

    @Test
    fun `threatAnalyzer detects phishing url and fake otp message`() {
        val phishing = ThreatAnalyzer.analyzeUrl("https://vietcombank.com.vn@login-verify.top/otp")
        assertEquals(ThreatLevel.DANGER, phishing.level)
        assertTrue(phishing.riskScore >= 55)

        val safe = ThreatAnalyzer.analyzeUrl("https://vietcombank.com.vn")
        assertEquals(ThreatLevel.SAFE, safe.level)

        val apk = ThreatAnalyzer.analyzeUrl("http://thuedientu-capnhat.xyz/app.apk")
        assertEquals(ThreatLevel.DANGER, apk.level)

        val sms = ThreatAnalyzer.analyzeMessage(
            "Vietcombank: Tai khoan bi khoa. Nhap ma OTP tai vietcombank-xacthuc.top",
        )
        assertEquals(ThreatLevel.DANGER, sms.level)

        val openWifi = ThreatAnalyzer.analyzeQrContent("WIFI:T:nopass;S:FreeCafe;;")
        assertEquals(ThreatLevel.CAUTION, openWifi.level)

        val intlPhone = ThreatAnalyzer.analyzePhone("+2241234567")
        assertEquals(ThreatLevel.CAUTION, intlPhone.level)

        val leetspeak = ThreatAnalyzer.analyzeUrl("https://v1etc0mbank-xacthuc.top")
        assertEquals(ThreatLevel.DANGER, leetspeak.level)

        val openRedirect = ThreatAnalyzer.analyzeUrl("https://example.com/go?redirect=https://evil.xyz")
        assertTrue(openRedirect.riskScore >= 40)

        val biometricScam = ThreatAnalyzer.analyzeMessage("Thong bao phat nguoi va cap nhat sinh trac hoc ngay")
        assertEquals(ThreatLevel.CAUTION, biometricScam.level)
    }

    @Test
    fun `linkInterceptActivity handles incoming url intent safely`() {
        val intent = android.content.Intent(
            ApplicationProvider.getApplicationContext(),
            LinkInterceptActivity::class.java,
        ).apply {
            action = android.content.Intent.ACTION_VIEW
            data = android.net.Uri.parse("https://vietcombank.com.vn@login-verify.top/otp")
        }
        val controller = Robolectric.buildActivity(LinkInterceptActivity::class.java, intent).setup()
        assertNotNull(controller.get())
        controller.pause().stop().destroy()
    }
}
