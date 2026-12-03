# INS Terminal — catatan rilis

## v1.15 (terbaru) — perbaikan bug
- APK: `INS-terminal-v1.15.apk` (25,58 MB), versionCode 15
- SHA-256: `1d31a8541f0d3532780adedde420d3b2f03ecdd148f7a9d2e8c3c3bad81fd4d3`
- Sertifikat SHA-256: `d4d405a6a9d1d802de9f1b621cb49b2fb8564b043eb96db9c7c60429eddd172e`
- https://github.com/INsITdeveloper/INS-terminal/releases/tag/v1.15

### Yang diperbaiki
1. **Force close** — semua `startActivity` lewat `SafeIntents`; `init` ViewModel dibungkus
   per-langkah; auto-apply script tweak saat app dibuka dihapus (penyebab FC utama).
2. **Izin 1 klik** — dialog Android asli (notifikasi + media) + dialog "akses semua file",
   bukan dilempar ke daftar Setelan.
3. **ADB auto muncul** — tab Tweaks dibuka → alur pairing langsung ditawarkan (sekali/sesi).
4. **Output jujur** — banner tidak lagi klaim "Octa-Core 3.36 GHz / INS-ZSH / Node v20".

## Kunci tanda tangan (PENTING)

Satu kunci dipakai untuk semua rilis mulai v1.13:

| Item | Nilai |
|---|---|
| File | `/home/user/keystore.jks` (+ `backup/keystore.jks`, `backup/keystore.b64`) |
| Secret GitHub | `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` |
| Alias | `upload` |
| Sertifikat SHA-256 | `d4d405a6a9d1d802de9f1b621cb49b2fb8564b043eb96db9c7c60429eddd172e` |
| Masa berlaku | s/d 2056 |

**v1.13 → v1.15 bisa langsung update tanpa uninstall** (cert sama, sudah diverifikasi
`apksigner`). Pengguna v1.12 ke bawah harus uninstall sekali karena kunci v1.12 hilang.

## Token desain

| Token | Nilai |
|---|---|
| Latar | `#1B1B1B` |
| Kartu | `#232323` |
| Garis | `#2E2E2E` |
| Teks | `#F1F1F1` / `#9A9A9A` |
| Aksen (hijau kebiruan) | `#7FE0B2` |
| Font | Lexend (UI) + JetBrains Mono (angka) |
