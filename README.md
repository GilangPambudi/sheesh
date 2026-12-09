<div align="center">

# Sheesh

**Widget & pengingat jadwal sholat Android yang ringan, hemat baterai, dan akurat berbasis KHGT Muhammadiyah.**

[![Rilis Terbaru](https://img.shields.io/github/v/release/GilangPambudi/sheesh?style=flat-square&label=Rilis&color=442C63)](https://github.com/GilangPambudi/sheesh/releases/latest)
[![Status CI](https://img.shields.io/github/actions/workflow/status/GilangPambudi/sheesh/apk.yml?branch=main&style=flat-square&label=Build)](https://github.com/GilangPambudi/sheesh/actions/workflows/apk.yml)
![Android 10+](https://img.shields.io/badge/Android-10%2B%20(API%2029)-1B7F5C?style=flat-square)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square)

[Unduh APK Terbaru](https://github.com/GilangPambudi/sheesh/releases/latest) · [Fitur Utama](#fitur-utama) · [Instalasi](#unduh--instalasi) · [Baterai & Privasi](#efisiensi-baterai--privasi) · [Pengembangan](#pengembangan--rilis)

</div>

---

## Kenapa Sheesh?

Banyak aplikasi jadwal sholat memuat iklan, pelacak, atau proses latar belakang yang terus aktif dan membebani baterai. **Sheesh** hadir sebagai aplikasi Android native berukuran ringkas (~2,8 MB) yang fokus pada tiga hal:

1. **Akurat mengikuti KHGT Muhammadiyah**, mengambil jadwal langsung dari API resmi Kalender Hijriah Global Tunggal (`api-khgt.muhammadiyah.or.id`).
2. **Widget layar utama yang bersih dan fleksibel**, adaptif di berbagai ukuran dan tata letak grid launcher Android modern.
3. **Pengingat sholat tepat waktu tanpa background service**, bebas iklan, dan tetap berjalan offline setelah jadwal bulanan tersimpan.

## Fitur Utama

### Widget Layar Utama Adaptif
- **Dua gaya visual**:
  - **Ikon + Hijriah** — menampilkan nama kota, tanggal Hijriah ringkas, ikon tiap waktu sholat, serta kotak sorotan pada waktu sholat berikutnya (Terbit dilewati karena bukan waktu sholat, jadi setelah Shubuh sorotan langsung pindah ke Dhuhur).
  - **Minimalis + MASA** — tata letak tipografi bersih dengan tanggal Masehi dan badge pill `MASA`.
- **Empat tema & transparansi latar**: `Navy KHGT`, `Material You (Ikuti Wallpaper)`, `OLED`, dan `Terang`, dengan opasitas latar `45%–100%` serta opsi sorot waktu sholat berikutnya.
- **Responsif di 5 ukuran** (default `4×1`, bisa di-resize langsung di layar utama):

| Ukuran | Tampilan |
| :--- | :--- |
| `2×1` | Fokus waktu sholat berikutnya lengkap dengan hitung mundur native |
| `3×1` | Enam kolom waktu sholat kompak (Shubuh sampai Isya) |
| `4×1` *(default)* | Tampilan utama bergaya **Ikon + Hijriah** atau **Minimalis + MASA** |
| `2×2` | Grid 2×3 seluruh waktu sholat beserta tanggal |
| `4×2` | Tampilan lengkap dengan Hijriah, chip countdown, 6 waktu utama, serta info Imsak, Dhuha, dan elevasi |

### Pengingat Waktu Sholat Fleksibel
- **Tiga fase pengingat**: notifikasi **sebelum sholat**, **saat sholat tiba**, dan **sesudah sholat**.
- **Jeda menit bebas**: atur sendiri `1–240` menit sebelum maupun sesudah waktu sholat lewat input angka, tombol stepper, atau preset cepat.
- **Pilih per waktu sholat**: aktifkan atau nonaktifkan masing-masing waktu (default 5 waktu wajib aktif: Shubuh, Dhuhur, Ashar, Magrib, Isya; **Terbit** opsional).
- **Ikut zona waktu kota**: jadwal, hitung mundur, dan pengingat dihitung memakai zona waktu kota dari KHGT (WIB/WITA/WIT), bukan zona HP. Contoh: HP di WIB dengan kota Makassar, pengingat Dhuhur 12:00 WITA berbunyi pukul 11:00 WIB, dan label `WITA` ditampilkan di aplikasi serta notifikasi.
- **Tepat waktu & mengikuti sistem**: menggunakan exact alarm (`setExactAndAllowWhileIdle`) dengan fallback aman, deduplikasi otomatis, pemulihan pasca restart/update/perubahan zona waktu, tombol **Tes Notifikasi**, serta Notification Channel Android (`Pengingat Waktu Sholat`) agar suara dan getar bisa dikustom langsung di Setelan perangkat.

### Aplikasi Pendamping Material 3 Expressive
- Tiga tab geser yang mulus (**Jadwal**, **Widget**, **Setelan**) dengan tampilan bersih bebas header pill dan Floating Pill Navbar di bawah.
- **Widget Studio** dengan pratinjau langsung untuk seluruh 5 ukuran sebelum dipasang ke layar utama.
- Palet **Navy KHGT** atau **Ikuti Wallpaper (Dynamic Color)** serta mode **Sistem / Terang / Gelap**.

### Lokasi & Cache Offline Bulanan
- **Lokasi otomatis hemat daya** (deteksi on-demand tingkat kota tanpa pelacakan GPS terus-menerus) atau **pencarian kota manual** melalui API Search KHGT Muhammadiyah.
- **Ganti kota yang aman**: jadwal kota baru diambil lebih dulu, lalu nama kota dan jadwal disimpan bersamaan. Kalau gagal (misal koneksi putus), kota dan jadwal lama tetap dipakai utuh.
- **Cache satu bulan penuh** (`monthly_masehi`) tersimpan lokal di perangkat — tetap berfungsi tanpa internet dan hanya melakukan sinkronisasi ulang saat bulan berganti atau lokasi berpindah lebih dari 15 km.

## Unduh & Instalasi

1. Buka halaman [GitHub Releases](https://github.com/GilangPambudi/sheesh/releases/latest) dan unduh **`Sheesh.apk`**.
2. *(Opsional)* Verifikasi integritas berkas menggunakan checksum **`Sheesh.apk.sha256`** yang tersedia di halaman rilis yang sama.
3. Instal berkas APK pada perangkat **Android 10** atau lebih baru. Server KHGT hanya menerima koneksi TLS 1.3, sedangkan Android 9 ke bawah hanya mendukung TLS 1.2, sehingga versi lama tidak bisa mengambil jadwal.
4. Buka aplikasi, pilih kota (otomatis atau manual), lalu pasang widget lewat tombol **Pasang Widget 4×1 ke Layar Utama** di tab **Widget** atau dari menu widget launcher.
5. Jika mengaktifkan **Notifikasi Sholat** di tab **Setelan**, setujui izin notifikasi dan aktifkan izin **Alarm & Pengingat** (Android 12+) agar pengingat tetap tepat waktu saat layar mati.

## Efisiensi Baterai & Privasi

- **Nol background service & nol polling menit-an**: countdown pada widget memakai `Chronometer` bawaan launcher, jadi aplikasi tidak perlu bangun tiap detik.
- **Widget tidak membangunkan HP**: pemindahan sorotan memakai alarm presisi non-wakeup (`RTC`). Saat layar mati alarm menunggu, lalu langsung dijalankan begitu HP menyala, jadi widget sudah benar ketika dilihat.
- **Pengingat tetap tepat saat HP tidur**: hanya notifikasi yang memakai alarm `RTC_WAKEUP` (`setExactAndAllowWhileIdle`), dan itu pun cuma kalau pengingat diaktifkan.
- **Nol iklan, nol analitik, nol pelacak**: komunikasi jaringan dibatasi hanya melalui koneksi HTTPS (`cleartextTrafficPermitted="false"`) ke `api-khgt.muhammadiyah.or.id`.
- **Izin minimal & transparan**:

| Izin | Sifat | Kegunaan |
| :--- | :--- | :--- |
| `INTERNET` & `ACCESS_NETWORK_STATE` | Wajib | Mengambil jadwal bulanan dan mencari kota dari API KHGT Muhammadiyah |
| `ACCESS_COARSE_LOCATION` | Opsional | Mendeteksi kota otomatis saat diminta tanpa GPS presisi atau tracking latar belakang |
| `POST_NOTIFICATIONS` | Opsional | Menampilkan notifikasi pengingat waktu sholat pada Android 13+ |
| `SCHEDULE_EXACT_ALARM` | Opsional | Menjaga pengingat sholat dan pergantian sorotan widget tetap tepat waktu (tanpa izin ini dipakai jendela toleransi ±1 menit) |
| `RECEIVE_BOOT_COMPLETED` | Otomatis | Memulihkan jadwal alarm widget & notifikasi setelah perangkat dinyalakan ulang |

## Teknologi

- **Bahasa & UI**: Kotlin, Jetpack Compose (Material 3 Expressive), dan `RemoteViews` XML native untuk widget.
- **Jaringan & Penyimpanan**: `HttpURLConnection`, `org.json`, dan `SharedPreferences` bawaan Android tanpa dependensi berat (tanpa Retrofit, Room, maupun Google Play Services).
- **Sinkronisasi**: `WorkManager` dengan constraint jaringan aktif & baterai tidak rendah.
- **Target & Optimasi**: `minSdk 29` (wajib TLS 1.3), `compileSdk / targetSdk 36`, R8 full-mode minify, resource shrinking, dan APK Signature Scheme v3.

## Pengembangan & Rilis

<details>
<summary>Instruksi build lokal, penandatanganan rilis, dan verifikasi CI</summary>

1. Pastikan JDK 17 dan Android SDK (`compileSdk 36`) tersedia.
2. Jalankan unit test dan build debug secara lokal:
   ```bash
   ./gradlew :app:testDebugUnitTest :app:assembleDebug
   ```
3. Versi SemVer utama diatur melalui `APP_VERSION_NAME` di `gradle.properties`, sedangkan `versionCode` dihitung otomatis dari jumlah commit git.
4. Workflow `.github/workflows/apk.yml` menjalankan `:app:testReleaseUnitTest`, `:app:lintVitalRelease`, `:app:assembleRelease`, memverifikasi tanda tangan lewat `apksigner` serta flag `android:debuggable=false`, dan menerbitkan `Sheesh.apk` beserta `Sheesh.apk.sha256` pada GitHub Release (dipicu lewat tag `v*`, commit `[release]` di `main`, atau `workflow_dispatch`).
5. Empat GitHub Actions secrets yang dibutuhkan untuk pipeline rilis signed:
   - `SIGNING_KEYSTORE`: file keystore PKCS12 yang di-encode Base64 satu baris.
   - `SIGNING_STORE_PASSWORD`: kata sandi keystore.
   - `SIGNING_KEY_ALIAS`: alias kunci (`sheesh`).
   - `SIGNING_KEY_PASSWORD`: kata sandi kunci.

**Signing Certificate SHA-256 (Rilis Resmi)**:
`37:0F:99:03:E5:33:1E:FF:F5:0A:F1:88:DD:8F:13:13:93:57:9A:EB:32:BA:4F:C0:86:33:71:D2:BF:7C:19:DA`

</details>

## Sumber Data

Seluruh jadwal sholat, data koordinat pencarian kota, dan penanggalan Hijriah bersumber dari layanan **KHGT Muhammadiyah** (`https://api-khgt.muhammadiyah.or.id`).
