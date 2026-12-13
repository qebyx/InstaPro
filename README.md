# Cascade Launcher

![Cascade Launcher](docs/banner.jpg)

A minimal, list-first Android home screen built with Kotlin and Jetpack Compose.
One thumb, a vertical app list, and a wave alphabet that swells under your finger.
Cascade follows the idea popularised by Niagara Launcher, but every line of code,
art and animation here is original.

![Android 8.0+](https://img.shields.io/badge/Android-8.0%2B-3DDC84?logo=android&logoColor=white)
![Kotlin](https://img.shields.io/badge/Kotlin-1.9-7F52FF?logo=kotlin&logoColor=white)
![Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202024.06-4285F4?logo=jetpackcompose&logoColor=white)
![License](https://img.shields.io/badge/License-source%20available-lightgrey)

## Download

**[Download Cascade Launcher 1.0.1 (APK, 11 MB)](https://github.com/qebyx/InstaPro/raw/freebuff/b3ce40bc12dece866444bb1b/download/CascadeLauncher-1.0.1.apk)**

The file lives in this repo: [`download/CascadeLauncher-1.0.1.apk`](download/CascadeLauncher-1.0.1.apk).
After the branch is merged into `main`, the same link is
`https://github.com/qebyx/InstaPro/raw/main/download/CascadeLauncher-1.0.1.apk`.

This is a **release build**, signed with a private key (APK Signature Scheme v2 and v3),
not the Android debug key. That is what Google Play Protect expects from a real app.

- Package: `app.cascade.launcher`
- Version: `1.0.1` (version code 2)
- SHA-256: `cd6b18484929741fa0f9f6c4a49fa265887132bdf7eeefd3bc4924f6cea9a035`

### Install it

1. Open the link on the phone and download the APK.
2. Open the file. If Android asks, allow installs from this app (Settings > Apps >
   Special access > Install unknown apps).
3. Open **Cascade Launcher** once.
4. Set it as the home app: Settings > Apps > Default apps > Home app > Cascade.

### If Play Protect blocks the install

Play Protect shows a warning for every app that does not come from the Play Store. The
app is not malware, so you can let it through:

1. In the Play Protect box, tap **More details**, then **Install anyway**
   (some phones say **Install without scanning**).
2. If the box has no such button, turn the scan off for a moment:
   Play Store > profile icon > Play Protect > settings icon > turn off
   **Scan apps with Play Protect**. Install the APK, then turn the scan back on.
3. Remove the old copy first if you installed the 1.0 debug APK. The signature is
   different, so Android refuses to update over it.

You can also install it from a computer, which skips the Play Protect scan:

```bash
adb install CascadeLauncher-1.0.1.apk
```

## Screenshots

These images come from a test render of the real app, not from a mock-up.

<table>
<tr>
<td align="center"><img src="docs/screenshots/home.png" width="240"><br><sub>Home list and clock</sub></td>
<td align="center"><img src="docs/screenshots/popup.png" width="240"><br><sub>Pop-up folder with apps</sub></td>
<td align="center"><img src="docs/screenshots/settings.png" width="240"><br><sub>Themes and settings</sub></td>
</tr>
</table>

<img src="docs/screenshots/alphabet.png" width="90" alt="Wave alphabet">

## What is in the app

### Home screen
- Vertical app list with generous spacing and large, readable labels.
- **Wave alphabet**: letters swell near your finger and push the others away, like
  water. Drag to scrub, release to jump. Spring animation and haptic ticks.
- Favorites section above the app list.
- Clock with five styles (stacked, minimal, split, bold date, mono), plus an optional
  weather line, next calendar event and battery percentage.
- Now-playing row with play/pause when notification access is granted.
- Floating button with a primary tap action and a secondary swipe-up action
  (the "Niagara Button" idea).
- Double-tap the alphabet to turn the screen off (needs device admin).
- Optional hidden status bar.
- Wallpaper stays visible (transparent window), or use one of the built-in gradient
  themes.

### Apps
- Launch, app info, uninstall.
- Long-press sheet: favorite, pop-up editing, Usage Breaker, add to pop-up folder,
  hide app, shortcuts.
- **Pop-ups**: swipe right on an app (or long-press a folder) to open a panel with its
  notifications, direct reply, and its launcher shortcuts. Folders can appear in the
  app list, hold apps, and open the same way.
- Notification count badges, from a notification listener.
- **Search** overlay with instant filtering over apps and folders.

### Theming
- 12 ready-made themes that apply color, wallpaper, font, icon pack and clock style in
  one tap. Three are free, the rest are marked Pro and unlock with the Pro switch.
- Six icon styles: real app icons, Dots, Outline, Outline Chroma, Material, Sticker.
  The abstract packs draw an icon for every app from its name and package, so no app
  is left out.
- Icon tint mode (app colors, theme, mono), icon shape, icon size.
- Five bundled typefaces: Inter, Manrope, Space Grotesk, Instrument Serif and
  JetBrains Mono. All are open source (SIL Open Font License, see `licenses/fonts`).
  A text-size slider changes every label at once.
- Ten accent colors.

### Motion
- Spring physics in one place (`ui/Motion.kt`): press scales, row entrance, the wave
  alphabet, the floating button and every panel share the same feel.
- Rows rise 16 dp and fade in with a 22 ms stagger, so the list arrives like a falling
  sheet of water instead of a hard cut.
- A swipe on a row settles back with a spring, or opens the pop-up when it passes the
  threshold. A swipe on the button springs back after the action.
- Panels slide and scale in while the home screen steps back: it scales down slightly,
  dims and **blurs**. The blur uses `RenderEffect` and needs Android 12 or newer;
  older versions get the scale and dim only.
- Clock digits use tabular figures, so the time never jitters.

### Digital wellbeing and system features
- **Usage Breaker**: reminders at 5, 10, 20, 30, 45, 60, 90, 120, 180 and 240 minutes
  of continuous use of the apps you select. It never blocks an app.
- **Plug and Play**: reveals music apps after headphones or a speaker connect.
- **Backup and restore** of all settings to a JSON file.
- Pro switch: a local demo toggle that unlocks the Pro-marked items. There is no
  payment, no server and no licence check.

## Build from source

Requirements: JDK 17 and the Android SDK (API 34, build-tools 34.0.0).

```bash
echo "sdk.dir=/path/to/Android/sdk" > local.properties
./gradlew assembleRelease
```

The APK is written to `app/build/outputs/apk/release/app-release.apk`. It is signed with
the key in `keystore/cascade-release.jks`; the passwords are in `keystore.properties`.
That key is public on purpose, so anyone can rebuild the same APK. Do not use it for a
Play Store upload.

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

The Robolectric render test draws the screens and writes them to
`app/build/screenshots/`:

```bash
./gradlew testDebugUnitTest --tests 'app.cascade.launcher.HomeRenderTest'
```

## What is not included
- Third-party Android widgets and widget stacks. The clock block is built in; there is
  no `AppWidgetHost`, so widgets from other apps cannot be placed on the home screen
  yet.
- The community theme store and `.nlt` theme sharing.
- Any Niagara Launcher asset, wallpaper, icon drawing or code.
- Ads, analytics, telemetry and purchases.
- Real blur on Android 11 and older (the system blur API starts at Android 12).

## Project layout

```
app/src/main/java/app/cascade/launcher/
├── MainActivity.kt            launcher activity (HOME intent)
├── LauncherApp.kt             repositories
├── data/                      app list, settings model and storage
├── service/                   notifications, media, usage breaker, plug and play
├── ui/                        home screen, wave alphabet, clock, pop-ups,
│                              search, themes, fonts, motion, icons, settings
├── res/font/                  Inter, Manrope, Space Grotesk, Instrument Serif,
│                              JetBrains Mono
└── util/                      permissions, screen lock, weather, calendar
docs/                          banner and screenshots
download/                      the signed installable APK
keystore/                      release signing key (public, for sideload builds)
```

## Credits

Inter, Manrope, Space Grotesk, Instrument Serif and JetBrains Mono are under the SIL
Open Font License. The full texts are in `licenses/fonts`.

Cascade Launcher is an independent project. It contains no code, artwork, icon assets,
sound or other material from Niagara Launcher, and it has no billing, licence check or
DRM. Niagara Launcher is a product of Mellowdrop Studio. "Niagara" is named here only
to describe the style of home screen.
