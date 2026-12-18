package com.jagamata.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.KeyStoreException
import javax.crypto.KeyGenerator

class PinHashCipherTest {
    private val hash = SettingsRepository.hashPin("4827", "salt")

    private fun cipher(): PinHashCipher {
        val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        return PinHashCipher { key }
    }

    @Test
    fun hashKembaliUtuhDanTidakTersimpanPolos() {
        val cipher = cipher()
        val stored = cipher.encrypt(hash)
        assertTrue(cipher.isEncrypted(stored))
        assertFalse(stored.contains(hash))
        assertEquals(hash, cipher.decrypt(stored))
        assertNotEquals("IV harus acak", stored, cipher.encrypt(hash))
    }

    @Test
    fun hashLamaTanpaEnkripsiTetapTerbaca() {
        assertFalse(cipher().isEncrypted(hash))
        assertEquals(hash, cipher().decrypt(hash))
    }

    @Test
    fun dataRusakAtauKunciLainMenolakSemuaPin() {
        val stored = cipher().encrypt(hash)
        listOf(cipher().decrypt(stored), cipher().decrypt("enc1:rusak")).forEach {
            assertEquals("", it)
            assertFalse(SettingsRepository.pinMatches("4827", "salt", it))
        }
    }

    @Test
    fun keystoreBermasalahTidakMenggagalkanPembuatanPin() {
        val broken = PinHashCipher { throw KeyStoreException("rusak") }
        assertEquals(hash, broken.decrypt(broken.encrypt(hash)))
    }
}
