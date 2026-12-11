<div align="center">

# Sheesh

**Lightweight, battery-friendly prayer-time widgets and reminders for Android, based on the KHGT Muhammadiyah calendar.**

[![Latest release](https://img.shields.io/github/v/release/GilangPambudi/sheesh?style=flat-square&label=Release&color=442C63)](https://github.com/GilangPambudi/sheesh/releases/latest)
[![Build](https://img.shields.io/github/actions/workflow/status/GilangPambudi/sheesh/apk.yml?branch=main&style=flat-square&label=Build)](https://github.com/GilangPambudi/sheesh/actions/workflows/apk.yml)
![Android 10+](https://img.shields.io/badge/Android-10%2B%20(API%2029)-1B7F5C?style=flat-square)
![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square)

[Download APK](https://github.com/GilangPambudi/sheesh/releases/latest) · [Features](#features) · [Install](#download-and-install) · [Battery and privacy](#battery-and-privacy) · [Development](#development-and-releases)

</div>

---

## Why Sheesh?

Many prayer-time apps come with ads, trackers or background processes that keep running and drain the battery. **Sheesh** is a small native Android app (about 2.8 MB) that focuses on three things:

1. **Accurate KHGT Muhammadiyah times**, taken straight from the official Kalender Hijriah Global Tunggal API (`api-khgt.muhammadiyah.or.id`).
2. **Clean, flexible home screen widgets** that adapt to different sizes and modern launcher grids.
3. **On-time prayer reminders without a background service**, with no ads, and they keep working offline once the month's schedule is saved.

The app's interface is in Indonesian; labels below are quoted as they appear in the app.

## Features

### Adaptive home screen widgets

- **Two styles**:
  - **Ikon + Hijriah** (icons + Hijri): city name, short Hijri date, an icon for each prayer and a highlight box on the next prayer. Sunrise is skipped because it is not a prayer time, so after Fajr the highlight moves straight to Dhuhr.
  - **Minimalis + MASA** (minimal): a clean typographic layout with the Gregorian date and a `MASA` pill badge.
- **Four themes and background transparency**: `Navy KHGT`, `Ikuti Wallpaper` (Material You), `OLED` and `Terang` (light), with background opacity from 45% to 100% and an option to highlight the next prayer.
- **Five sizes** (4×1 by default, resizable on the home screen):

| Size | Shows |
| :--- | :--- |
| `2×1` | The next prayer with a native countdown |
| `3×1` | Six compact columns, Fajr to Isha |
| `4×1` *(default)* | The main layout, in the **Ikon + Hijriah** or **Minimalis + MASA** style |
| `2×2` | A 2×3 grid of all prayer times with the date |
| `4×2` | The full view: Hijri date, countdown chip, the six main times, plus Imsak, Dhuha and sun elevation |

### Flexible prayer reminders

- **Three reminder phases**: a notification **before** the prayer, **when it starts** and **after** it.
- **Any offset you like**: set 1 to 240 minutes before or after, with a number field, stepper buttons or quick presets.
- **Per prayer**: turn each prayer on or off. The five obligatory prayers (Fajr, Dhuhr, Asr, Maghrib, Isha) are on by default; **Sunrise** is optional.
- **City time zone**: schedules, countdowns and reminders use the city's own time zone from KHGT (WIB, WITA or WIT), not the phone's. For example, with the phone on WIB and the city set to Makassar, the 12:00 WITA Dhuhr reminder fires at 11:00 WIB, and the `WITA` label is shown in the app and in the notification.
- **On time, and it follows the system**: exact alarms (`setExactAndAllowWhileIdle`) with a safe fallback, automatic de-duplication, recovery after a restart, an update or a time zone change, a **Tes Notifikasi** (test notification) button, and an Android notification channel (`Pengingat Waktu Sholat`) so sound and vibration can be set in the phone's settings.

### Material 3 Expressive companion app

- Three swipeable tabs (**Jadwal**, **Widget**, **Setelan**: schedule, widget, settings) with a floating pill navigation bar.
- **Widget Studio** with a live preview of all five sizes before you add one to the home screen.
- **Navy KHGT** or **Ikuti Wallpaper** (Dynamic Color) palettes, plus **Sistem / Terang / Gelap** (system, light, dark) mode.

### Updates itself from GitHub Releases

- **Perbarui Aplikasi** (update app) row in **Setelan**, under **Pembaruan Aplikasi**, showing the installed version. There is no automatic check when the app opens; it only checks when you tap **Cek**.
- When a newer release exists, a **Versi X tersedia** dialog shows short release notes with **Perbarui** (update) and **Nanti** (later).
- **Perbarui** downloads `Sheesh.apk` with a percentage progress bar, verifies it against `Sheesh.apk.sha256`, then opens Android's own install confirmation (`PackageInstaller`). A checksum mismatch deletes the file and stops.
- The first time, Android asks once to allow Sheesh to install apps; the update continues when you come back.
- Debug builds only compare versions and never install over the release app.

### Location and monthly offline cache

- **Battery-friendly automatic location** (on-demand, city-level detection with no continuous GPS tracking) or a **manual city search** through the KHGT Muhammadiyah search API.
- **Safe city switching**: the new city's schedule is fetched first, then the city name and schedule are saved together. If that fails (for example, the connection drops), the old city and schedule stay in place.
- **A full month cached** (`monthly_masehi`) on the device. It works without internet and only syncs again when the month changes or you move more than 15 km.

## Download and install

1. Open [GitHub Releases](https://github.com/GilangPambudi/sheesh/releases/latest) and download **`Sheesh.apk`**.
2. *(Optional)* Check the file with the **`Sheesh.apk.sha256`** checksum on the same release page.
3. Install the APK on **Android 10** or later. The KHGT server only accepts TLS 1.3 connections, and Android 9 and older only support TLS 1.2, so older versions cannot fetch schedules.
4. Open the app, pick a city (automatic or manual), then add the widget with **Pasang Widget 4×1 ke Layar Utama** on the **Widget** tab or from the launcher's widget menu.
5. If you turn on **Notifikasi Sholat** (prayer notifications) in **Setelan**, allow notifications and the **Alarms & reminders** permission (Android 12+) so reminders stay on time while the screen is off.

## Battery and privacy

- **No background service and no minute-by-minute polling**: the widget countdown uses the launcher's built-in `Chronometer`, so the app does not wake up every second.
- **Widgets never wake the phone**: moving the highlight uses precise non-wakeup alarms (`RTC`). While the screen is off the alarm waits, then runs as soon as the phone wakes, so the widget is already right when you look at it.
- **Reminders stay on time while the phone sleeps**: only notifications use `RTC_WAKEUP` alarms (`setExactAndAllowWhileIdle`), and only when reminders are turned on.
- **No ads, no analytics, no trackers**: network traffic is limited to HTTPS (`cleartextTrafficPermitted="false"`) to `api-khgt.muhammadiyah.or.id`, plus `api.github.com` and GitHub's release downloads only when you tap **Cek** or **Perbarui** in **Pembaruan Aplikasi**.
- **Minimal, transparent permissions**:

| Permission | Type | Used for |
| :--- | :--- | :--- |
| `INTERNET` and `ACCESS_NETWORK_STATE` | Required | Fetching the monthly schedule and searching cities through the KHGT Muhammadiyah API |
| `ACCESS_COARSE_LOCATION` | Optional | Detecting the city on request, without precise GPS or background tracking |
| `POST_NOTIFICATIONS` | Optional | Showing prayer reminders on Android 13+ |
| `SCHEDULE_EXACT_ALARM` | Optional | Keeping reminders and the widget highlight on time (without it, a ±1 minute window is used) |
| `RECEIVE_BOOT_COMPLETED` | Automatic | Restoring widget and reminder alarms after the phone restarts |
| `REQUEST_INSTALL_PACKAGES` | Optional | Installing an update you start from **Perbarui Aplikasi** (Android asks for confirmation every time) |

## Tech stack

- **Language and UI**: Kotlin, Jetpack Compose (Material 3 Expressive), and native `RemoteViews` XML for the widgets.
- **Network and storage**: Android's own `HttpURLConnection`, `org.json` and `SharedPreferences`, with no heavy dependencies (no Retrofit, Room or Google Play Services).
- **Sync**: `WorkManager` with network-connected and battery-not-low constraints.
- **Targets and optimization**: `minSdk 29` (required for TLS 1.3), `compileSdk` and `targetSdk` 36, R8 full-mode minification, resource shrinking and APK Signature Scheme v3.

## Development and releases

<details>
<summary>Local build, release signing and CI checks</summary>

1. Install JDK 17 and the Android SDK (`compileSdk 36`).
2. Run the unit tests and a debug build locally:
   ```bash
   ./gradlew :app:testDebugUnitTest :app:assembleDebug
   ```
3. The SemVer version is set with `APP_VERSION_NAME` in `gradle.properties`; `versionCode` is computed from the git commit count.
4. The `.github/workflows/apk.yml` workflow runs `:app:testReleaseUnitTest`, `:app:lintVitalRelease` and `:app:assembleRelease`, checks the signature with `apksigner` and the `android:debuggable=false` flag, and publishes `Sheesh.apk` with `Sheesh.apk.sha256` on a GitHub Release. It runs on a `v*` tag, a `[release]` commit on `main`, or `workflow_dispatch` (inputs `release: true` and `version`, e.g. `1.3.0`). The in-app updater reads the latest release, so every release must keep the `Sheesh.apk` and `Sheesh.apk.sha256` asset names and be signed with the same production key.
5. The signed release pipeline needs four GitHub Actions secrets:
   - `SIGNING_KEYSTORE`: the PKCS12 keystore, Base64-encoded on one line.
   - `SIGNING_STORE_PASSWORD`: the keystore password.
   - `SIGNING_KEY_ALIAS`: the key alias (`sheesh`).
   - `SIGNING_KEY_PASSWORD`: the key password.

**Signing certificate SHA-256 (official releases)**:
`37:0F:99:03:E5:33:1E:FF:F5:0A:F1:88:DD:8F:13:13:93:57:9A:EB:32:BA:4F:C0:86:33:71:D2:BF:7C:19:DA`

</details>

## Data source

All prayer times, city search coordinates and Hijri dates come from the **KHGT Muhammadiyah** service (`https://api-khgt.muhammadiyah.or.id`).
