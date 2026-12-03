package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.InsViewModel
import com.example.ui.theme.*

/**
 * Onboarding saat aplikasi pertama kali dibuka.
 *
 * CATATAN PENTING (v1.13 build 2):
 * Versi sebelumnya memakai `HorizontalPager`. Di beberapa perangkat pager
 * melempar exception saat `animateScrollToPage` dipanggil dari coroutine
 * (`rememberCoroutineScope`) sehingga tombol "Lanjut" mematikan aplikasi.
 * Sekarang seluruh layar hanya memakai satu `Int` state + `when()`.
 * Tidak ada pager, tidak ada coroutine untuk navigasi, tidak ada launcher izin
 * di dalam Composable. Tombol "Lanjut" dijamin hanya mengubah satu angka.
 */
@Composable
fun OnboardingScreen(
    viewModel: InsViewModel,
    onDone: () -> Unit
) {
    var page by remember { mutableIntStateOf(0) }
    val totalPages = 3

    val storageGranted by viewModel.isStoragePermissionGranted.collectAsState()
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val notifGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
        androidx.core.content.ContextCompat.checkSelfPermission(
            ctx,
            Manifest.permission.POST_NOTIFICATIONS
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

    /** Selesai: selalu berhasil walau salah satu langkah ViewModel gagal. */
    val finish: () -> Unit = {
        runCatching { viewModel.completeOnboarding() }
        runCatching { onDone() }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SleekBackground)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 22.dp, vertical = 10.dp)
    ) {
        // ── Header ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "INS Terminal",
                color = SleekTextPrimary,
                fontSize = 15.sp,
                fontFamily = Lexend,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                "Lewati",
                color = SleekTextSecondary,
                fontSize = 12.sp,
                fontFamily = Lexend,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { finish() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        // ── Isi halaman (tanpa pager) ──
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            when (page) {
                0 -> OnboardPage(
                    kicker = "SELAMAT DATANG",
                    title = "Terminal Android yang jujur",
                    body = "Setiap perintah shell dijalankan sungguhan oleh /system/bin/sh. " +
                        "Kalau sebuah tool tidak ada di HP-mu, kamu akan melihat \"not found\" — bukan output palsu.",
                    icon = Icons.Rounded.Security
                )

                1 -> OnboardPage(
                    kicker = "IZIN",
                    title = "Kasih akses seperlunya",
                    body = "Storage dipakai untuk file terminal. Notifikasi dipakai saat pairing ADB " +
                        "meminta kode 6 digit — tanpa izin ini kotak kodenya tidak akan muncul.",
                    icon = Icons.Rounded.FolderOpen
                ) {
                    OnboardAction(
                        title = if (storageGranted && notifGranted) "Izin sudah lengkap" else "Izinkan file & notifikasi",
                        done = storageGranted && notifGranted,
                        onClick = {
                            runCatching { viewModel.requestEssentialRuntimePermissions() }
                            runCatching { viewModel.checkStoragePermission() }
                        },
                        note = "Dialog izin muncul langsung di aplikasi."
                    )
                    Spacer(Modifier.height(10.dp))
                    OnboardAction(
                        title = "Akses penuh semua folder",
                        done = storageGranted,
                        onClick = { runCatching { viewModel.requestStoragePermission() } },
                        note = "Untuk baca/tulis di luar folder aplikasi (mis. /sdcard/Download)."
                    )
                }

                else -> OnboardPage(
                    kicker = "AKSES SISTEM",
                    title = "Aktifkan Wireless Debugging",
                    body = "Tweak sistem (FPS, ping, Game Mode) butuh izin shell UID 2000. " +
                        "Cara paling aman tanpa root: Wireless Debugging milik Android sendiri.",
                    icon = Icons.Rounded.NotificationsActive
                ) {
                    GuideLine("1", "Pengaturan → Tentang ponsel → ketuk \"Nomor bentukan\" 7× untuk membuka Opsi Pengembang.")
                    GuideLine("2", "Opsi Pengembang → aktifkan \"Wireless debugging\" (HP harus tersambung Wi-Fi).")
                    GuideLine("3", "Masuk Wireless debugging → \"Pair device with pairing code\". Muncul port & kode 6 digit.")
                    GuideLine("4", "Balik ke app ini → tab Tweaks → kode akan diminta lewat notifikasi, atau isi port + kode di kartu ADB.")
                    Spacer(Modifier.height(14.dp))
                    ActionPill(
                        text = "Buka Opsi Pengembang",
                        onClick = { runCatching { viewModel.launchDeveloperSettingsFromOnboarding() } }
                    )
                    Spacer(Modifier.height(8.dp))
                    ActionPill(
                        text = "Buka Wireless Debugging",
                        onClick = { runCatching { viewModel.openWirelessDebuggingSettings() } }
                    )
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        // ── Footer: indikator + tombol ──
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row {
                repeat(totalPages) { i ->
                    Box(
                        Modifier
                            .padding(end = 6.dp)
                            .size(width = if (i == page) 18.dp else 6.dp, height = 6.dp)
                            .clip(CircleShape)
                            .background(if (i == page) Accent else SleekBorder)
                    )
                }
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Accent)
                    .clickable {
                        // Satu-satunya efek: ubah angka halaman / selesaikan.
                        if (page < totalPages - 1) page += 1 else finish()
                    }
                    .padding(horizontal = 18.dp, vertical = 11.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (page < totalPages - 1) "Lanjut" else "Mulai",
                        color = OnAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = Lexend
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        Icons.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = OnAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardPage(
    kicker: String,
    title: String,
    body: String,
    icon: ImageVector,
    content: (@Composable ColumnScope.() -> Unit)? = null
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp)
    ) {
        Box(
            Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(SleekSurfaceCard)
                .border(1.dp, SleekBorder, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.height(22.dp))
        Text(
            kicker,
            color = Accent,
            fontSize = 10.sp,
            letterSpacing = 1.6.sp,
            fontFamily = Mono
        )
        Spacer(Modifier.height(10.dp))
        Text(
            title,
            color = SleekTextPrimary,
            fontSize = 30.sp,
            lineHeight = 36.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = Lexend
        )
        Spacer(Modifier.height(14.dp))
        Text(
            body,
            color = SleekTextSecondary,
            fontSize = 14.sp,
            lineHeight = 22.sp,
            fontFamily = Lexend
        )
        if (content != null) {
            Column(Modifier.fillMaxWidth().padding(top = 18.dp)) { content() }
        }
    }
}

@Composable
private fun OnboardAction(
    title: String,
    done: Boolean,
    onClick: () -> Unit,
    note: String? = null
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(SleekSurfaceCard)
            .border(1.dp, SleekBorder, RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = SleekTextPrimary, fontSize = 13.sp, fontFamily = Lexend, fontWeight = FontWeight.Medium)
            note?.let {
                Spacer(Modifier.height(4.dp))
                Text(it, color = SleekTextSubtle, fontSize = 11.sp, lineHeight = 16.sp, fontFamily = Lexend)
            }
        }
        Spacer(Modifier.width(12.dp))
        if (done) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = Accent, modifier = Modifier.size(18.dp))
        } else {
            Text("Izinkan", color = Accent, fontSize = 12.sp, fontFamily = Lexend)
        }
    }
}

@Composable
private fun GuideLine(step: String, text: String) {
    Row(Modifier.fillMaxWidth().padding(bottom = 10.dp)) {
        Box(
            Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(SleekSurfaceCardElevated),
            contentAlignment = Alignment.Center
        ) {
            Text(step, color = Accent, fontSize = 10.sp, fontFamily = Mono)
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text,
            color = SleekTextSecondary,
            fontSize = 12.5.sp,
            lineHeight = 19.sp,
            fontFamily = Lexend,
            textAlign = TextAlign.Start,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun ActionPill(text: String, onClick: () -> Unit) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(SleekSurface)
            .border(1.dp, SleekBorder, RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = SleekTextPrimary, fontSize = 12.5.sp, fontFamily = Lexend, fontWeight = FontWeight.Medium)
    }
}
