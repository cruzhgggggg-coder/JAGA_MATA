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
    fun formatSalahDitolak() {
        listOf("", "482", "48271", "48a7").forEach { assertTrue(it, PinPolicy.isWeak(it)) }
    }

    @Test
    fun pinAcakDiterima() {
        listOf("4827", "7306", "9153", "6094", "8285").forEach { assertFalse(it, PinPolicy.isWeak(it)) }
    }
}
