package com.example.system

import android.content.Context
import android.util.Log
import app.cash.quickjs.QuickJs
import java.io.File

/**
 * Penjalan JavaScript NYATA untuk perintah `node` / `nodejs` / `js`.
 *
 * Kenapa ini ada:
 *  - Android TIDAK punya binary `node`. Shell sistem akan menjawab
 *    `/system/bin/sh: node: inaccessible or not found` (exit 127).
 *  - Versi lama aplikasi hanya "menebak" output console.log tanpa menjalankan apa pun.
 *    Itu menyesatkan, jadi dibuang.
 *
 * Yang dipakai sekarang: **QuickJS** — interpreter JavaScript asli (ES2020) yang
 * tertanam di APK. Script benar-benar dijalankan. Yang TIDAK tersedia adalah API
 * Node.js (require/fs/http/npm) maupun Web API (fetch/XMLHttpRequest), karena itu
 * bagian dari runtime Node/browser, bukan bahasa JavaScript. Semua akses file
 * disediakan lewat `ins.*` (lihat di bawah) dan hasilnya dilaporkan apa adanya.
 */
class QuickJsNodeRunner(private val context: Context) {

    data class Result(
        val ok: Boolean,
        val output: String,
        val exitCode: Int,
        val usedQuickJs: Boolean
    )

    companion object {
        private const val TAG = "QuickJsNode"
        private const val MAX_OUTPUT_CHARS = 60_000

        /** Cari binary node nyata di perangkat (Termux pertama). */
        fun findSystemNode(): String? {
            val candidates = listOf(
                "/data/data/com.termux/files/usr/bin/node",
                "/data/local/tmp/node",
                "/data/ins/bin/node",
                "/system/bin/node",
                "/system/xbin/node"
            )
            return candidates.firstOrNull { File(it).canExecute() || File(it).exists() }
        }
    }

    /**
     * Jalankan file .js. `args` diteruskan ke global `process.argv` & `argv`.
     */
    fun runFile(scriptFile: File, args: List<String> = emptyList()): Result {
        val source = runCatching { scriptFile.readText() }.getOrNull()
            ?: return Result(false, "node: tidak bisa membaca ${scriptFile.name}", 1, false)
        return runSource(
            source = source,
            fileName = scriptFile.name,
            scriptDir = scriptFile.parentFile?.absolutePath ?: context.filesDir.absolutePath,
            args = args
        )
    }

    fun runSource(
        source: String,
        fileName: String = "eval.js",
        scriptDir: String = context.filesDir.absolutePath,
        args: List<String> = emptyList()
    ): Result {
        var js: QuickJs? = null
        val out = StringBuilder()
        val err = StringBuilder()

        fun emit(s: String) { appendLimited(out, s, MAX_OUTPUT_CHARS) }

        return try {
            js = QuickJs.create()

            // ── Semua nilai ditempel langsung sebagai literal JS ──
            val argsJson = args.joinToString(",") { org.json.JSONObject.quote(it) }
            val bootstrap = "var __insFileName = ${org.json.JSONObject.quote(fileName)};" +
                "var __insDir = ${org.json.JSONObject.quote(scriptDir)};" +
                "var __insArgs = [$argsJson];" +
                "var __insSdk = ${android.os.Build.VERSION.SDK_INT};" +
                "var __insModel = ${org.json.JSONObject.quote("${android.os.Build.MANUFACTURER} ${android.os.Build.MODEL}")};"
            js.evaluate(bootstrap)
            js.evaluate(prelude)

            // File & sistem: nyata, lewat objek Kotlin yang diekspos ke JS.
            js.set("__fsHost", FsHost::class.java, FsHost())
            js.evaluate(fsBridgePrelude)

            val value = js.evaluate(source)
            val printed = js.evaluate("__insFlush()") as? String ?: ""
            if (printed.isNotEmpty()) emit(printed)
            if (value != null && value.toString() != "undefined") {
                emit(value.toString())
            }

            Result(true, out.toString().trimEnd(), 0, true)
        } catch (t: Throwable) {
            val message = t.message ?: t.javaClass.simpleName
            err.append(message)
            Result(
                ok = false,
                output = buildString {
                    if (out.isNotEmpty()) append(out).append('\n')
                    append("node: ").append(message)
                }.trimEnd(),
                exitCode = 1,
                usedQuickJs = true
            )
        } finally {
            runCatching { js?.close() }
        }
    }

