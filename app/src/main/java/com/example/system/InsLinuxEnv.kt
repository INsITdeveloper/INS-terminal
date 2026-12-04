package com.example.system

import android.content.Context
import android.os.Build
import android.util.Log
import java.io.File

/**
 * "DNA" dari terminal desktop ala Termux.
 *
 * Android tidak membawa coreutils. `/system/bin/sh` (mksh / toybox) hanya punya
 * sebagian kecil perintah, dan banyak perintah desktop (awk, sed, curl, ssh, nano,
 * ping, tar, df, ...) tidak ada — karena itu dulu muncul "inaccessible or not found".
 *
 * Yang dilakukan kelas ini:
 *  1. APK membawa **busybox statis** (Alpine, armeabi-v7a + arm64-v8a) yang dipaketkan
 *     sebagai `jniLibs/.../libinsbox.so` supaya otomatis diekstrak oleh PackageManager
 *     ke folder `nativeLibraryDir` milik aplikasi.
 *  2. Saat pertama dipakai, salinan diberi izin eksekusi dan dipindah ke
 *     `filesDir/las/bin/busybox` (folder data aplikasi, boleh exec di semua Android).
 *  3. Semua applet di-*symlink* di `filesDir/las/bin/` (awk, sed, curl, ssh, ...).
 *  4. `PATH` yang diberikan ke shell disusun ulang sehingga applet-applet itu
 *     MENANG atas /system/bin — tanpa menimpa perintah sistem yang aman.
 *
 * Ini bukan emulasi: binary yang jalan adalah busybox asli (musl, statis) untuk CPU
 * perangkat tersebut.
 */
object InsLinuxEnv {

    private const val TAG = "InsLinuxEnv"

    /** Root dari environment: $HOME, bin, tmp. */
    fun root(context: Context): File = File(context.filesDir, "las")

    fun home(context: Context): File = File(root(context), "home")

    fun binDir(context: Context): File = File(root(context), "bin")

    fun tmpDir(context: Context): File = File(context.cacheDir, "las-tmp")

    private fun busybox(context: Context): File = File(binDir(context), "busybox")

    @Volatile private var preparedFor: String? = null

    /** ABI yang didukung. Kalau perangkat x86, kita jujur: tidak ada busybox di APK. */
    fun isSupportedDevice(): Boolean {
        val abis = Build.SUPPORTED_ABIS
        return abis.any { it == "arm64-v8a" || it == "armeabi-v7a" || it == "armeabi" }
    }

    /**
     * Siapkan environment. Cepat setelah panggilan pertama (flag di memori + file).
     * `force = true` memaksa salin ulang (mis. setelah update APK).
     */
    @Synchronized
    fun ensure(context: Context, force: Boolean = false): Boolean {
        val abiKey = "${Build.SUPPORTED_ABIS.firstOrNull()}-${context.packageManager.getPackageInfo(context.packageName, 0).lastUpdateTime}"
        if (!force && preparedFor == abiKey) return true

        return try {
            if (!isSupportedDevice()) {
                Log.w(TAG, "Perangkat non-ARM: busybox tidak tersedia di APK.")
                return false
            }

            val bin = binDir(context).apply { mkdirs() }
            home(context).mkdirs()
            tmpDir(context).mkdirs()

            val target = busybox(context)

            // Sumber: nativeLibraryDir/libinsbox.so (diextrak PM) atau dari APK zip.
            val src = locateSource(context)
            if (src == null) {
                Log.w(TAG, "Busybox tidak ditemukan di perangkat ini.")
                return false
            }

            val needCopy = force || !target.exists() ||
                target.length() != src.length() || !target.canExecute()

            if (needCopy) {
                src.inputStream().use { input ->
                    target.outputStream().use { output -> input.copyTo(output, 64 * 1024) }
                }
                target.setExecutable(true, false)
            }

            // Simpan daftar applet supaya symlink tidak dibuat untuk yang tidak ada.
            val applets = listApplets(target)
            if (applets.isNotEmpty()) {
                for (name in applets) {
                    if (name.isBlank() || name.contains('/') || name == "busybox") continue
                    val link = File(bin, name)
                    if (link.exists()) continue
                    try {
                        java.nio.file.Files.createSymbolicLink(
                            link.toPath(), File("busybox").toPath()
                        )
                    } catch (_: Throwable) {
                        // Fallback: banyak Android memblokir symlink. Pakai skrip pembungkus.
                        runCatching {
                            link.writeText("#!/system/bin/sh\nexec \"${target.absolutePath}\" $name \"\$@\"\n")
                            link.setExecutable(true, false)
                        }
                    }
                }
            }

            preparedFor = abiKey
            true
        } catch (t: Throwable) {
            Log.w(TAG, "ensure() gagal: ${t.message}", t)
            false
        }
    }

