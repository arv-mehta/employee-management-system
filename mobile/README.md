# BuildTrack Mobile

The Android-first mobile client is a React Native app built with Expo SDK 58, TypeScript, and Expo Router. Install the exact dependency versions from `package-lock.json`; use Node.js 22.13.0 or newer.

## Local development

```sh
cd mobile
npm ci
cp .env.example .env
npm start
```

The example URL uses `10.0.2.2`, the Android emulator alias for the development machine's `localhost`. For a physical Android device, set `EXPO_PUBLIC_API_URL` to the machine's reachable LAN address, for example `http://192.168.1.20:8080/api`, and keep the device and backend on a network that permits the connection.

Set `EXPO_PUBLIC_API_URL` separately for local, staging, and release runs. Local values can live in the ignored `mobile/.env`; staging and release values should be injected by the selected build environment. Use HTTPS for staging and release. Expo inlines `EXPO_PUBLIC_*` values into the app bundle, so this variable is only for a public API base URL: never put credentials, tokens, or other secrets in it.

## Expo Go and native builds

Start with Expo Go for Android development. The required secure key-value storage (`expo-secure-store`) and system document picker (`expo-document-picker`) are included in Expo Go for this SDK, so the initial authentication and file workflows do not require a custom development client. Store only session credentials in SecureStore; selected documents should be uploaded to the authorized API rather than persisted as app data.

When a future native dependency or app configuration is not supported by Expo Go, switch to a development build. For a local Android debug build, install Android Studio and its Android SDK/platform tools, connect an emulator or device, then run:

```sh
npx expo run:android
```

This command generates the ignored `android/` project as needed. Do not commit generated native folders or signing credentials. Before making a signed pilot/release build, use a dedicated Android upload key stored in the organization's EAS credentials or an equivalent secret manager; never check a keystore or signing password into Git. Store production credentials outside the app and use a production API URL with HTTPS.

## Checks

```sh
npm run lint
npm run typecheck
npm test
EXPO_PUBLIC_API_URL=https://api.example.invalid/api npm run build:android
```

The export command bundles the Android JavaScript application without requiring Android Studio or a paid build service. GitHub Actions runs all four checks with a clean `npm ci` install. A signed APK/AAB build and store distribution are intentionally out of scope for this foundation.
