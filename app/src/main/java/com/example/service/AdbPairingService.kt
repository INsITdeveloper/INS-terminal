package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput
import com.example.MainActivity
import com.example.system.AdbMdnsDiscovery
import com.example.system.AdbShellEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Asisten pairing ADB nirkabel ala Shizuku.
 *
 * Alur:
 *  1. User menekan "PAIR OTOMATIS" di app.
 *  2. Service mencari port pairing otomatis via mDNS (`_adb-tls-pairing._tcp`).
 *  3. Begitu ketemu, muncul notifikasi yang MEMINTA KODE PAIRING (inline reply) —
 *     jadi user tidak perlu bolak-balik antara layar Setelan dan app.
 *  4. Kode dikirim -> app otomatis pair lalu auto-connect.
 */
class AdbPairingService : Service() {

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var workJob: Job? = null

    companion object {
        const val CHANNEL_ID = "channel_adb_pairing"
        const val NOTIFICATION_ID = 20263
        const val KEY_CODE = "adb_pair_code"
        const val ACTION_SUBMIT_CODE = "com.example.action.ADB_SUBMIT_CODE"
        const val ACTION_STOP = "com.example.action.ADB_PAIRING_STOP"
        const val EXTRA_CODE = "extra_code"

        @Volatile
        var pairingPort: Int = -1
            private set

        /** Status terakhir untuk ditampilkan di UI (bukan cuma di notifikasi). */
        @Volatile
        var lastStatusTitle: String = ""
            private set
        @Volatile
        var lastStatusText: String = ""
            private set
        @Volatile
        var lastStatusHasInput: Boolean = false
            private set
        @Volatile
        var isRunning: Boolean = false
            private set

        fun start(context: Context) {
            val intent = Intent(context, AdbPairingService::class.java)
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: Exception) {
            }
        }

