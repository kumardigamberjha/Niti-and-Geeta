# Niti & Geeta

An offline Android app for daily motivational quotes inspired by the Bhagavad Gita, Chanakya Niti, and Arthashastra, with a built-in wallpaper maker.

<p>
  <img src="docs/screenshots/today.jpg" width="200" alt="Today screen with the daily quote">
  <img src="docs/screenshots/library.jpg" width="200" alt="Searchable quote library">
  <img src="docs/screenshots/studio.jpg" width="200" alt="Wallpaper Studio">
  <img src="docs/screenshots/gallery.jpg" width="200" alt="Backdrop gallery">
</p>

## Features

- 502 built-in quotes with a new daily pick, search, themes, and favorites
- 100 backdrops: 10 photos and 90 drawn by code
- Wallpaper Studio: save a wallpaper to your gallery or set it directly
- Add your own quotes and photos, or import quotes from `.txt` and `.json` files
- No internet permission, ads, or tracking. Cloud backup is off, so your saved quotes are lost if you uninstall the app.

**About the quotes:** they are modern paraphrases, not direct translations. See [CREDITS.md](CREDITS.md).

## Requirements

- To run: Android 12 or newer
- To build: JDK 17 and the Android SDK (platform 34)

## Build

```bash
git clone https://github.com/kumardigamberjha/Niti-and-Geeta.git
cd Niti-and-Geeta
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`. You can also open the folder in Android Studio. If Gradle cannot find the Android SDK, set `ANDROID_HOME`.

## Project layout

| Path | Contents |
| --- | --- |
| `app/src/main/web/index.html` | App interface and logic |
| `app/src/main/web/quotes.json` | Built-in quotes |
| `app/src/main/web/backdrops.json`, `photos/` | Built-in photos |
| `app/src/main/java/` | Android wrapper: gallery, wallpaper, and file picker |

Gradle merges the web files into one page during the build. To preview it in a browser, run `./gradlew buildWebPage` and open `app/build/generated/assets/buildWebPage/index.html`.

## Contributing

Issues and pull requests are welcome, especially corrections to quotes and references.

- When adding a quote, give it a new `id`. Never change or reuse an existing one, because saved favorites depend on it.
- Only add photos that are openly licensed, and record the source in `CREDITS.md`.
- Run `./gradlew lintDebug assembleDebug` before opening a pull request.

## Publishing a release (maintainers)

1. Create a signing key once, outside this folder. Back it up safely, because updates must be signed with the same key:

   ```bash
   keytool -genkeypair -v -keystore ~/niti-geeta-release.jks -alias niti -keyalg RSA -keysize 4096 -validity 10000
   ```

2. In GitHub, open **Settings > Secrets and variables > Actions** and add `KEYSTORE_BASE64` (from `base64 -w0 ~/niti-geeta-release.jks`), `KEYSTORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD`.
3. Raise `versionCode` and `versionName` in `app/build.gradle.kts`, commit, then push a tag such as `v1.1`. The release workflow publishes the signed APK.

## License

The code is released under the [MIT License](LICENSE). Photo sources and their status are listed in [CREDITS.md](CREDITS.md).
