package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import kotlinx.coroutines.launch

/**
 * Onboarding singkat saat aplikasi pertama kali dibuka.
 * Tujuannya dua: minta izin yang memang dibutuhkan (storage/notifikasi), dan
 * mengantar user ke Wireless Debugging — bukan mengklaim "semua tweak bisa jalan"
 * tanpa izin.
 */
@Composable
fun OnboardingScreen(
    viewModel: InsViewModel,
    onDone: () -> Unit
) {
    val pager = rememberPagerState(pageCount = { 3 })
    val scope = androidx.compose.runtime.rememberCoroutineScope()

    // Izin runtime (notifikasi + media) diminta lewat launcher Activity modern —
    // sebelumnya memanggil requestStoragePermission() yang hanya membuka layar
    // Settings "All files access", jadi tidak ada dialog izin sama sekali.
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        viewModel.checkStoragePermission()
    }

    val requestEssentialPermissions: () -> Unit = {
        val wanted = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
            addAll(com.example.system.StorageAccessEngine.runtimeMediaPermissions())
        }.distinct().toTypedArray()
        runCatching { permissionLauncher.launch(wanted) }
        // lanjut buka dialog "akses semua file" di aplikasi ini (1 alur, 2 dialog)
        runCatching { viewModel.requestStoragePermission() }
        viewModel.checkStoragePermission()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SleekBackground)
            .windowInsetsPadding(WindowInsets.statusBars)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 22.dp, vertical = 10.dp)
    ) {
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
                    .clickable { onDone() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        }

        HorizontalPager(
            state = pager,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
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
                    body = "Storage dipakai untuk file terminal (ls, cat, nano). Kamera untuk preview & foto. " +
                        "Notifikasi dipakai saat pairing ADB otomatis meminta kode 6 digit.",
                    icon = Icons.Rounded.FolderOpen,
                    content = {
                        Column(Modifier.fillMaxWidth().padding(top = 18.dp)) {
                            val storageGranted by viewModel.isStoragePermissionGranted.collectAsState()
                            val ctx = androidx.compose.ui.platform.LocalContext.current
                            val notifGranted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                                androidx.core.content.ContextCompat.checkSelfPermission(
                                    ctx,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) == android.content.pm.PackageManager.PERMISSION_GRANTED
                            OnboardAction(
                                title = "Izinkan file & notifikasi",
                                done = storageGranted && notifGranted,
                                onClick = { requestEssentialPermissions() },
                                note = "Muncul dialog izin Android. Untuk akses penuh semua folder, " +
                                    "aktifkan \"All files access\" di langkah berikutnya."
                            )
                            if (!storageGranted) {
                                Spacer(Modifier.height(10.dp))
                                OnboardAction(
                                    title = "Akses penuh semua folder (opsional)",
                                    done = false,
                                    onClick = { viewModel.requestStoragePermission() },
                                    note = "Membuka Setelan Android → izinkan akses semua file."
                                )
                            }
                        }
                    }
                )
                else -> OnboardPage(
                    kicker = "AKSES SISTEM",
                    title = "Aktifkan Wireless Debugging",
                    body = "Tweak sistem (FPS, ping, Game Mode) butuh izin shell UID 2000. " +
                        "Cara paling aman tanpa root: Wireless Debugging milik Android sendiri.",
                    icon = Icons.Rounded.NotificationsActive,
                    content = {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            GuideLine("1", "Buka Pengaturan → Tentang ponsel → ketuk \"Nomor bentukan\" 7× untuk membuka Opsi Pengembang.")
                            GuideLine("2", "Opsi Pengembang → aktifkan \"Wireless debugging\" (HP harus tersambung Wi-Fi).")
                            GuideLine("3", "Masuk Wireless debugging → \"Pair device with pairing code\". Muncul port & kode 6 digit.")
                            GuideLine("4", "Kembali ke INS Terminal → tab Tweaks → ADB → isi port + kode → Pair.")
                            Spacer(Modifier.height(14.dp))
                            ActionPill(
                                text = "Buka Opsi Pengembang",
                                onClick = { viewModel.launchDeveloperSettingsFromOnboarding() }
                            )
                            Spacer(Modifier.height(8.dp))
                            ActionPill(
                                text = "Buka Wireless Debugging",
                                onClick = { viewModel.openWirelessDebuggingSettings() }
                            )
                        }
                    }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row {
                repeat(3) { i ->
                    Box(
                        Modifier
                            .padding(end = 6.dp)
                            .size(width = if (i == pager.currentPage) 18.dp else 6.dp, height = 6.dp)
                            .clip(CircleShape)
                            .background(if (i == pager.currentPage) Accent else SleekBorder)
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Accent)
                    .clickable {
                        if (pager.currentPage < 2) {
                            scope.launch { pager.animateScrollToPage(pager.currentPage + 1) }
                        } else {
                            onDone()
                        }
                    }
                    .padding(horizontal = 18.dp, vertical = 11.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (pager.currentPage < 2) "Lanjut" else "Mulai",
                        color = OnAccent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = Lexend
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.Rounded.ArrowForward, contentDescription = null, tint = OnAccent, modifier = Modifier.size(16.dp))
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
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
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
        Text(kicker, color = Accent, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 1.4.sp, fontFamily = Mono)
        Spacer(Modifier.height(8.dp))
        Text(
            title,
            color = SleekTextPrimary,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            fontWeight = FontWeight.SemiBold,
            fontFamily = Lexend,
            letterSpacing = (-0.4).sp
        )
        Spacer(Modifier.height(12.dp))
        Text(
            body,
            color = SleekTextSecondary,
            fontSize = 13.5.sp,
            lineHeight = 21.sp,
            fontFamily = Lexend
        )
        content?.invoke(this)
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
            if (note != null) {
                Text(note, color = SleekTextSubtle, fontSize = 11.sp, fontFamily = Lexend)
            }
        }
        if (done) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = SleekMint, modifier = Modifier.size(18.dp))
        } else {
            Text("Buka", color = Accent, fontSize = 12.sp, fontFamily = Lexend)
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

