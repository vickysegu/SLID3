# Panduan Unggah Berkas APK ke GitHub Releases

Disarankan menaruh berkas `.apk` melalui fitur **GitHub Releases** (bukan langsung di-commit ke dalam git branch utama) agar ukuran repositori tetap ringan dan pengunjung mendapat tombol unduh resmi.

## Langkah Unggah APK

1. Buka halaman utama repositori `SLID3` di GitHub.
2. Di panel sebelah kanan, klik **Releases** lalu pilih **Create a new release**.
3. Pada kolom **Choose a tag**, ketik `v1.0.0` lalu klik **Create new tag: v1.0.0 on publish**.
4. Isi **Release title** dengan `SLID3 v1.0.0 (Public Release)`.
5. Salin catatan rilis dari `CHANGELOG.md` ke kolom deskripsi.
6. Seret dan lepas berkas `.apk` Anda (disarankan bernama `SLID3-v1.0.0.apk`) ke area **Attach binaries by dropping them here**.
7. Klik **Publish release**.

Setelah dipublikasikan, tautan unduhan di `README.md` dan `index.html` akan otomatis mengarah ke rilis terbaru Anda.
