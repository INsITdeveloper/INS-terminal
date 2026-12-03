# INS Terminal — catatan rilis

## v1.13 (build perbaikan, menggantikan v1.15)

- APK: `INS-terminal-v1.13.apk` (25,58 MB), versionCode 13
- SHA-256: `d6baf55527c42500085fbe56c26d18605360852c8bc2faa4ee8154f6c9b1b338`
- Sertifikat: `d4d405a6a9d1d802de9f1b621cb49b2fb8564b043eb96db9c7c60429eddd172e`
- https://github.com/INsITdeveloper/INS-terminal/releases/tag/v1.13

Rilis v1.15 dihapus dari GitHub; nomor versi dikembalikan ke 1.13 sesuai permintaan.

### Bug yang diperbaiki di build ini
1. **FC saat tombol "Lanjut" di onboarding** — launcher izin ganda (Composable + Activity)
   memicu `LifecycleOwner … RESUMED` → proses mati. Sekarang launcher hanya di MainActivity,
   pager punya fallback `scrollToPage`.
2. **Pairing otomatis tidak mendeteksi port** — `NsdManager` hanya mengizinkan satu discovery;
   listener lama dibuat ulang terus sehingga percobaan kedua dst. gagal
   (`FAILURE_ALREADY_ACTIVE`). Sekarang listener dipakai ulang + `discoverBoth()`.
3. **Service pairing menyerah setelah 180 detik** — sekarang memantau sampai 10 menit,
   sehingga dialog pairing bisa dibuka kapan pun.
4. **Notifikasi kode pairing tidak muncul** bila izin notifikasi belum diberikan — status
   diberitahukan di layar + form port/kode otomatis terbuka.
5. **Auto-connect jika sudah pernah dipasangkan** — tidak perlu kode lagi.

## Kunci tanda tangan (PENTING)

| Item | Nilai |
|---|---|
| File | `/home/user/keystore.jks` (+ `backup/keystore.jks`, `backup/keystore.b64`) |
| Secret GitHub | `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD` |
| Alias | `upload` |
| Sertifikat SHA-256 | `d4d405a6a9d1d802de9f1b621cb49b2fb8564b043eb96db9c7c60429eddd172e` |
| Berlaku | s/d 2056 |

Semua rilis mulai v1.13 memakai kunci ini → update langsung tanpa uninstall.

## Token desain

Latar `#1B1B1B` · Kartu `#232323` · Garis `#2E2E2E` · Teks `#F1F1F1`/`#9A9A9A` ·
Aksen hijau kebiruan `#7FE0B2` · Font Lexend + JetBrains Mono.
