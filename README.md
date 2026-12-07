# Lockemup — Aplikasi Anti-Doomscrolling Android

**Lockemup** adalah aplikasi Android native (Kotlin + Jetpack Compose) yang secara otomatis mengunci layar HP selama **10 menit** jika mendeteksi kamu melakukan *doom scrolling* selama **15 menit tanpa henti** di aplikasi media sosial pilihanmu (TikTok, Instagram, YouTube Shorts, X, Facebook, Reddit, Threads, dll).

## Fitur Utama

- **Deteksi Doom Scrolling Cerdas (`DoomScrollTracker`)**:
  - Menggabungkan deteksi aplikasi target aktif + deteksi gesture scroll (`AccessibilityService`).
  - Membutuhkan minimal 3 aktivitas scroll agar tidak salah mendeteksi saat kamu hanya menonton video panjang atau lupa mematikan layar.
  - Berpindah antar aplikasi sosmed (misal TikTok → Instagram) **tetap dihitung** sebagai sesi berlanjut.
  - Jika kamu keluar dari aplikasi sosmed atau mematikan layar lebih dari **45 detik**, hitungan otomatis di-reset ke 0.
  - Peringatan notifikasi muncul saat mencapai 80% batas waktu (menit ke-12 dari 15 menit).
- **Layar Kunci Cooldown Penuh (`LockOverlayManager` + `LockGuardService`)**:
  - Menutup layar penuh dengan hitung mundur `10:00` yang tidak bisa ditutup dengan tombol Back, Home, maupun masuk Settings.
  - Tetap aktif meski HP di-restart di tengah waktu kunci (`BootReceiver`).
  - Dilengkapi tombol **Panggilan Darurat** yang tetap mengizinkan akses dialer/telepon darurat.
- **Privasi Terjaga**:
  - `canRetrieveWindowContent="false"` — Lockemup **tidak pernah** membaca teks layar, isi chat, maupun kata sandi.
- **Kustomisasi & Uji Coba**:
  - Atur batas doom scrolling (default 15 menit), durasi kunci (default 10 menit), dan pilih aplikasi target apa saja yang terinstal di HP.
  - Tombol **Uji Layar Kunci (15 detik)** di dashboard untuk mencoba tampilan kunci tanpa perlu menunggu 15 menit.

## Cara Build & Install ke HP

1. Buka folder project `Lockemup` ini di **Android Studio** (Ladybug / Meerkat atau lebih baru).
2. Tunggu **Gradle Sync** selesai (Android Studio akan otomatis mengunduh Gradle 8.10.2 & Android SDK 35 jika belum ada).
3. Hubungkan HP Android (Android 8.0+ / API 26+) dengan **USB Debugging** aktif, lalu klik **Run ▶** (atau build APK via **Build → Build Bundle(s) / APK(s) → Build APK(s)**).

## Cara Mengaktifkan Izin di HP Android

1. Buka aplikasi **Lockemup**.
2. Aktifkan **Tampil di Atas Aplikasi Lain (Overlay)** lewat tombol di dashboard.
3. Aktifkan **Layanan Aksesibilitas → Lockemup Anti-Doomscroll**.
   - **Catatan Android 13/14/15**: Jika tombol Aksesibilitas terkunci ("Setelan dibatasi / Restricted setting") karena install manual lewat APK, buka **Pengaturan HP → Aplikasi → Lockemup → ikon titik tiga (⋮) di pojok kanan atas → Izinkan setelan terbatas (Allow restricted settings)**, lalu kembali aktifkan Aksesibilitas.
4. Aktifkan izin **Notifikasi** agar peringatan menit ke-12 tampil.
5. *(Opsional tapi disarankan untuk Xiaomi/Oppo/Vivo/Samsung)*: Matikan pembatasan baterai (*Battery Optimization → Unrestricted*) untuk Lockemup agar layanan pemantau tidak dimatikan oleh sistem di background.
