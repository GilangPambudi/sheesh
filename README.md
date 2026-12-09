# Sheesh

Widget jadwal sholat Android berbasis API KHGT Muhammadiyah (`https://api-khgt.muhammadiyah.or.id`), dirancang ringan, hemat baterai, dan mendukung resize dari ukuran default `4×1` ke `2×1`, `3×1`, `2×2`, dan `4×2`.

## Fitur Utama

1. Dua gaya widget: **Ikon + Hijriah** (dengan sorotan kotak pada waktu sholat berikutnya) dan **Minimalis + MASA** (dengan tanggal Masehi dan pill `MASA`).
2. Responsif saat di-resize di layar utama memakai `RemoteViews` multi-ukuran Android 12+.
3. Aplikasi pendamping Material 3 Expressive dengan Capsule Header, Floating Pill Navbar dengan sliding indicator, palet Navy KHGT atau Material You (Ikuti Wallpaper), serta mode Terang/Gelap/Sistem.
4. Lokasi otomatis hemat daya (`ACCESS_COARSE_LOCATION` on-demand) dan pencarian kota manual lewat `POST /api/sholat/search`.
5. Cache jadwal satu bulan (`mode: "monthly_masehi"`), nol background service, pembaruan sorotan lewat `AlarmManager` (7× sehari), dan countdown native `Chronometer`.
