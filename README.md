# WidgetCraft — Custom Android Home Screen Widgets

**WidgetCraft** is a standalone Kotlin + Jetpack Glance Android app featuring three responsive, resizable home screen widgets (`2×2`, `4×2`, and `4×4`) and a built-in **Customization Studio**.

## Download & Install
Download the latest `WidgetCraft-v1.0.0.apk` from the **[Releases](../../releases/latest)** page directly on your Android phone (Android 8.0 / API 26 or higher) and tap to install.

## Widgets Included
1. **Clock, Date & Schedule (`2×2`, `4×2`, `4×4`)**
   - Live native `TextClock` (zero-lag minute updates) in Sans, Serif, or Monospace
   - 12-hour / 24-hour toggle, greeting, 7-day mini calendar strip
   - Optional phone Calendar sync (`READ_CALENDAR`) + custom in-app events
2. **Device Stats & Quick Toggles (`2×2`, `4×2`, `4×4`)**
   - Live Battery %, charging state, temperature (°C), Storage GB, RAM GB, and Wi-Fi/Mobile status
   - Working home-screen **Flashlight** toggle + quick shortcuts to Wi-Fi, Bluetooth, and Volume panels
3. **To-Do List, Quick Notes & Daily Quote (`2×2`, `4×2`, `4×4`)**
   - Interactive home-screen checkboxes synced via Jetpack DataStore
   - Pinned Quick Note card + one-tap Daily Quote shuffle directly on the widget

## Customization Studio
- **6 Curated Theme Presets**: Obsidian Glass, Aurora Neon, Pure AMOLED, Nordic Frost, Warm Espresso, and Material You Dynamic Color
- **Full Visual Controls**: Custom Background, Accent, and Text colors (swatches + HEX input), Background Opacity (`15%–100%`), Corner Radius (`0–32 dp`), Font Style, Font Scale (`85%–125%`), Glass Border, and Global vs. per-widget theming
- **Live Interactive Previews** over selectable wallpaper backdrops & one-tap **Pin to Home Screen**

## Build From Source
```bash
gradle testDebugUnitTest assembleRelease
```
