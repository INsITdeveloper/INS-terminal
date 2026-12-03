package com.example.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Palet minimal (monokrom + satu aksen lime).
 * Semua nama lama dipertahankan sebagai alias supaya layar lama tetap kompilasi,
 * tetapi warnanya sekarang tenang — bukan neon "AI slop".
 */

// Basis
val SleekBackground = Color(0xFF1B1B1B)
val SleekSurface = Color(0xFF202020)
val SleekSurfaceCard = Color(0xFF232323)
val SleekSurfaceCardElevated = Color(0xFF2A2A2A)
val SleekContainerSlate = Color(0xFF2A2A2A)
val SleekContainerDark = Color(0xFF161616)
val SleekBorder = Color(0xFF2E2E2E)
val SleekBorderSubtle = Color(0xFF262626)

// Aksen utama — dipakai hemat
val Accent = Color(0xFF7FE0B2)
val AccentSoft = Color(0xFF1F3A30)
val OnAccent = Color(0xFF0B1410)

// Netral terang (pengganti "ice blue")
val SleekIceBlue = Color(0xFFEAEAEA)
val SleekPeriwinkle = Color(0xFFCFCFCF)

// Status (muted, tidak neon)
val SleekMint = Color(0xFF6FD3A0)
val SleekEmerald = Color(0xFF5FC78A)
val SleekAmber = Color(0xFFD9B36B)
val SleekCoral = Color(0xFFD97A7A)
val SleekCoralContainer = Color(0xFF3A2020)
val SleekLavender = Color(0xFFB39DDB)

val SleekTextPrimary = Color(0xFFF1F1F1)
val SleekTextSecondary = Color(0xFF9A9A9A)
val SleekTextSubtle = Color(0xFF6B6B6B)

val SleekBlue = Color(0xFF9FB6D9)
val SleekRed = Color(0xFFD97A7A)
val SleekYellow = Color(0xFFD9B36B)
val SleekPurple = Color(0xFFB39DDB)

// Alias lama (tetap dipakai banyak layar)
val CyberVoid = SleekBackground
val CyberSurfaceDark = SleekContainerDark
val CyberSurfaceCard = SleekSurfaceCard
val CyberSurfaceCardElevated = SleekSurfaceCardElevated
val CyberBorder = SleekBorder
val CyberBorderGlow = SleekIceBlue

val NeonCyan = SleekIceBlue
val NeonEmerald = SleekMint
val NeonAmber = SleekAmber
val NeonCrimson = SleekCoral
val NeonViolet = SleekLavender
val NeonBlue = SleekPeriwinkle

val TermGreen = SleekMint
val TermYellow = SleekAmber
val TermCyan = Color(0xFF8FD6D6)
val TermRed = SleekCoral
val TermPurple = SleekLavender
val TermMuted = SleekTextSecondary
val TermWhite = SleekTextPrimary
