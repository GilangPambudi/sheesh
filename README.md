# Sheesh

Widget jadwal sholat Android berbasis API KHGT Muhammadiyah (`https://api-khgt.muhammadiyah.or.id`), dirancang ringan, hemat baterai, dan mendukung resize dari ukuran default `4×1` ke `2×1`, `3×1`, `2×2`, dan `4×2`.

## Fitur Utama

1. Dua gaya widget: **Ikon + Hijriah** (dengan sorotan kotak pada waktu sholat berikutnya) dan **Minimalis + MASA** (dengan tanggal Masehi dan pill `MASA`).
2. Responsif saat di-resize di layar utama memakai `RemoteViews` multi-ukuran Android 12+ yang disesuaikan untuk grid 4 dan 5 kolom.
3. Aplikasi pendamping Material 3 Expressive dengan Capsule Header, Floating Pill Navbar dengan sliding indicator, palet Navy KHGT atau Material You (Ikuti Wallpaper), serta mode Terang/Gelap/Sistem.
4. Lokasi otomatis hemat daya (`ACCESS_COARSE_LOCATION` on-demand) dan pencarian kota manual lewat `POST /api/sholat/search`.
5. Cache jadwal satu bulan (`mode: "monthly_masehi"`), nol background service, pembaruan sorotan lewat `AlarmManager` (7× sehari + pemulihan otomatis pasca update APK), dan countdown native `Chronometer`.
6. Keamanan & rilis produksi: koneksi HTTPS-only (`network_security_config`), backup preferensi terkelola, R8 full-mode minify + shrink resources, dan penandatanganan APK Signature Scheme v2 + v3 tanpa fallback debug.

## Rilis & Signing

Versi SemVer utama diatur lewat `APP_VERSION_NAME` di `gradle.properties`, sedangkan `versionCode` dihitung otomatis dari jumlah commit git.

Workflow `.github/workflows/apk.yml` wajib menerima 4 GitHub Actions secrets sebelum membangun APK rilis:

1. `SIGNING_KEYSTORE`: file keystore PKCS12 yang di-encode Base64 satu baris.
2. `SIGNING_STORE_PASSWORD`: password keystore.
3. `SIGNING_KEY_ALIAS`: alias kunci (`sheesh`).
4. `SIGNING_KEY_PASSWORD`: password kunci.

Setiap build rilis di CI menjalankan unit test varian release, Android Lint vital release, verifikasi tanda tangan lewat `apksigner` (menolak sertifikat debug), verifikasi `android:debuggable=false`, dan menerbitkan `Sheesh.apk` beserta checksum `Sheesh.apk.sha256` pada GitHub Release (dipicu lewat tag `v*`, commit `[release]` di `main`, atau `workflow_dispatch`).

**Certificate SHA-256**: `37:0F:99:03:E5:33:1E:FF:F5:0A:F1:88:DD:8F:13:13:93:57:9A:EB:32:BA:4F:C0:86:33:71:D2:BF:7C:19:DA`