        fun submitCode(context: Context, code: String) {
            val intent = Intent(context, AdbPairingService::class.java).apply {
                action = ACTION_SUBMIT_CODE
                putExtra(EXTRA_CODE, code)
            }
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (_: Exception) {
            }
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, AdbPairingService::class.java))
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        createChannel()
        startForegroundSafe(
            buildNotification(
                "Menyiapkan pairing ADB",
                "Mencari layanan pairing di jaringan lokal...",
                withInput = false
            )
        )
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_SUBMIT_CODE -> {
                val code = intent.getStringExtra(EXTRA_CODE).orEmpty()
                handleSubmittedCode(code)
            }
            ACTION_STOP -> {
                stopSelf()
                return START_NOT_STICKY
            }
            else -> startSearch()
        }
        return START_STICKY
    }

    private fun startSearch() {
        if (workJob?.isActive == true) return
        workJob = scope.launch {
            notifyStatus(
                "Siap pairing ADB",
                "Buka Opsi pengembang → Penelusuran nirkabel → \"Pair device with pairing code\". " +
                    "Dialog itu HARUS tetap terbuka; kodenya akan diminta lewat notifikasi ini.",
                withInput = false
            )

            // Jangan menyerah setelah satu putaran. Dialog pairing bisa dibuka kapan saja
            // oleh user, jadi kita pantau terus (maks 10 menit) sampai port ketemu atau
            // user mengirim kode / menghentikan service.
            var lastHadPairing = false
            val deadline = System.currentTimeMillis() + 600_000L
            while (isActive && System.currentTimeMillis() < deadline) {
                val snap = runCatching { AdbMdnsDiscovery.discoverBoth(this@AdbPairingService, 4000L) }
                    .getOrNull()
                val pairing = snap?.pairing
                if (pairing != null && pairing.port > 0) {
                    pairingPort = pairing.port
                    lastHadPairing = true
                    notifyStatus(
                        "Masukkan kode pairing",
                        "Port ${pairing.port} terdeteksi. Tarik notifikasi ini, ketik 6 digit kode, lalu tekan KIRIM KODE.",
                        withInput = true
                    )
                } else if (lastHadPairing) {
                    lastHadPairing = false
                    notifyStatus(
                        "Dialog pairing tertutup?",
                        "Server pairing hilang (dialog ditutup = server mati). Buka lagi \"Pair device with pairing code\".",
                        withInput = false
                    )
                }
                // Kalau port koneksi sudah terlihat padahal belum pairing, kemungkinan
                // pernah dipasangkan: coba sambung langsung tanpa kode.
                val connectEp = snap?.connect
                if (connectEp != null && connectEp.port > 0 && !lastHadPairing) {
                    val engine = AdbShellEngine.getInstance(applicationContext)
                    if (!engine.isConnected()) {
                        val (ok, _) = runCatching { engine.connect(connectEp.port, connectEp.host) }
                            .getOrElse { false to "" }
                        if (ok) {
                            notifyStatus(
                                "ADB sudah tersambung",
                                "Perangkat ini sudah dipasangkan sebelumnya. Buka INS Terminal untuk memakai tweak.",
                                withInput = false
                            )
                            delay(3000)
                            stopSelf()
                            return@launch
                        }
                    }
                }
                delay(900)
            }
        }
    }

    private fun handleSubmittedCode(code: String) {
        workJob?.cancel()
        workJob = scope.launch {
            if (code.isBlank()) {
                notifyStatus("Kode kosong", "Tarik notifikasi, masukkan 6 digit kode, lalu kirim lagi.", withInput = true)
                return@launch
            }

            // PENTING: cek ulang endpoint pairing saat kode dikirim. Port bisa berubah /
            // server pairing hanya hidup selama dialog pairing terbuka.
            notifyStatus("Memproses pairing...", "Memeriksa ulang port pairing...", withInput = false)
            val fresh = AdbMdnsDiscovery.discoverPairingEndpoint(this@AdbPairingService, 8000L)
            val port = fresh?.port ?: pairingPort
            val host = fresh?.host

            if (port <= 0) {
                notifyStatus(
                    "Port pairing tidak terdeteksi",
                    "Dialog \"Pair device with pairing code\" harus TETAP TERBUKA saat mengirim kode. " +
                        "Buka dialog pairing, tunggu notifikasi berubah, lalu kirim kode. " +
                        "Kalau tetap gagal, pakai cara manual di INS Terminal → ADB Nirkabel.",
                    withInput = false
                )
                return@launch
            }

            notifyStatus("Memproses pairing...", "Menghubungkan ke ${host ?: "auto"}:$port ...", withInput = false)

            val engine = AdbShellEngine.getInstance(applicationContext)
            val (ok, msg) = engine.pair(port, code, host)
            if (!ok) {
                notifyStatus(
                    "Pairing gagal",
                    "$msg\n\nPastikan dialog pairing MASIH TERBUKA (kalau ditutup, server pairing mati → ECONNREFUSED). " +
                        "Buka lagi dialog pairing (kode & port baru) lalu kirim kode baru.",
                    withInput = true
                )
                return@launch
            }

            val (autoOk, autoMsg) = engine.autoConnect(10_000L)
            if (autoOk) {
                notifyStatus("✅ ADB tersambung", "$autoMsg\nBuka INS Terminal untuk memakai tweak.", withInput = false)
                delay(4000)
                stopSelf()
                return@launch
            }

            val connectEndpoint = AdbMdnsDiscovery.discoverConnectEndpoint(applicationContext, 8000L)
            if (connectEndpoint != null && connectEndpoint.port > 0) {
                val (cOk, cMsg) = engine.connect(connectEndpoint.port, connectEndpoint.host)
                if (cOk) {
                    notifyStatus("✅ ADB tersambung", "$cMsg\nBuka INS Terminal untuk memakai tweak.", withInput = false)
                    delay(4000)
                    stopSelf()
                } else {
                    notifyStatus("Pairing berhasil, koneksi gagal", "$cMsg\nBuka INS Terminal → ADB Nirkabel → AUTO CONNECT.", withInput = false)
                }
            } else {
                notifyStatus("Pairing berhasil", "Buka INS Terminal → Tweaks → ADB Nirkabel → AUTO CONNECT.", withInput = false)
            }
        }
    }

    private fun notifyStatus(title: String, text: String, withInput: Boolean) {
        lastStatusTitle = title
        lastStatusText = text
        lastStatusHasInput = withInput
        try {
            getSystemService(NotificationManager::class.java)
                ?.notify(NOTIFICATION_ID, buildNotification(title, text, withInput))
        } catch (_: Exception) {
        }
    }

    private fun buildNotification(title: String, text: String, withInput: Boolean): Notification {
        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(com.example.R.drawable.ic_stat_bolt)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openApp)
            .setOngoing(true)
            .setOnlyAlertOnce(false)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)

        if (withInput) {
            val replyIntent = Intent(this, AdbPairingCodeReceiver::class.java).apply {
                action = ACTION_SUBMIT_CODE
            }
            val pi = PendingIntent.getBroadcast(
                this, 1, replyIntent,
                PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
            )
            val remoteInput = RemoteInput.Builder(KEY_CODE)
                .setLabel("Kode pairing 6 digit")
                .build()
            builder.addAction(
                NotificationCompat.Action.Builder(
                    android.R.drawable.ic_menu_send,
                    "KIRIM KODE",
                    pi
                ).addRemoteInput(remoteInput).build()
            )
        }

        return builder.build()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "ADB Pairing Assistant",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Membantu pairing ADB nirkabel tanpa PC (Shizuku-style)"
                setShowBadge(true)
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun startForegroundSafe(notification: Notification) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                } else {
                    0
                }
                startForeground(NOTIFICATION_ID, notification, type)
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        isRunning = false
        workJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }
}
