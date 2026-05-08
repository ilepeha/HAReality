# Installation Guide

Back to [Documentation Index](./index.md)

## 1) Clone And Open

Open the repository in Android Studio.

## 2) Java And SDK

- Use JDK 17.
- Install Android SDK Platform 36.1 and Build Tools 36 when prompted.

## 3) Local Configuration

Ensure `local.properties` contains:

```properties
sdk.dir=/absolute/path/to/Android/sdk
```

Optional local keys can also be set in `local.properties` or `secrets.properties`:

```properties
ARCORE_API_KEY=...
MAPS_API_KEY=...
```

Both files are git-ignored in this repository.

## 4) Build

```bash
./gradlew :app:assembleDebug
```

## 5) Run

- Launch `:app` on a connected Android device.
- For AR and geospatial validation, use a physical ARCore-capable device.

## 6) Common Build Variants

- Standard debug build:
  - `./gradlew :app:assembleDebug`
- Debug build with ARCore key:
  - `./gradlew :app:assembleDebug -PHERITAGE_ARCORE_API_KEY=your_api_key`
- Debug build with Maps key:
  - `./gradlew :app:assembleDebug -PHERITAGE_MAPS_API_KEY=your_maps_key`
