package com.jagamata.app.service

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.test.core.app.ApplicationProvider
import com.jagamata.app.R
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockkObject
import io.mockk.unmockkObject
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = android.app.Application::class)
class UninstallProtectionTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val component = ComponentName(context, JagaDeviceAdminReceiver::class.java)

    @Before
    fun setUp() {
        mockkObject(UninstallProtection)
        coEvery { UninstallProtection.recordTamper(any()) } returns Unit
    }

    @After
    fun tearDown() {
        UninstallProtection.consumeAuthorization(context)
        unmockkObject(UninstallProtection)
    }

    private fun activate() {
        shadowOf(context.getSystemService(DevicePolicyManager::class.java)).setActiveAdmin(component)
    }

    @Test
    fun pencabutanLewatAplikasiBerhasilDanTidakDicatatSabotase() {
        activate()
        assertTrue(UninstallProtection.isActive(context))
        assertTrue(runBlocking { UninstallProtection.deactivate(context, pinVerified = true) })
        assertFalse(UninstallProtection.isActive(context))
        JagaDeviceAdminReceiver().onDisabled(context, Intent())
        Thread.sleep(300)
        coVerify(exactly = 0) { UninstallProtection.recordTamper(any()) }
    }

    @Test
    fun pencabutanLewatPengaturanDicatat() {
        activate()
        JagaDeviceAdminReceiver().onDisabled(context, Intent())
        coVerify(exactly = 1, timeout = 2_000) { UninstallProtection.recordTamper(any()) }
    }

    @Test
    fun otorisasiHanyaBerlakuSekali() {
        activate()
        runBlocking { UninstallProtection.deactivate(context, pinVerified = true) }
        JagaDeviceAdminReceiver().onDisabled(context, Intent())
        JagaDeviceAdminReceiver().onDisabled(context, Intent())
        coVerify(exactly = 1, timeout = 2_000) { UninstallProtection.recordTamper(any()) }
    }

    @Test
    fun otorisasiTahanProcessDeathDenganGraceWindow() {
        // B1: izin di-persist SEBELUM removeActiveAdmin — simulasi receiver yang
        // baru diproses setelah proses sempat "mati" (flag in-memory hilang).
        activate()
        runBlocking { UninstallProtection.deactivate(context, pinVerified = true) }
        // Konsumsi dari "proses baru" (SharedPreferences, bukan memori).
        assertTrue(UninstallProtection.consumeAuthorization(context))
    }

    @Test
    fun deactivateTanpaPinDitolak() {
        activate()
        try {
            runBlocking { UninstallProtection.deactivate(context, pinVerified = false) }
            fail("deactivate tanpa pinVerified harus gagal (B9)")
        } catch (e: IllegalStateException) {
            // diharapkan
        }
        assertTrue("proteksi tetap aktif", UninstallProtection.isActive(context))
    }

    @Test
    fun receiverTerdaftarDenganIzinSistemDanPenjelasan() {
        val info = context.packageManager.getReceiverInfo(component, PackageManager.GET_META_DATA)
        assertEquals(android.Manifest.permission.BIND_DEVICE_ADMIN, info.permission)
        assertEquals(R.xml.device_admin_policies, info.metaData.getInt("android.app.device_admin"))
        val explanation = UninstallProtection.activationIntent(context).getStringExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION)
        assertEquals(context.getString(R.string.up_admin_explanation), explanation)
    }
}
