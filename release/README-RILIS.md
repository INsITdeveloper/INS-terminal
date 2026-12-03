# INS Terminal v1.12 — catatan rilis

- APK: `INS-terminal-v1.12.apk` (25.4 MB, arm64-v8a + armeabi-v7a)
- versionCode 12 / versionName 1.12, minSdk 24, targetSdk 36
- Ditandatangani v1 + v2 + v3 (apksigner: "Verifies")
- SHA-256: `15238e8b5338bc50d64c18eb0db66ebf9f9b60d84928907c55fdf8b38607e1d4`
- Release: https://github.com/INsITdeveloper/INS-terminal/releases/tag/v1.12

## Signing berikutnya

Keystore rilis (PKCS12, alias `upload`) diarsipkan di dua tempat:
1. Secret GitHub `KEYSTORE_BASE64` / `KEYSTORE_PASSWORD` / `KEY_ALIAS` / `KEY_PASSWORD`
2. Arsip lokal pemilik repo (jangan commit ke git)

Password & sidik jari sertifikat: lihat `keystore-info.txt` di workspace (tidak di-commit).

**Catatan penting:** GitHub Actions untuk akun ini sedang dinonaktifkan
("Actions has been disabled for this user"), jadi release berikutnya dibangun
lokal dengan `gradle :app:assembleRelease` + `apksigner` (lihat README).

## Update-install

APK v1.12 memakai sertifikat baru (bukan CERT rilis v1.11). Android akan menolak
update di atas v1.11; uninstall v1.11 dulu. Mulai v1.12, update berikutnya bisa
langsung menimpa karena keystore sudah permanen.
