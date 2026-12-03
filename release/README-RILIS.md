# INS Terminal v1.13 — catatan rilis

- APK: `INS-terminal-v1.13.apk` (25,5 MB, arm64-v8a + armeabi-v7a)
- versionCode 13 / versionName 1.13, minSdk 24, targetSdk 36
- Ditandatangani v1 + v2 + v3 → `apksigner verify --min-sdk-version 21` = Verifies
- SHA-256: `b8a958f8b0a89eb0c60e2f9a25ea45bf4f60aaa56368b80584172a37b9523884`
- Release: https://github.com/INsITdeveloper/INS-terminal/releases/tag/v1.13

## Desain v1.13

| Token | Nilai |
|---|---|
| Latar | `#1B1B1B` |
| Permukaan kartu | `#232323` |
| Garis | `#2E2E2E` |
| Teks utama | `#F1F1F1` |
| Teks sekunder | `#9A9A9A` |
| Aksen tunggal (hijau kebiruan) | `#7FE0B2` |
| Font UI | Lexend (bundled) |
| Font angka/terminal | JetBrains Mono (bundled) |

Larangan gaya yang diterapkan: tanpa gradien neon, tanpa border ganda, tanpa chip
"HYPERBOOST/OEM DEFAULT", tanpa angka telemetri palsu.

## Signing

Keystore rilis (PKCS12, alias `upload`) diarsipkan di:
1. Secret GitHub `KEYSTORE_BASE64` / `KEYSTORE_PASSWORD` / `KEY_ALIAS` / `KEY_PASSWORD`
2. `/home/user/keystore.jks` + `/home/user/backup/` (workspace, TIDAK di-commit)

Sertifikat v1.13 berbeda dari v1.11/v1.12 → uninstall dulu versi lama.

GitHub Actions untuk akun ini masih dinonaktifkan, jadi build dilakukan lokal
(Gradle 9.3.1 + AGP 9.1.1 + build-tools 36.0.0).
