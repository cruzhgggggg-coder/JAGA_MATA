package com.jagamata.app.ui.theme

import androidx.compose.ui.graphics.Color

// Design tokens — JagaMata (foundations: variabel koleksi "Warna", mode Light)
// Token statis (brand/aksen) dipakai apa adanya di light & dark; token semantik
// (Background/Surface/Ink/dst.) di-resolve via MaterialTheme — lihat Theme.kt.

// Brand
val Primary = Color(0xFF4A86E8)
val PrimaryDark = Color(0xFF2D70B7)
val Mint = Color(0xFF5FD4A7)
val Sunny = Color(0xFFFFD166)
val Coral = Color(0xFFFF7B6B)

// Text/Ink Soft — ikon & teks sekunder (≥18)
val InkSoft = Color(0xFF6B7B90)

// Support/Decoration — garis, border, pemisah
val Divider = Color(0xFFE3E8EE)

// Support/Nav Active — isian biru muda (nav aktif, chip, surfaceVariant)
val SurfaceAlt = Color(0xFFE1EFFF)

// Accent
val Lavender = Color(0xFFB8A7F5)
val Blush = Color(0xFFFFB4C2)

// Mascot/Iris — pupil mata Kiko
val Iris = Color(0xFF1B3B6F)

// Hero Stage gradient (dekorasi, maksimal 2–4 per layar)
// Keputusan mode gelap: gradien hero DIPERTAHANKAN di dark — tetap kontras
// dengan teks Ink di atasnya dan menjaga identitas visual hero/Kiko.
val BlueTint = Color(0xFFD6E6FF)
val BlueTintDeep = Color(0xFFB7D2FF)

// Token dasar (dipakai oleh LightColors/DarkColors di Theme.kt)
val Ink = Color(0xFF12263A)
val Cream = Color(0xFFFFF6E9)
val Background = Color(0xFFF2F7FF)
val Surface = Color(0xFFFFFFFF)

// Mode gelap (tokens.md: Mode Dark/Background & Surface + turunan kontras AA)
val DarkBackground = Color(0xFF0F1B2D)
val DarkSurface = Color(0xFF1A2A42)
val DarkOnSurface = Color(0xFFF2F7FF) // kontras ~14:1 di atas #0F1B2D / #1A2A42
val DarkSurfaceAlt = Color(0xFF243B58) // turunan gelap SurfaceAlt #E1EFFF
val DarkOnSurfaceVariant = Color(0xFFA3B4C6) // InkSoft dicerahkan agar lulus AA di surface gelap
val DarkOutline = Color(0xFF3A4F6A) // turunan Divider untuk mode gelap
val DarkCream = Color(0xFF2A3140) // Cream diredupkan agar kartu tetap terbaca di navy
val DarkPrimaryDeep = Color(0xFF6BA3F5) // PrimaryDeep dicerahkan; #2D70B7 gagal AA di bg gelap

// Zona jarak §2.23
val ZoneSafe = Mint
val ZoneWarn = Sunny
val ZoneDanger = Coral
