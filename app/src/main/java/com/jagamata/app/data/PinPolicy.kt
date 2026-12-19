package com.jagamata.app.data

/**
 * Aturan kekuatan PIN orang tua (4 digit). Menolak pola yang mudah ditebak anak.
 * Murni Kotlin supaya bisa diuji di JVM unit test.
 */
object PinPolicy {
    const val PIN_LENGTH = 4
    private const val MIN_DISTINCT_DIGITS = 3

    /**
     * Posisi tombol pada keypad telepon (baris, kolom). `0` di bawah `8`.
     * Dipakai untuk menolak PIN yang semuanya berada pada satu garis lurus
     * (2580, 147, 159, dst.) — B8: bukan daftar string yang bisa bolong.
     */
    private val KEYPAD_POSITION =
        mapOf(
            '1' to (0 to 0), '2' to (0 to 1), '3' to (0 to 2),
            '4' to (1 to 0), '5' to (1 to 1), '6' to (1 to 2),
            '7' to (2 to 0), '8' to (2 to 1), '9' to (2 to 2),
            '0' to (3 to 1),
        )

    /** Empat sudut keypad (1-3-7-9) dalam urutan apa pun: belah ketupat yang mudah ditebak. */
    private val KEYPAD_CORNER_DIGITS = setOf('1', '3', '7', '9')

    /** True bila [pin] bukan 4 digit atau polanya mudah ditebak. */
    fun isWeak(pin: String): Boolean =
        pin.length != PIN_LENGTH ||
            pin.any { it !in '0'..'9' } ||
            // 0000, 1112, 1212, 1122, 1221
            pin.toSet().size < MIN_DISTINCT_DIGITS ||
            isArithmeticSequence(pin) ||
            isLikelyYear(pin) ||
            isKeypadLine(pin) ||
            pin.toSet() == KEYPAD_CORNER_DIGITS

    /** Selisih antar-digit selalu sama, termasuk yang melewati 9 ke 0: 1234, 9876, 2468, 7890. */
    private fun isArithmeticSequence(pin: String): Boolean = pin.zipWithNext { a, b -> (b - a + 10) % 10 }.toSet().size == 1

    /** Tahun lahir (1900-2099) adalah tebakan yang umum. */
    private fun isLikelyYear(pin: String): Boolean = pin.startsWith("19") || pin.startsWith("20")

    /**
     * B8: semua digit berada pada satu garis lurus pada keypad — 123, 456, 789, 147, 2580,
     * 369, 159, 357, dan turunan 4-digit di garis yang sama (1234→tidak, karena 1234 sudah
     * ditangkap deret aritmetika; 1258, 1470, dst. ikut tertangkap di sini).
     */
    private fun isKeypadLine(pin: String): Boolean {
        val points = pin.map { KEYPAD_POSITION.getValue(it) }
        val (x0, y0) = points[0]
        val (x1, y1) = points[1]
        for (i in 2 until points.size) {
            val (xi, yi) = points[i]
            if ((x1 - x0) * (yi - y0) != (y1 - y0) * (xi - x0)) return false
        }
        return true
    }
}
