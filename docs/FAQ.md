# Tanya Jawab (FAQ) & Troubleshooting

## 1. Kenapa tombol Akses Notifikasi tidak bisa ditekan di Android 13, 14, atau 15?

Android versi baru menerapkan fitur keamanan *Restricted Settings* untuk aplikasi yang diinstal manual lewat APK. Cara mengaktifkannya:

1. Buka **Setelan > Aplikasi > Lihat Semua Aplikasi > SLID3**.
2. Ketuk ikon **titik tiga (⋮)** di kanan atas layar.
3. Pilih **Izinkan pengaturan terbatas (Allow restricted settings)** lalu verifikasi kunci layar Anda.
4. Kembali ke menu **Akses Notifikasi** dan aktifkan SLID3.

## 2. Di HP Xiaomi (MIUI / HyperOS), navigasi gestur penuh hilang saat pakai launcher pihak ketiga?

Ini adalah batasan sistem bawaan dari MIUI/HyperOS untuk semua launcher pihak ketiga (bukan khusus SLID3). Solusinya adalah beralih sementara ke navigasi 3 tombol di **Setelan > Layar Utama > Navigasi Sistem**.

## 3. Kenapa SLID3 kadang kembali ke launcher bawaan setelah HP di-restart?

Pastikan Anda sudah menetapkan SLID3 secara eksplisit melalui **Setelan > Aplikasi > Aplikasi Default > Aplikasi Layar Utama > SLID3**, serta matikan pembatasan baterai agresif untuk SLID3 di menu **Penghemat Baterai Aplikasi** (pilih **Tidak dibatasi / Unrestricted**).

## 4. Apakah SLID3 boros baterai?

Tidak. Animasi hanya berjalan saat layar aktif dan Anda berinteraksi dengan layar utama. Saat Anda membuka aplikasi lain atau layar mati, SLID3 berada dalam kondisi diam tanpa proses latar belakang berat.

## 5. Bagaimana cara melaporkan bug atau mengusulkan fitur?

Silakan buka tab **Issues** di repositori GitHub ini, lalu pilih template **Bug Report** atau **Feature Request**. Sertakan tipe HP, versi Android, dan tangkapan layar bila memungkinkan.
