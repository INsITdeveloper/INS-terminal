package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.InsViewModel
import com.example.ui.components.*
import com.example.ui.theme.*

@Composable
fun TweaksScreen(
    viewModel: InsViewModel,
    modifier: Modifier = Modifier
) {
    val privilegeStatus by viewModel.privilegeStatus.collectAsState()
    val adbStatusMessage by viewModel.adbStatusMessage.collectAsState()
    val isAdbBusy by viewModel.isAdbBusy.collectAsState()
    val isAutoPairing by viewModel.adbAutoPairingActive.collectAsState()
    val displayCaps by viewModel.displayCaps.collectAsState()
    val displayState by viewModel.displayState.collectAsState()
    val perfState by viewModel.perfState.collectAsState()
    val telemetry by viewModel.telemetryState.collectAsState()
    val gameBoostResult by viewModel.gameBoostResult.collectAsState()
    val gameBoostTarget by viewModel.gameBoostTarget.collectAsState()
    val isGameBoostBusy by viewModel.isGameBoostBusy.collectAsState()

    var pairPort by remember { mutableStateOf("") }
    var pairCode by remember { mutableStateOf("") }
    var showManual by remember { mutableStateOf(false) }

    // Log crash terakhir (kalau ada) — bisa dibaca & disalin tanpa PC.
    val ctxCrash = androidx.compose.ui.platform.LocalContext.current
    var crashLog by remember { mutableStateOf<String?>(null) }
    var showCrash by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        crashLog = runCatching { com.example.InsApplication.readLastCrash(ctxCrash) }.getOrNull()
    }

    // Kalau notifikasi diblokir, kotak kode di notifikasi tidak akan pernah muncul ->
    // form manual harus langsung terlihat, bukan disembunyikan di balik tombol.
    LaunchedEffect(adbStatusMessage) {
        val msg = adbStatusMessage.orEmpty()
        if (msg.contains("manual", ignoreCase = true) && !showManual) showManual = true
        if (msg.contains("diblokir", ignoreCase = true) && !showManual) showManual = true
    }
    var showGuide by remember { mutableStateOf(false) }

    val accessOk = privilegeStatus.isRooted || privilegeStatus.isShizukuAvailable ||
        privilegeStatus.isAdbConnected || privilegeStatus.hasWriteSecureSettings

    // ADB: kalau belum ada akses sama sekali, alur pairing langsung ditawarkan
    // begitu tab Tweaks dibuka (tanpa harus mencari tombol "Pair otomatis").
    LaunchedEffect(Unit) {
        if (!accessOk) {
            runCatching { viewModel.maybeAutoStartAdbPairing("buka tab Tweaks") }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(SleekBackground)
            .padding(horizontal = 18.dp),
        contentPadding = PaddingValues(top = 4.dp, bottom = 40.dp)
    ) {
        // ── Ringkasan akses ────────────────────────────────────────────────
        item {
            Spacer(Modifier.height(6.dp))
            InsCard(padding = 16.dp) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            if (accessOk) "Akses sistem aktif" else "Akses sistem terbatas",
                            color = SleekTextPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = Lexend
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            when {
                                privilegeStatus.isRooted -> "Root (${privilegeStatus.rootManager}) • semua tweak kernel tersedia"
                                privilegeStatus.isShizukuAvailable -> "Shizuku UID 2000 • tweak sistem tanpa root"
                                privilegeStatus.isAdbConnected -> "ADB nirkabel port ${privilegeStatus.adbPort} • UID 2000"
                                privilegeStatus.hasWriteSecureSettings -> "WRITE_SECURE_SETTINGS diberikan • sebagian tweak aktif"
                                else -> "Tanpa root/ADB, hanya pengaturan aplikasi & jaringan dasar"
                            },
                            color = SleekTextSecondary,
                            fontSize = 12.sp,
                            fontFamily = Lexend
                        )
                    }
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (accessOk) AccentSoft else SleekSurface)
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(
                            if (accessOk) "SIAP" else "BELUM",
                            color = if (accessOk) Accent else SleekTextSubtle,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.SemiBold,
                            fontFamily = Mono
                        )
                    }
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AccessPill("Root", privilegeStatus.isRooted)
                    AccessPill("Shizuku", privilegeStatus.isShizukuAvailable)
                    AccessPill("ADB", privilegeStatus.isAdbConnected)
                    AccessPill("Settings", privilegeStatus.hasWriteSecureSettings)
                }
            }
        }

        // ── ADB nirkabel ──────────────────────────────────────────────────
        item { SectionLabel("ADB nirkabel", if (isAutoPairing) "mencari…" else null) }
        item {
            InsCard {
                Text(
                    "Hubungkan lewat Wireless Debugging bawaan Android (tanpa PC, tanpa root).",
                    color = SleekTextSecondary,
                    fontSize = 12.sp,
                    fontFamily = Lexend
                )
                Spacer(Modifier.height(12.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(
                        text = if (isAutoPairing) "Mencari…" else "Pair otomatis",
                        onClick = {
                            if (isAutoPairing) viewModel.stopAdbAutoPairing() else viewModel.startAdbAutoPairing()
                        },
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Wifi
                    )
                    SecondaryButton(
                        text = "Auto connect",
                        onClick = { viewModel.adbAutoConnect() },
                        modifier = Modifier.weight(1f),
                        enabled = !isAdbBusy
                    )
                }

                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SecondaryButton(
                        text = "Wireless debugging",
                        onClick = { viewModel.openWirelessDebuggingSettings() },
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryButton(
                        text = if (showManual) "Sembunyikan" else "Input manual",
                        onClick = { showManual = !showManual },
                        modifier = Modifier.weight(1f)
                    )
                }

                if (showManual) {
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = pairPort,
                            onValueChange = { pairPort = it.filter { c -> c.isDigit() } },
                            label = { Text("Port pairing", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("field_adb_pair_port"),
                            colors = insFieldColors()
                        )
                        OutlinedTextField(
                            value = pairCode,
                            onValueChange = { pairCode = it.filter { c -> c.isDigit() }.take(6) },
                            label = { Text("Kode 6 digit", fontSize = 11.sp) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f).testTag("field_adb_pair_code"),
                            colors = insFieldColors()
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    PrimaryButton(
                        text = "Pair perangkat",
                        onClick = { viewModel.adbPair(pairPort, pairCode) },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !isAdbBusy && pairPort.isNotBlank() && pairCode.length == 6,
                        icon = Icons.Rounded.Check
                    )
                }

                adbStatusMessage?.let { msg ->
                    Spacer(Modifier.height(12.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(SleekSurface)
                            .border(1.dp, SleekBorder, RoundedCornerShape(10.dp))
                            .padding(11.dp)
                    ) {
                        Text(msg, color = SleekTextSecondary, fontSize = 11.5.sp, lineHeight = 17.sp, fontFamily = Mono)
                    }
                }

                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Belum bisa membuka Opsi Pengembang?", color = SleekTextSubtle, fontSize = 11.sp, fontFamily = Lexend)
                    TextButton(onClick = { showGuide = !showGuide }, contentPadding = PaddingValues(horizontal = 6.dp)) {
                        Text(if (showGuide) "Tutup" else "Lihat cara", color = Accent, fontSize = 11.sp, fontFamily = Lexend)
                    }
                }
                if (showGuide) {
                    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
                        GuideStep("1", "Pengaturan → Tentang ponsel → ketuk “Nomor bentukan” 7×. Masukkan PIN/pola jika diminta.")
                        GuideStep("2", "Kembali → Sistem → Opsi Pengembang → aktifkan “Wireless debugging”.")
                        GuideStep("3", "Masuk “Wireless debugging” → “Pair device with pairing code” → salin port & 6 digit kode.")
                        GuideStep("4", "Di sini: ketuk “Input manual”, isi port + kode, lalu “Pair perangkat”. Setelah itu tekan “Auto connect”.")
                        TextButton(onClick = { viewModel.launchDeveloperSettings(viewModel.getApplication()) }) {
                            Text("Buka Opsi Pengembang", color = Accent, fontSize = 11.5.sp, fontFamily = Lexend)
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))
                SettingRow(
                    title = "Grant WRITE_SECURE_SETTINGS",
                    subtitle = "Izinkan app menulis pengaturan sistem tanpa root (via ADB)",
                    onClick = {
                        if (privilegeStatus.isAdbConnected) viewModel.adbGrantSecureSettings()
                    },
                    trailing = {
                        Text(
                            if (privilegeStatus.hasWriteSecureSettings) "Aktif" else if (privilegeStatus.isAdbConnected) "Buka" else "Butuh ADB",
                            color = if (privilegeStatus.hasWriteSecureSettings) SleekMint else SleekTextSubtle,
                            fontSize = 11.sp,
                            fontFamily = Mono
                        )
                    }
                )
            }
        }

        // ── Game boost ────────────────────────────────────────────────────
        item { SectionLabel("Game boost", "real-time readback") }
        item {
            InsCard {
                Text(
                    "Memakai Game Mode API Android 12+, battery whitelist, dan animasi 0.5×. Butuh Shizuku/ADB untuk hasil penuh.",
                    color = SleekTextSecondary,
                    fontSize = 12.sp,
                    fontFamily = Lexend
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = gameBoostTarget,
                    onValueChange = { viewModel.setGameBoostTarget(it) },
                    placeholder = { Text("com.mobile.legends", fontSize = 12.sp, color = SleekTextSubtle) },
                    label = { Text("Paket game (opsional)", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    colors = insFieldColors()
                )
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(
                        text = if (isGameBoostBusy) "Memproses…" else "Boost",
                        onClick = { viewModel.applyGameBoostNow() },
                        modifier = Modifier.weight(1f),
                        enabled = !isGameBoostBusy,
                        icon = Icons.Rounded.Bolt
                    )
                    SecondaryButton(
                        text = "Deteksi",
                        onClick = { viewModel.detectForegroundGame() },
                        modifier = Modifier.weight(1f)
                    )
                    SecondaryButton(
                        text = "Revert",
                        onClick = { viewModel.revertGameBoostNow() },
                        modifier = Modifier.weight(1f),
                        danger = true
                    )
                }
                gameBoostResult?.let { result ->
                    Spacer(Modifier.height(12.dp))
                    ResultBlock(result.message, result.isSuccess)
                }
            }
        }

        // ── Display ───────────────────────────────────────────────────────
        item { SectionLabel("Layar & fps", "panel ${displayCaps.maxHardwareRefreshRate}Hz") }
        item {
            InsCard {
                Text(
                    "Mode yang didukung panel: ${displayCaps.supportedRefreshRates.joinToString(", ") { "${it}Hz" }}",
                    color = SleekTextSecondary,
                    fontSize = 12.sp,
                    fontFamily = Lexend
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(60, 90, 120).forEach { hz ->
                        val supported = displayCaps.supportedRefreshRates.any { it >= hz } || hz == 60
                        InsChip(
                            text = "${hz}Hz",
                            selected = displayState.refreshRateHz == hz,
                            onClick = if (supported) ({ viewModel.setDisplayRefreshRate(hz) }) else null
                        )
                    }
                    InsChip(
                        text = "Reset",
                        selected = false,
                        onClick = { viewModel.fallbackFpsToDefault() }
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Refresh rate tidak bisa melebihi panel: ${displayCaps.maxHardwareRefreshRate}Hz.",
                    color = SleekTextSubtle,
                    fontSize = 11.sp,
                    fontFamily = Lexend
                )
                Spacer(Modifier.height(6.dp))
                SettingRow(
                    title = "Unlock grafis game",
                    subtitle = "Game Mode + animasi cepat (bukan klaim 144 FPS palsu)",
                    onClick = { viewModel.applyGameGraphicUnlocker() }
                )
                DividerLine()
                SettingRow(
                    title = "Touch sampling",
                    subtitle = "Pointer speed & long-press (sysfs hanya bila root)",
                    value = "${displayState.touchSamplingRatioHz}Hz",
                    onClick = { viewModel.applyRealTouchOptimization(360) }
                )
            }
        }

        // ── Jaringan ──────────────────────────────────────────────────────
        item { SectionLabel("Jaringan & ping", "uji nyata") }
        item {
            InsCard {
                Text(
                    "Ping diukur nyata (TCP 443). Kernel TCP hanya diubah bila ada root/Shizuku, dan hasilnya dibaca ulang.",
                    color = SleekTextSecondary,
                    fontSize = 12.sp,
                    fontFamily = Lexend
                )
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrimaryButton(
                        text = "Stabilkan ping",
                        onClick = { viewModel.applyUltraSignalAndCinemaBoost() },
                        modifier = Modifier.weight(1f),
                        icon = Icons.Rounded.Speed
                    )
                    SecondaryButton(
                        text = "Bersihkan cache",
                        onClick = { viewModel.runQuickCacheCleanup() },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // ── Sistem ────────────────────────────────────────────────────────
        item { SectionLabel("Sistem") }
        item {
            InsCard(padding = 6.dp) {
                SettingRow(
                    title = "HD Screenshot",
                    subtitle = "Simpan PNG resolusi panel penuh",
                    onClick = { viewModel.captureHdScreenshot() },
                    trailing = { Icon(Icons.Rounded.PhotoCamera, null, tint = SleekTextSubtle, modifier = Modifier.size(18.dp)) }
                )
                DividerLine()
                SettingRow(
                    title = "Perbarui status akses",
                    subtitle = "Baca ulang root/Shizuku/ADB",
                    onClick = { viewModel.refreshPrivilegeStatus() },
                    trailing = { Icon(Icons.Rounded.Refresh, null, tint = SleekTextSubtle, modifier = Modifier.size(18.dp)) }
                )
                DividerLine()
                SettingRow(
                    title = if (crashLog != null) "Log crash terakhir ada" else "Log crash",
                    subtitle = if (crashLog != null) "Ketuk untuk lihat & salin" else "Tidak ada crash tercatat",
                    onClick = { if (crashLog != null) showCrash = !showCrash },
                    trailing = {
                        Text(
                            if (crashLog != null) (if (showCrash) "TUTUP" else "LIHAT") else "—",
                            color = if (crashLog != null) Accent else SleekTextSubtle,
                            fontSize = 11.sp,
                            fontFamily = Mono
                        )
                    }
                )
                if (showCrash && crashLog != null) {
                    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp)) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(SleekSurface)
                                .border(1.dp, SleekBorder, RoundedCornerShape(10.dp))
                                .padding(10.dp)
                                .heightIn(max = 220.dp)
                                .verticalScroll(androidx.compose.foundation.rememberScrollState())
                        ) {
                            Text(
                                crashLog.orEmpty(),
                                color = SleekTextSecondary,
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                                fontFamily = Mono
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "SALIN LOG",
                            color = Accent,
                            fontSize = 11.sp,
                            fontFamily = Mono,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    runCatching {
                                        val cm = ctxCrash.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                                            as? android.content.ClipboardManager
                                        cm?.setPrimaryClip(
                                            android.content.ClipData.newPlainText("INS crash", crashLog.orEmpty())
                                        )
                                    }
                                }
                                .padding(vertical = 6.dp, horizontal = 2.dp)
                        )
                    }
                }
                DividerLine()
                SettingRow(
                    title = "Ulangi panduan & izin",
                    subtitle = "Tampilkan lagi onboarding",
                    onClick = { viewModel.resetOnboarding() },
                    trailing = { Icon(Icons.Rounded.ExpandMore, null, tint = SleekTextSubtle, modifier = Modifier.size(18.dp)) }
                )
            }
        }

        item {
            Spacer(Modifier.height(18.dp))
            Text(
                "Angka di atas dibaca langsung dari perangkat. Yang tidak tersedia ditandai “—” alih-alih angka palsu.",
                color = SleekTextSubtle,
                fontSize = 10.5.sp,
                lineHeight = 16.sp,
                fontFamily = Lexend
            )
        }
    }
}

@Composable
private fun AccessPill(label: String, ok: Boolean) {
    Row(
        Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(SleekSurface)
            .border(1.dp, if (ok) Accent.copy(alpha = 0.35f) else SleekBorder, RoundedCornerShape(999.dp))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(5.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(if (ok) SleekMint else SleekTextSubtle)
        )
        Spacer(Modifier.width(5.dp))
        Text(label, color = if (ok) SleekTextPrimary else SleekTextSubtle, fontSize = 10.5.sp, fontFamily = Mono)
    }
}

@Composable
private fun GuideStep(num: String, text: String) {
    Row(Modifier.fillMaxWidth().padding(bottom = 9.dp)) {
        Box(
            Modifier
                .size(18.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(SleekSurfaceCardElevated),
            contentAlignment = Alignment.Center
        ) {
            Text(num, color = Accent, fontSize = 9.5.sp, fontFamily = Mono)
        }
        Spacer(Modifier.width(9.dp))
        Text(text, color = SleekTextSecondary, fontSize = 11.5.sp, lineHeight = 17.sp, fontFamily = Lexend, modifier = Modifier.weight(1f))
    }
}

@Composable
private fun ResultBlock(message: String, success: Boolean) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(SleekContainerDark)
            .border(1.dp, SleekBorder, RoundedCornerShape(10.dp))
            .padding(11.dp)
    ) {
        Column {
            Text(
                if (success) "Berhasil" else "Sebagian gagal",
                color = if (success) SleekMint else SleekAmber,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                fontFamily = Mono
            )
            Spacer(Modifier.height(5.dp))
            Text(message, color = SleekTextSecondary, fontSize = 11.5.sp, lineHeight = 17.sp, fontFamily = Mono)
        }
    }
}

@Composable
private fun insFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedTextColor = SleekTextPrimary,
    unfocusedTextColor = SleekTextPrimary,
    focusedBorderColor = Accent.copy(alpha = 0.6f),
    unfocusedBorderColor = SleekBorder,
    focusedLabelColor = Accent,
    unfocusedLabelColor = SleekTextSubtle,
    cursorColor = Accent,
    focusedContainerColor = SleekSurface,
    unfocusedContainerColor = SleekSurface
)
