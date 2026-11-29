# MyAndroid

A modular Android customization app and launcher – no root needed.
Built with Kotlin and Jetpack Compose, tested on a Samsung Galaxy A18 5G (Android 17 / One UI 9).

## Features

- **Launcher** – iPhone-style home pages with all apps, folders (drag an app onto another), dock, app list with search, tabs (All / Work / Private) and A–Z list view
- **Ready-made looks** – iPhone, Samsung, Glass, OLED, Neon and more in one tap
- **Theme engine** – 11 built-in themes, theme editor with live preview, import/export as JSON
- **Icons** – original, tinted (one color) or white; icon pack support; custom name and icon per app
- **Clock** – position, font, weight, size, color and date placement
- **Control Center** – swipe down: connectivity, music, toggles, brightness and volume sliders
- **Widgets** – weather (Open-Meteo), calendar, battery, alarm, music, storage, world clock
- **Sort apps** – automatically by category or A–Z
- **Backup & restore** of everything in one file
- German and English

## Limits

A normal app can't replace Samsung's status bar, quick panel, lock screen, navigation bar or recents screen.
Wi-Fi, Bluetooth and airplane mode open the matching system panel.

## Build

1. Open the project in Android Studio (use the embedded JDK).
2. Debug build: `./gradlew assembleDebug`
3. Release build: create a `keystore.properties` in the project root (not in Git):

```
storeFile=/path/to/your-release.jks
storePassword=...
keyAlias=...
keyPassword=...
```

Without that file, release builds are signed with the debug key.

## Privacy

- No account, no tracking, no ads.
- Weather: only the city you pick, or your location rounded to ~10 km, is sent to [Open-Meteo](https://open-meteo.com).
- App usage counts for "Suggestions" stay on the phone.
