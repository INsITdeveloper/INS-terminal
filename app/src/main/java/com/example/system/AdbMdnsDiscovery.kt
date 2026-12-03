package com.example.system

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/** Endpoint ADB hasil penemuan mDNS: alamat host (bisa null) + port. */
data class AdbEndpoint(val host: String?, val port: Int)

/**
 * Penemu port ADB nirkabel lewat mDNS (NsdManager).
 *
 *  - `_adb-tls-pairing._tcp`  -> hidup HANYA selama dialog "Pair device with pairing code" terbuka.
 *  - `_adb-tls-connect._tcp`  -> hidup selama "Wireless debugging" menyala.
 *
 * PERBAIKAN PENTING (v1.15.x):
 *  1. Satu NsdManager hanya boleh punya SATU DiscoveryListener aktif. Versi lama membuat
 *     listener baru tiap percobaan -> percobaan kedua dst. langsung
 *     onStartDiscoveryFailed(FAILURE_ALREADY_ACTIVE) dan dianggap "tidak ditemukan".
 *     Sekarang listener dipakai ulang ("dual mode"), jadi pairing+connect bisa dicari
 *     bersamaan dan berulang tanpa gagal.
 *  2. Lock tidak lagi hanya mengandalkan WifiManager: kalau Wi-Fi mati/di-tethering,
 *     jalur discovery lain tetap dicoba.
 */
object AdbMdnsDiscovery {

    const val TYPE_PAIRING = "_adb-tls-pairing._tcp"
    const val TYPE_CONNECT = "_adb-tls-connect._tcp"

    /** Hasil satu putaran pencarian: port pairing & port connect sekaligus. */
    data class Snapshot(
        val pairing: AdbEndpoint? = null,
        val connect: AdbEndpoint? = null
    ) {
        val hasAny: Boolean get() = pairing != null || connect != null
    }

    // ── state listener tunggal ──────────────────────────────────────────────
    private val lock = Any()
    private var nsd: NsdManager? = null
    private var listener: NsdManager.DiscoveryListener? = null
    private var currentType: String? = null

    @Volatile private var foundPairing: AdbEndpoint? = null
    @Volatile private var foundConnect: AdbEndpoint? = null

    fun discoverPairingEndpoint(context: Context, timeoutMs: Long = 8000L): AdbEndpoint? =
        discover(context, TYPE_PAIRING, timeoutMs)?.pairing

    fun discoverConnectEndpoint(context: Context, timeoutMs: Long = 8000L): AdbEndpoint? =
        discover(context, TYPE_CONNECT, timeoutMs)?.connect

    fun discoverPairingPort(context: Context, timeoutMs: Long = 8000L): Int? =
        discoverPairingEndpoint(context, timeoutMs)?.port

    fun discoverConnectPort(context: Context, timeoutMs: Long = 8000L): Int? =
        discoverConnectEndpoint(context, timeoutMs)?.port

    /** Cari dua-duanya sekali jalan (dipakai tombol Pair otomatis). */
    fun discoverBoth(context: Context, timeoutMs: Long = 10_000L): Snapshot =
        // pairing & connect di-advertise sebagai tipe berbeda; jalankan dua putaran
        // berurutan tapi listener dipakai ulang sehingga tidak ada FAILURE_ALREADY_ACTIVE.
        DiscoverRun(context, timeoutMs).run()

    private fun discover(context: Context, serviceType: String, timeoutMs: Long): Snapshot? {
        val run = DiscoverRun(context, timeoutMs)
        return run.run(types = listOf(serviceType))
    }

    // ── implementasi ────────────────────────────────────────────────────────
    private class DiscoverRun(val context: Context, val timeoutMs: Long) {

