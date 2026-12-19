package com.jagamata.app.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinPolicyTest {
    @Test
    fun semuaDigitKembarDitolak() {
        ('0'..'9').forEach { d -> assertTrue("$d", PinPolicy.isWeak(d.toString().repeat(4))) }
    }

    @Test
    fun polaBerulangDitolak() {
        listOf("1212", "1122", "1221", "1112", "9000").forEach { assertTrue(it, PinPolicy.isWeak(it)) }
    }

    @Test
    fun deretAngkaDitolak() {
        listOf("1234", "4321", "0123", "7890", "9876", "2468", "1357").forEach { assertTrue(it, PinPolicy.isWeak(it)) }
    }

    @Test
    fun tahunDanPolaKeypadDitolak() {
        listOf("1990", "2015", "2580", "0852", "1397").forEach { assertTrue(it, PinPolicy.isWeak(it)) }
    }

    @Test
    fun polaKeypadLengkapDitolak() {
        // B8: semua permutasi sudut keypad (1-3-7-9) + garis lurus 4 titik (2-5-8-0).
        listOf("1937", "1379", "7391", "3917", "3179", "7139", "9317", "7931", "3971", "9713", "1793", "1973")
            .forEach { assertTrue("sudut $it", PinPolicy.isWeak(it)) }
        listOf("2580", "0852", "8520", "5208", "2085", "2850", "5802", "0258")
            .forEach { assertTrue("garis $it", PinPolicy.isWeak(it)) }
    }

    @Test
    fun formatSalahDitolak() {
        listOf("", "482", "48271", "48a7").forEach { assertTrue(it, PinPolicy.isWeak(it)) }
    }

    @Test
    fun pinAcakDiterima() {
        // 8285 sengaja dihapus: 2-5-8 berada pada garis vertikal keypad (B8 menolaknya).
        listOf("4827", "7306", "9153", "6094", "3816", "4729").forEach { assertFalse(it, PinPolicy.isWeak(it)) }
    }
}
