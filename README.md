# AOffice

AOffice adalah aplikasi produktivitas Android berbasis Kotlin dan Jetpack Compose. Fokusnya adalah membuka, membuat, dan mengedit dokumen umum secara offline dengan antarmuka ringkas untuk ponsel dan tata letak lebih luas untuk tablet.

## Identitas aplikasi
- Nama aplikasi: **AOffice**
- Application ID: `com.harmanibike.tataoffice`
- Bahasa: Kotlin
- UI: Jetpack Compose + Material 3
- Minimum Android: 8.0 (API 26)
- Compile / Target SDK: 35
- JDK: 17
- Gradle: 8.9

## Fitur yang tersedia

| Modul | Kemampuan saat ini |
|---|---|
| Word | Editor teks, format dasar tebal/miring/ukuran huruf, margin halaman, simpan TXT dan DOCX, pemulihan draf otomatis |
| Excel | Grid lembar kerja, beberapa sheet, rumus dasar, format sel, impor XLSX/CSV, ekspor XLSX/CSV, pemulihan draf |
| PowerPoint | Editor judul dan isi slide, tambah/duplikasi/hapus slide, pilihan tema, ekspor PPTX, pemulihan draf |
| PDF | Pembaca PDF offline berbasis Android `PdfRenderer`, navigasi halaman |
| EPUB | Membaca isi teks EPUB; belum mempertahankan layout, ilustrasi, dan catatan asli |
| File | Pemilih dokumen Android untuk membuka file dari penyimpanan perangkat |

**Catatan kompatibilitas:** AOffice belum dimaksudkan sebagai pengganti penuh Microsoft 365. Impor DOCX saat ini mengambil teks saja sehingga format Word kompleks tidak dipertahankan. Impor XLSX mendukung lembar kerja dan sejumlah format dasar, tetapi belum menjamin seluruh rumus, grafik, gambar, pivot, makro, atau format kompleks tetap utuh saat disimpan ulang. Fitur lanjutan, kolaborasi cloud, anotasi PDF, dan penyuntingan EPUB visual masih dalam pengembangan. Selalu simpan salinan file penting sebelum mengeditnya.

## Build APK melalui GitHub Actions

1. Buka tab **Actions** di repository.
2. Pilih workflow **AOffice Android Build**.
3. Jalankan workflow atau buka hasil build dari commit yang diinginkan.
4. Pastikan status build **Success**.
5. Pada bagian **Artifacts**, unduh `AOffice-debug`, lalu ekstrak ZIP untuk memperoleh APK.

Build debug terbaru yang tercatat untuk branch `feature/office-ribbon-polish`:
- Commit: `ba58016429ba1a44507d1839970f1c43720af650`
- Run: [GitHub Actions #190](https://github.com/harmanibike/AOffice/actions/runs/48083110814)
- Artefak: `AOffice-debug` (sekitar 9,4 MB; tersedia hingga 22 Desember 2026).

APK debug bukan APK rilis bertanda tangan untuk distribusi publik. Konfigurasi signing release perlu dilakukan secara terpisah menggunakan secrets GitHub Actions.

## Build lokal

Gunakan JDK 17 dan Gradle 8.9:

```bash
gradle assembleDebug
```

APK debug lokal akan dibuat di `app/build/outputs/apk/debug/`.