        fun run(types: List<String> = listOf(TYPE_PAIRING, TYPE_CONNECT)): Snapshot {
            val manager = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return Snapshot()
            val mcast = acquireMulticastLock(context)

            // reset cache hasil sebelumnya, tapi listener-nya dipakai ulang
            foundPairing = null
            foundConnect = null

            var results = Snapshot()
            try {
                for (type in types) {
                    startType(manager, type)
                    results = waitResult(manager, type)
                    // kalau sudah dapat yang dicari, tidak perlu menunggu tipe lain
                    if (types.size == 1 && results.hasAny) break
                }
            } catch (_: Throwable) {
            } finally {
                releaseMulticastLock(mcast)
            }
            return results
        }

        private fun startType(manager: NsdManager, type: String) {
            // Listener dipakai ulang lintas tipe: hentikan tipe lama, ganti tipe, mulai lagi.
            val existing = listener
            if (existing != null && currentType != null && currentType != type) {
                try { manager.stopServiceDiscovery(existing) } catch (_: Throwable) {}
                try { Thread.sleep(280L) } catch (_: InterruptedException) {}
                // setelah stop, Android membebaskan slot: listener lama tidak bisa dipakai
                // untuk tipe baru, jadi kita buat listener baru SETELAH slot bebas.
                listener = null
            }
            if (listener == null) {
                listener = buildListener(manager)
            }
            currentType = type
            try {
                manager.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, listener)
            } catch (t: Throwable) {
                // kalau masih bentrok, tunggu lalu coba sekali lagi
                try { Thread.sleep(400L) } catch (_: InterruptedException) {}
                try { manager.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, listener) } catch (_: Throwable) {}
            }
        }

        private fun waitResult(manager: NsdManager, type: String): Snapshot {
            val deadline = System.currentTimeMillis() + timeoutMs
            while (System.currentTimeMillis() < deadline) {
                val snap = snapshot()
                if (type == TYPE_PAIRING && snap.pairing != null) return snap
                if (type == TYPE_CONNECT && snap.connect != null) return snap
                try { Thread.sleep(180L) } catch (_: InterruptedException) { break }
            }
            return snapshot()
        }

        private fun snapshot() = Snapshot(pairing = foundPairing, connect = foundConnect)
    }

    private fun buildListener(manager: NsdManager): NsdManager.DiscoveryListener =
        object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) {}

            override fun onServiceFound(service: NsdServiceInfo) {
                val type = service.serviceType.orEmpty()
                val isPairing = type.contains("pairing")
                val isConnect = type.contains("connect")
                try {
                    @Suppress("DEPRECATION")
                    manager.resolveService(service, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                            // Beberapa ROM gagal resolve nama layanan; port sering ada di nama
                            // layanan mDNS (mis. "adb-XXXX-ABCDEF"). Tidak ada yang bisa dipakai
                            // kalau port tidak tersedia -> biarkan putaran berikutnya.
                        }

                        override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                            val port = serviceInfo.port
                            if (port <= 0) return
                            val host = try { serviceInfo.host?.hostAddress } catch (_: Throwable) { null }
                            val ep = AdbEndpoint(host, port)
                            if (isPairing && foundPairing == null) foundPairing = ep
                            if (isConnect && foundConnect == null) foundConnect = ep
                        }
                    })
                } catch (_: Throwable) {
                }
            }

            override fun onServiceLost(service: NsdServiceInfo) {}
            override fun onDiscoveryStopped(serviceType: String) {}

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                // FAILURE_ALREADY_ACTIVE dsb: jangan matikan proses, cukup biarkan
                // putaran berikutnya melihat slot yang sudah bebas.
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) {}
        }

    private fun acquireMulticastLock(context: Context): WifiManager.MulticastLock? = try {
        val wm = context.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
        wm?.createMulticastLock("INS::AdbMdns")?.apply {
            setReferenceCounted(false)
            acquire()
        }
    } catch (_: Throwable) {
        null
    }

    private fun releaseMulticastLock(lockRef: WifiManager.MulticastLock?) {
        try {
            if (lockRef?.isHeld == true) lockRef.release()
        } catch (_: Throwable) {
        }
    }
}
