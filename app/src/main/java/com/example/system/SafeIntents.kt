package com.example.system

import android.content.Context
import android.content.Intent
import android.util.Log

/**
 * Semua startActivity dari ViewModel/engine harus lewat sini.
 *
 * Sebelumnya banyak intent "opsional" (startAutoStartSettings, radio info,
 * developer options, dsb.) yang tidak ada di sebagian OEM. Exception yang
 * lolos dari coroutine di viewModelScope membuat proses MATI (force close),
 * bukan cuma menampilkan pesan gagal.
 */
object SafeIntents {

    private const val TAG = "SafeIntents"

    fun launch(context: Context, intent: Intent): Boolean {
        return try {
            if (context !is android.app.Activity) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        } catch (t: Throwable) {
            Log.w(TAG, "Gagal membuka intent ${intent.action ?: intent.component}", t)
            false
        }
    }

    fun launchAny(context: Context, intents: List<Intent>): Boolean {
        for (i in intents) if (launch(context, i)) return true
        return false
    }

    /**
     * Android 11+: dialog "Allow access to manage all files" bisa dibuka LANGSUNG
     * dari dalam aplikasi (bukan melempar user ke daftar Setelan).
     */
    fun requestAllFilesAccess(activity: android.app.Activity, requestCode: Int = 3001): Boolean {
        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.R) return false
        if (android.os.Environment.isExternalStorageManager()) return true
        return try {
            val intent = Intent(
                android.provider.Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                android.net.Uri.parse("package:" + activity.packageName)
            )
            activity.startActivityForResult(intent, requestCode)
            true
        } catch (t: Throwable) {
            Log.w(TAG, "Dialog all files access tidak tersedia", t)
            false
        }
    }

    /** Minta izin runtime tanpa crash kalau Activity sudah tidak ada / state salah. */
    fun requestPermissions(activity: android.app.Activity, permissions: Array<String>, requestCode: Int): Boolean {
        return try {
            activity.requestPermissions(permissions, requestCode)
            true
        } catch (t: Throwable) {
            Log.w(TAG, "requestPermissions gagal", t)
            false
        }
    }
}
