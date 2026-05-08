# Environment Variables And Secrets

Back to [Documentation Index](./index.md)

## Secret Resolution Order

The app resolves API keys in this order:

1. Gradle property (`-P...`)
2. `secrets.properties` in repo root
3. `local.properties` in repo root
4. Environment variable

This behavior is implemented in `app/build.gradle.kts`.

## Supported Keys

| Purpose | Gradle Property | Local Key Name | Manifest Placeholder |
|---|---|---|---|
| ARCore Geospatial API key | `HERITAGE_ARCORE_API_KEY` | `ARCORE_API_KEY` | `ARCORE_API_KEY` |
| Maps SDK for Android key | `HERITAGE_MAPS_API_KEY` | `MAPS_API_KEY` | `MAPS_API_KEY` |

## Build Examples

```bash
./gradlew :app:assembleDebug -PHERITAGE_ARCORE_API_KEY=your_api_key
./gradlew :app:assembleDebug -PHERITAGE_MAPS_API_KEY=your_maps_key
```

## Local File Example

```properties
sdk.dir=/absolute/path/to/Android/sdk
ARCORE_API_KEY=your_arcore_key
MAPS_API_KEY=your_maps_key
```

## Security Guidance

- Never commit real keys to tracked files.
- Restrict Android API keys in Google Cloud by package name and signing certificate.
- Rotate keys if exposed.

See also [Security Notes](./security-notes.md).
