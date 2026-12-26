# Ayo Berteman dan Teman Diet

Dua aplikasi Android yang memperbarui dirinya sendiri. Keduanya ditulis dengan Kotlin dan Jetpack Compose, tanpa WebView.

- **Ayo Berteman** (`ayo/`): latihan 8 minggu buat anak SD kelas awal untuk ngobrol dan berteman, sekitar 5 menit sehari dengan permainan yang berganti tiap hari. Semua cerita, gambar, dan suara ada di dalam aplikasi, jadi bisa dipakai tanpa internet.
- **Teman Diet** (`diet/`): menu, belanja, latihan, dan catatan berat. Programnya milik pribadi, jadi disimpan terkunci di `diet/src/main/assets/program.kunci` dan baru terbuka setelah kodenya dimasukkan di HP.

## Cara pembaruannya bekerja

1. Kode di cabang `main` berubah.
2. GitHub Actions membangun APK, menandatanganinya, dan menaruhnya di rilis aplikasinya (`ayo-berteman` atau `teman-diet`) bersama `versi.json`.
3. Aplikasi mencari versi baru tiap dibuka dan tiap 6 jam, mengunduhnya, mencocokkan sha256, lalu memasangnya waktu tidak sedang dipakai.

Di Android 12 ke atas pemasangannya tanpa pertanyaan, setelah izin "Pasang aplikasi tidak dikenal" diberikan sekali untuk tiap aplikasi. Di Android 8 sampai 11, Android selalu meminta persetujuan. Repo harus publik supaya aplikasi bisa mengunduh versi barunya.

## Pemasangan pertama

1. Buat secret bernama `KUNCI` di Settings > Secrets and variables > Actions. Isinya teks dari `kunci-ayo-berteman.txt`.
2. Jalankan workflow "Ayo Berteman" atau "Teman Diet", atau ubah apa saja di `main`.
3. Di tablet, buka https://github.com/mslsmna/ayo-berteman/releases/download/ayo-berteman/ayo-berteman.apk atau https://github.com/mslsmna/ayo-berteman/releases/download/teman-diet/teman-diet.apk, lalu pasang.
4. Buka "Pembaruan aplikasi" (di Ayo Berteman: tahan tombol Orang tua; di Teman Diet: tombol roda gigi), lalu ketuk "Izinkan pembaruan otomatis".

Simpan `kunci-ayo-berteman.txt` baik-baik dan jangan dibagikan. Kalau hilang, aplikasi yang sudah terpasang tidak bisa diperbarui lagi.

## Isi folder

- `ayo/src/main/assets/isi.json`: semua cerita, kalimat, dan misi.
- `ayo/src/main/assets/suara`: satu MP3 per kalimat. Nama berkasnya dihitung dari teksnya, jadi kalimat yang diubah harus direkam ulang.
- `ayo/src/main/java/id/ayoberteman`: kodenya. `Data.kt` menyusun latihan harian, `Latihan.kt` layar permainan, `Suara.kt` pemutar dan perekam.
- `bersama`: pembaruan otomatis yang dipakai kedua aplikasi.
- `diet/src/main/java/id/temandiet`: kode Teman Diet. `Hitung.kt` semua hitungan, `Catatan.kt` penyimpanan, `Program.kt` pembuka program terkunci.
- `diet/src/debug`: program contoh dengan isi acak, dipakai untuk uji di GitHub.

## Lisensi bahan

Suara dibuat dengan Supertonic 3 dari Supertone (OpenRAIL-M). Huruf Andika dari SIL International dan Instrument Sans dari Instrument (OFL 1.1).
