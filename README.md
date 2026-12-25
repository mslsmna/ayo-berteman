# Ayo Berteman

Aplikasi Android, latihan 8 minggu buat anak SD kelas awal untuk ngobrol dan berteman. Ditulis dengan Kotlin dan Jetpack Compose, tanpa WebView. Semua cerita, gambar, dan suara ada di dalam aplikasi, jadi bisa dipakai tanpa internet.

## Cara pembaruannya bekerja

1. Kode di cabang `main` berubah.
2. GitHub Actions membangun APK, menandatanganinya, dan menaruhnya di rilis `ayo-berteman` bersama `versi.json`.
3. Aplikasi mencari versi baru tiap dibuka dan tiap 6 jam, mengunduhnya, mencocokkan sha256, lalu memasangnya waktu tidak sedang dipakai.

Di Android 12 ke atas pemasangannya tanpa pertanyaan, setelah izin "Pasang aplikasi tidak dikenal" diberikan sekali untuk Ayo Berteman. Di Android 8 sampai 11, Android selalu meminta persetujuan. Repo harus publik supaya aplikasi bisa mengunduh versi barunya.

## Pemasangan pertama

1. Buat secret bernama `KUNCI` di Settings > Secrets and variables > Actions. Isinya teks dari `kunci-ayo-berteman.txt`.
2. Jalankan workflow "Bangun dan rilis", atau ubah apa saja di `main`.
3. Di tablet, buka https://github.com/mslsmna/ayo-berteman/releases/download/ayo-berteman/ayo-berteman.apk, lalu pasang.
4. Di aplikasi, tahan tombol Orang tua, buka "Pembaruan aplikasi", dan ketuk "Izinkan pembaruan otomatis".

Simpan `kunci-ayo-berteman.txt` baik-baik dan jangan dibagikan. Kalau hilang, aplikasi yang sudah terpasang tidak bisa diperbarui lagi.

## Isi folder

- `ayo/src/main/assets/isi.json`: semua cerita, kalimat, dan misi.
- `ayo/src/main/assets/suara`: satu MP3 per kalimat. Nama berkasnya dihitung dari teksnya, jadi kalimat yang diubah harus direkam ulang.
- `ayo/src/main/java/id/ayoberteman`: kodenya. `Data.kt` menyusun latihan harian, `Latihan.kt` layar permainan, `Suara.kt` pemutar dan perekam, `Pembaruan.kt` pembaruan otomatis.

## Lisensi bahan

Suara dibuat dengan Supertonic 3 dari Supertone (OpenRAIL-M). Huruf Andika dari SIL International (OFL 1.1).
