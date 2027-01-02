# SLID3: Kinetic Android Launcher

**BY VISEGU** | Dibuat oleh [Vicky Setia Gunawan](https://vickysegu.github.io/)

SLID3 adalah launcher Android eksperimental yang dirancang khusus untuk navigasi satu tangan yang cepat, presisi, dan berkarakter visual neo-vektor. Alih-alih memenuhi layar utama dengan tumpukan ikon statis, SLID3 menggabungkan daftar aplikasi bergaya dial vertikal, kartu Hero Stage interaktif 3D, serta panel pratinjau notifikasi instan langsung dari tepi layar.

> **Status Proyek:** Rilis APK Publik (v1.0.0) | Gratis, ringan, offline, dan tanpa iklan.

## Sorotan Utama

- **One-Thumb Dial Scrub:** Geser ibu jari langsung pada daftar aplikasi untuk berpindah pilihan secara cepat dengan respon visual tajam.
- **Hero Stage 3D Flip:** Kartu panggung utama di bagian atas menampilkan jam, cuaca, status perangkat, dan pratinjau aplikasi aktif dengan transisi 3D halus.
- **Hub Peek & Notif Hub:** Intip dan kelola notifikasi masuk tanpa meninggalkan layar utama.
- **Full-Element Theme Sync:** Tiga tema penuh yang menyelaraskan seluruh komponen antarmuka: **SLID3 VECTOR** (Obsidian Navy, Cobalt, Cyber Orange, Acid Lime), **ACID CYBER**, dan **AMOLED**.
- **Ringan & Privat:** Tidak memerlukan akun, tidak mengirim telemetri, dan tidak menyisipkan iklan.

## Coba Demo Web & Unduh APK

- **Unduh APK Terbaru:** Buka halaman [GitHub Releases](https://github.com/vickysegu/SLID3/releases) lalu pilih berkas `SLID3-v1.0.0.apk` pada rilis paling atas.
- **Demo Interaktif (Browser):** Buka [`demo/slid3_launcher_prototype.html`](./demo/slid3_launcher_prototype.html) atau aktifkan GitHub Pages di repositori ini.
- **Teaser Animasi 60fps:** Buka [`demo/slid3_teaser.html`](./demo/slid3_teaser.html).

## Persyaratan Perangkat

- **Sistem Operasi:** Android 8.0 (Oreo, API 26) atau lebih baru.
- **Ruang Penyimpanan:** Minimal 25 MB ruang kosong.
- **Layar:** Optimal untuk rasio layar memanjang (18:9 hingga 21:9) maupun standar.

## Cara Instalasi Singkat

1. Unduh berkas `.apk` terbaru dari menu **Releases** di sisi kanan repositori ini.
2. Buka berkas `.apk` yang sudah diunduh melalui File Manager atau browser di ponsel Android Anda.
3. Jika muncul peringatan keamanan, pilih **Setelan (Settings)** lalu aktifkan **Izinkan dari sumber ini (Allow from this source)**.
4. Tekan **Instal (Install)** dan tunggu hingga selesai.
5. Tekan tombol **Home** di ponsel Anda, pilih **SLID3**, lalu pilih **Selalu (Always)** untuk menjadikannya launcher utama.

Untuk panduan lengkap termasuk pengaturan izin notifikasi dan solusi kendala per merek HP (Xiaomi, Samsung, Oppo, Vivo), baca [`INSTALL.md`](./INSTALL.md).

## Struktur Repositori

```text
SLID3/
├── README.md                        # Pengenalan utama & panduan cepat
├── INSTALL.md                       # Panduan instalasi APK & izin lengkap
├── CHANGELOG.md                     # Catatan versi dan pembaruan
├── CONTRIBUTING.md                  # Panduan laporan bug & kontribusi
├── LICENSE                          # Lisensi MIT
├── index.html                       # Halaman landing GitHub Pages
├── demo/
│   ├── slid3_launcher_prototype.html # Prototipe interaktif di browser
│   └── slid3_teaser.html             # Teaser animasi 60fps
├── docs/
│   ├── FEATURES.md                  # Rincian fitur & gestur navigasi
│   ├── PERMISSIONS.md               # Transparansi izin Android & privasi
│   └── FAQ.md                       # Tanya jawab & solusi kendala umum
├── releases/
│   └── README.md                    # Panduan unggah APK ke GitHub Releases
└── .github/
    └── ISSUE_TEMPLATE/
        ├── bug_report.md            # Template laporan bug
        └── feature_request.md       # Template usulan fitur
```

## Dokumentasi Lanjutan

- [`INSTALL.md`](./INSTALL.md): Langkah instalasi rinci, aktivasi Default Home, dan izin notifikasi.
- [`docs/FEATURES.md`](./docs/FEATURES.md): Penjelasan cara kerja Dial Scrub, Hero Stage, Hub Peek, dan sistem tema.
- [`docs/PERMISSIONS.md`](./docs/PERMISSIONS.md): Daftar izin Android yang dipakai dan alasan penggunaannya.
- [`docs/FAQ.md`](./docs/FAQ.md): Solusi jika launcher kembali ke bawaan pabrik atau notifikasi belum muncul.

## Peta Jalan Pengembangan

- [x] Inti navigasi One-Thumb Dial Scrub dan Hero Stage 3D Flip
- [x] Notif Hub & Hub Peek real-time
- [x] 3 preset tema penuh (SLID3 VECTOR, ACID CYBER, AMOLED)
- [ ] Dukungan paket ikon kustom pihak ketiga (Adaptive Icon Pack)
- [ ] Pencadangan dan pemulihan konfigurasi tata letak ke berkas lokal (JSON)
- [ ] Widget musik dan kontrol media terintegrasi di Hero Stage

## Kredit & Kontak

Dikembangkan oleh **Vicky Setia Gunawan (BY VISEGU)**.

- Portofolio: [vickysegu.github.io](https://vickysegu.github.io/)
- GitHub: [github.com/vickysegu](https://github.com/vickysegu)
- LinkedIn: [linkedin.com/in/vickysetiagunawan](https://www.linkedin.com/in/vickysetiagunawan/)

Lisensi: [MIT License](./LICENSE).
