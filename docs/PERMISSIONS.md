# Transparansi Izin Android & Privasi

SLID3 dibangun dengan prinsip **privat secara bawaan (privacy by default)**. Aplikasi tidak mengumpulkan data pribadi, tidak memiliki server analitik, dan tidak memerlukan login.

## Daftar Izin yang Digunakan

| Izin Android | Sifat | Tujuan Penggunaan |
| :--- | :--- | :--- |
| `QUERY_ALL_PACKAGES` | Wajib (Inti Launcher) | Membaca daftar aplikasi yang terpasang di ponsel agar dapat ditampilkan dan diluncurkan dari layar utama. |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Opsional | Membaca notifikasi aktif secara lokal untuk fitur Hub Peek, Notif Hub, dan lencana notifikasi pada baris aplikasi. |
| `SET_WALLPAPER` / Akses Wallpaper | Opsional | Menyesuaikan tampilan latar belakang atau membaca warna aksen sistem jika diperlukan. |

## Komitmen Privasi

- **100% Lokal di Perangkat:** Seluruh data preferensi, urutan aplikasi favorit, dan pratinjau notifikasi hanya diproses di memori perangkat Anda.
- **Tanpa Iklan & Tanpa Pelacak:** Tidak ada SDK iklan maupun pelacakan pihak ketiga di dalam APK.
- **Kendali Penuh Pengguna:** Anda dapat menonaktifkan izin notifikasi kapan saja melalui Setelan Android, dan SLID3 tetap berjalan normal sebagai launcher.
