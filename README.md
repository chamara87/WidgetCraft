# WidgetCraft — Executive Minimalist Android Widgets

**WidgetCraft** is a standalone Kotlin + Jetpack Glance Android widget suite crafted with a minimalist, professional business aesthetic, effortless 3-step setup, automatic live syncing with your Android Phone Calendar, automatic startup on phone power-on, and built-in GitHub Release update checking.

## Download & Install (`v1.3.1`)
- **Direct APK Download (Android 8.0+, release-signed & zipaligned):** [Download WidgetCraft-v1.3.1.apk](https://github.com/chamara87/WidgetCraft/raw/main/releases/WidgetCraft-v1.3.1.apk)
- **Latest Release:** [WidgetCraft v1.3.1](https://github.com/chamara87/WidgetCraft/releases/tag/v1.3.1)

Open the link on your Android phone and tap the downloaded APK to install. *(If upgrading from `v1.3.0` or earlier debug-signed builds, uninstall the older build once before installing `v1.3.1`; all future updates will install in-place via **App Updates**.)*

## Highlights
- **Auto-Start on Phone Power-On**: Automatically restores and refreshes all placed widgets, restarts periodic background sync, and re-attaches live Phone Calendar monitoring whenever your phone boots up, unlocks, or finishes an app update.
- **Effortless Minimalist Setup**: Open the app → 1-tap **Connect Calendar** → choose a business theme → 1-tap **Add to Home Screen**.
- **In-App Update Checker**: Tap **Check** in **App Updates** on the Setup screen anytime to query GitHub Releases for newer versions, download the APK with live progress, and launch the Android installer directly.
- **Live Phone Calendar Sync**: Automatically pulls upcoming and in-progress meetings for the next 7 days from your visible phone calendars, handles UTC all-day events accurately, filters out cancelled/declined items, and refreshes automatically when calendar events change.
- **Professional Business Themes**: 5 curated minimalist themes (*Executive Slate*, *Obsidian Gold*, *Boardroom Navy*, *Swiss Light*, and *Monochrome*) plus a collapsible Fine-Tune drawer for opacity, corner radius, typography, and 24-hour clock format.
- **3 Responsive Resizable Widgets (`2×2`, `4×2`, `4×4`)**:
  1. **Clock & Calendar** — Live zero-lag `TextClock`, date, 7-day calendar strip, and synced Phone Calendar agenda.
  2. **Device Status** — Live battery %, temperature, storage & RAM meters, plus Flashlight, Wi-Fi, Bluetooth, and Volume quick actions.
  3. **Tasks & Briefing** — Interactive home-screen action items, pinned executive note, and daily leadership quotes.

## Build From Source
```bash
gradle testDebugUnitTest assembleRelease
```