    /** `ins.*` dipanggil dari JS. Semua operasi file di sini nyata. */
    inner class FsHost {

        fun readFile(path: String): String =
            runCatching { File(resolve(path)).readText() }.getOrElse { "ERROR: ${it.message}" }

        fun writeFile(path: String, content: String): Boolean =
            runCatching {
                val f = File(resolve(path))
                f.parentFile?.mkdirs()
                f.writeText(content)
                true
            }.getOrDefault(false)

        fun exists(path: String): Boolean = runCatching { File(resolve(path)).exists() }.getOrDefault(false)

        fun list(path: String): String =
            runCatching {
                File(resolve(path)).list()?.joinToString("\n") ?: ""
            }.getOrDefault("")

        fun remove(path: String): Boolean = runCatching { File(resolve(path)).delete() }.getOrDefault(false)

        fun home(): String = context.filesDir.absolutePath

        fun sdcard(): String = "/storage/emulated/0"

        /** Hanya HTTP GET sederhana: cukup untuk ambil teks/JSON. */
        fun httpGet(url: String): String = runCatching {
            val conn = java.net.URL(url).openConnection() as java.net.HttpURLConnection
            conn.connectTimeout = 8000
            conn.readTimeout = 8000
            conn.requestMethod = "GET"
            conn.setRequestProperty("User-Agent", "INS-Terminal/1.13")
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            conn.disconnect()
            body
        }.getOrElse { "ERROR: ${it.message}" }

        fun log(msg: String) { Log.d(TAG, msg) }

        private fun resolve(path: String): String {
            val p = path.trim()
            return when {
                p.startsWith("/") -> p
                p.startsWith("~") -> p.replaceFirst("~", context.filesDir.absolutePath)
                else -> File(context.filesDir, p).absolutePath
            }
        }
    }

    private fun appendLimited(sb: StringBuilder, s: String, limit: Int) {
        if (sb.length + s.length + 1 > limit) {
            sb.append(s.take((limit - sb.length).coerceAtLeast(0)))
            sb.append("\n[... output dipotong di $limit karakter ...]")
        } else {
            sb.append(s).append('\n')
        }
    }

    private val prelude = """
        (function () {
          var __buf = [];
          function fmt(v) {
            try {
              if (v === undefined) return 'undefined';
              if (v === null) return 'null';
              if (typeof v === 'string') return v;
              if (typeof v === 'number' || typeof v === 'boolean') return String(v);
              if (v instanceof Error) return (v.stack || (v.name + ': ' + v.message));
              return JSON.stringify(v, null, 2);
            } catch (e) { return String(v); }
          }
          function push(args) {
            var parts = [];
            for (var i = 0; i < args.length; i++) parts.push(fmt(args[i]));
            __buf.push(parts.join(' '));
          }
          var __insConsole = {
            log: function () { push(arguments); },
            info: function () { push(arguments); },
            debug: function () { push(arguments); },
            warn: function () { var a = Array.prototype.slice.call(arguments); a.unshift('[warn]'); push(a); },
            error: function () { var a = Array.prototype.slice.call(arguments); a.unshift('[error]'); push(a); },
            table: function (v) { push([v]); }
          };
          var __insProcess = {
            argv: ['node', __insFileName].concat(__insArgs || []),
            platform: 'android',
            arch: 'arm64',
            version: 'ins-quickjs',
            versions: { quickjs: '2021-03-27', node: undefined },
            env: { HOME: __insDir, TMPDIR: __insDir, PWD: __insDir },
            cwd: function () { return __insDir; },
            exit: function (code) { throw new Error('process.exit(' + (code || 0) + ')'); },
            nextTick: function (fn) { fn(); }
          };
          var __insRequire = function (name) {
            throw new Error(
              "require('" + name + "') tidak tersedia: ini interpreter JavaScript (QuickJS), bukan Node.js. " +
              "Modul npm butuh runtime Node asli. Pakai ins.readFile()/ins.httpGet() atau jalankan node dari Termux."
            );
          };
          globalThis.__insFlush = function () { return __buf.join('\n'); };
          globalThis.global = globalThis;
          globalThis.__insConsole = __insConsole;
          globalThis.__insProcess = __insProcess;
          globalThis.__insRequire = __insRequire;
          return 'ok';
        })();
    """.trimIndent()

    private val fsBridgePrelude = """
        var ins = {
          readFile: function (p) { return __fsHost.readFile(String(p)); },
          writeFile: function (p, c) { return __fsHost.writeFile(String(p), String(c)); },
          exists: function (p) { return __fsHost.exists(String(p)); },
          list: function (p) { var s = __fsHost.list(String(p)); return s.length ? s.split('\n') : []; },
          remove: function (p) { return __fsHost.remove(String(p)); },
          httpGet: function (u) { return __fsHost.httpGet(String(u)); },
          log: function (m) { __fsHost.log(String(m)); },
          args: __insArgs,
          fileName: __insFileName,
          dir: __insDir,
          sdcard: __fsHost.sdcard(),
          home: __fsHost.home()
        };
    """.trimIndent()
}
