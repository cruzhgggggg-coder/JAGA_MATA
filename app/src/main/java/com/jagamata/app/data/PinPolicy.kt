package com.jagamata.app.data

/**
 * Aturan kekuatan PIN orang tua (4 digit). Menolak pola yang mudah ditebak anak.
 * Murni Kotlin supaya bisa diuji di JVM unit test.
 */
object PinPolicy {
    const val PIN_LENGTH = 4
    private const val MIN_DISTINCT_DIGITS = 3

    /** Pola garis pada keypad yang tidak tertangkap aturan deret angka. */
    private val KEYPAD_PATTERNS = setOf("2580", "0852", "1397", "1793", "3179", "7139", "9317", "7931", "3971", "9713")

    /** True bila [pin] bukan 4 digit atau polanya mudah ditebak. */
    fun isWeak(pin: String): Boolean =
        pin.length != PIN_LENGTH ||
            pin.any { it !in '0'..'9' } ||
            // 0000, 1112, 1212, 1122, 1221
            pin.toSet().size < MIN_DISTINCT_DIGITS ||
            isArithmeticSequence(pin) ||
            isLikelyYear(pin) ||
            pin in KEYPAD_PATTERNS

    /** Selisih antar-digit selalu sama, termasuk yang melewati 9 ke 0: 1234, 9876, 2468, 7890. */
    private fun isArithmeticSequence(pin: String): Boolean = pin.zipWithNext { a, b -> (b - a + 10) % 10 }.toSet().size == 1

    /** Tahun lahir (1900-2099) adalah tebakan yang umum. */
    private fun isLikelyYear(pin: String): Boolean = pin.startsWith("19") || pin.startsWith("20")
}
