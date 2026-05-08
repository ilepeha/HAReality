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

## Backend/Auth/AI Config

| Purpose | Gradle Property | Local Key Name |
|---|---|---|
| Auth API base URL | `HERITAGE_AUTH_API_BASE_URL` | `AUTH_API_BASE_URL` |
| Auth client ID | `HERITAGE_AUTH_CLIENT_ID` | `AUTH_CLIENT_ID` |
| AI enrichment endpoint | `HERITAGE_AI_ENRICHMENT_ENDPOINT` | `AI_ENRICHMENT_ENDPOINT` |

## Environment-Specific Overrides

For flavor-specific builds (`dev` / `stage` / `prod`), the build first checks:

- `HERITAGE_ARCORE_API_KEY_<ENV>` and `HERITAGE_MAPS_API_KEY_<ENV>`
- `ARCORE_API_KEY_<ENV>` and `MAPS_API_KEY_<ENV>`
- `HERITAGE_AUTH_API_BASE_URL_<ENV>`, `HERITAGE_AUTH_CLIENT_ID_<ENV>`, `HERITAGE_AI_ENRICHMENT_ENDPOINT_<ENV>`
- `AUTH_API_BASE_URL_<ENV>`, `AUTH_CLIENT_ID_<ENV>`, `AI_ENRICHMENT_ENDPOINT_<ENV>`

If not found, it falls back to the shared key names above.

## Build Examples

```bash
./gradlew :app:assembleDevDebug -PHERITAGE_ARCORE_API_KEY_DEV=your_api_key
./gradlew :app:assembleStageDebug -PHERITAGE_MAPS_API_KEY_STAGE=your_maps_key
./gradlew :app:validateProdSecrets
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
