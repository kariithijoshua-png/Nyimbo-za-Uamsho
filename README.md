# Nyimbo Za Uamsho

Android songbook app with 175 Swahili hymns from Kenya, Uganda, and Tanzania.

## Features

- Startup screen with Heinrich Hofmann's picture of Christ
- Search by song number or title (`Tafuta wimbo`)
- Sidebar song list (`Orodha ya nyimbo`)
- Swipe or tap to move between songs
- Page transitions: slide, fade, or flip
- Adjustable lyrics font size
- Inter typeface throughout the app
- Italic lyrics where marked in the source songbook
- Optional audio download and playback for songs with Google Drive audio
- Favourite songs: tap the heart beside a song title to add or remove it; the list is under `Mipangilio` > `Nyimbo pendwa`
- Song title bar stays fixed at the top while the lyrics scroll beneath it

## Requirements

- JDK 17
- Android SDK (compileSdk 34)

Create `local.properties` in the project root:

```
sdk.dir=/path/to/Android/Sdk
```

## Build

```bash
chmod +x gradlew
./gradlew assembleRelease
```

The APK is written to `app/build/outputs/apk/release/NyimboZaUamsho.apk`.

## Source data

- Song titles and lyrics: `app/src/main/assets/songs.json`
- Audio Google Drive file IDs: `app/src/main/assets/audio.json`

Italic phrases in lyrics are stored as `<i>...</i>` and rendered in the song viewer.
- Night mode: switch it on under `Mipangilio` > `Hali ya usiku`. Colours live in `res/values/colors.xml` (day) and `res/values-night/colors.xml` (night).

## Build the APK with GitHub Actions

1. Push this project to a GitHub repository (the `.github/workflows/build-apk.yml` file must be included).
2. Open the repository's **Actions** tab. The **Build APK** workflow runs on every push to `main`/`master`,
   or start it yourself with **Run workflow**.
3. When the run finishes (about 5 minutes), open it and download **NyimboZaUamsho-apk** from **Artifacts**.
   Unzip it to get `NyimboZaUamsho.apk`.
4. To publish a downloadable release, push a tag: `git tag v1.3 && git push origin v1.3`.
   The APK is then attached to a GitHub Release automatically.

The release APK is signed with the standard Android debug key, so it installs directly on a phone
(enable "Install unknown apps"). For Play Store publishing, add your own release keystore and signing config.