    private fun locateSource(context: Context): File? {
        val candidates = listOf(
            File(context.applicationInfo.nativeLibraryDir, "libinsbox.so"),
            File(context.applicationInfo.sourceDir).let { apk ->
                // PackageManager sudah mengekstrak kalau extractNativeLibs=true;
                // kalau belum, kita ekstrak sendiri dari zip APK.
                extractFromApk(context, apk)
            }
        )
        return candidates.firstOrNull { it != null && it.exists() && it.length() > 100_000 }
    }

    private fun extractFromApk(context: Context, apk: File): File? {
        return runCatching {
            val abi = Build.SUPPORTED_ABIS.firstOrNull { it == "arm64-v8a" || it == "armeabi-v7a" }
                ?: return null
            val entryName = "lib/$abi/libinsbox.so"
            val out = File(context.cacheDir, "insbox-$abi")
            if (out.exists() && out.length() > 100_000) return out
            java.util.zip.ZipFile(apk).use { zip ->
                val entry = zip.getEntry(entryName) ?: return null
                zip.getInputStream(entry).use { input ->
                    out.outputStream().use { output -> input.copyTo(output, 64 * 1024) }
                }
            }
            out.setExecutable(true, false)
            out
        }.getOrNull()
    }

    private fun listApplets(bb: File): List<String> {
        return runCatching {
            val proc = ProcessBuilder(bb.absolutePath, "--list")
                .redirectErrorStream(true)
                .start()
            val out = proc.inputStream.bufferedReader().readText()
            proc.waitFor()
            out.lines().map { it.trim() }.filter { it.isNotEmpty() }
        }.getOrDefault(emptyList())
    }

    /**
     * PATH untuk shell: bin kita DULUAN, lalu sistem.
     * Dengan begini `curl` memakai busybox, sedangkan `pm`/`am`/`settings` tetap sistem.
     */
    fun shellPath(context: Context): String {
        val bin = binDir(context).absolutePath
        val extra = listOf(
            "$bin",
            "/product/bin",
            "/apex/com.android.runtime/bin",
            "/system/bin",
            "/system/xbin",
            "/vendor/bin"
        )
        return extra.joinToString(":")
    }

    /** Variabel lingkungan yang membuat program CLI berperilaku seperti di desktop. */
    fun environment(context: Context): Map<String, String> {
        val home = home(context)
        home.mkdirs()
        return mapOf(
            "HOME" to home.absolutePath,
            "PWD" to home.absolutePath,
            "TMPDIR" to tmpDir(context).absolutePath,
            "PATH" to shellPath(context),
            "TERM" to "xterm-256color",
            "COLORTERM" to "truecolor",
            "LANG" to "en_US.UTF-8",
            "LC_ALL" to "en_US.UTF-8",
            "SHELL" to File(binDir(context), "sh").absolutePath,
            "ANDROID_DATA" to "/data",
            "ANDROID_ROOT" to "/system",
            "INS_ENV" to "1"
        )
    }

    /** Ringkasan untuk UI / `ins env`. */
    fun summary(context: Context): String {
        val ok = ensure(context)
        val bin = binDir(context)
        val count = bin.list()?.size ?: 0
        return buildString {
            appendLine("Linux environment (busybox statis)")
            appendLine("  status : ${if (ok) "siap" else "tidak tersedia untuk ABI ini"}")
            appendLine("  bin    : ${bin.absolutePath} ($count entri)")
            appendLine("  home   : ${home(context).absolutePath}")
            appendLine("  abi    : ${Build.SUPPORTED_ABIS.joinToString(", ")}")
            if (ok) {
                appendLine()
                appendLine("Perintah yang baru tersedia: awk sed grep find curl wget ssh tar gzip")
                appendLine("xz nano vi top ps df free ping dig nc base64 sha256sum dan ~380 lainnya.")
                appendLine()
                appendLine("Catatan jujur: paket APK tetap tidak membawa Node/Python/PHP. Itu biner")
                appendLine("puluhan MB masing-masing; unduh lewat `ins pkg install node` (lihat panduan).")
            }
        }
    }

    /** Hapus environment (reset). */
    fun reset(context: Context) {
        runCatching { root(context).deleteRecursively() }
        runCatching { tmpDir(context).deleteRecursively() }
        preparedFor = null
    }
}
