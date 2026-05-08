# Platform-Agnostic API Contracts

Back to [Documentation Index](../index.md)

## Auth API

### POST `/v1/auth/register`
- Request:
  - `email` (string)
  - `password` (string)
  - `firstName` (string)
  - `lastName` (string)
  - `birthDate` (ISO-8601 string, optional)
- Response:
  - `status`: `verification_required` | `success`
  - `session` (optional): see Session payload

### POST `/v1/auth/verify-email`
- Request:
  - `email` (string)
  - `code` (string)
- Response:
  - `status`: `success` | `failure`
  - `session` (optional)

### POST `/v1/auth/login`
- Request:
  - `email` (string)
  - `password` (string)
- Response:
  - `status`: `success` | `verification_required` | `failure`
  - `session` (optional)

### POST `/v1/auth/refresh`
- Request:
  - `refreshToken` (string)
- Response:
  - `status`: `success` | `failure`
  - `session` (optional)

### POST `/v1/auth/logout`
- Request:
  - `accessToken` (string bearer)
- Response:
  - `status`: `success` | `failure`

## AI Enrichment API

### POST `/v1/ai/enrichment`
- Request:
  - `targetId`, `sceneId`, `kind`, `locale`, `audience`, `question`
  - `promptSystem`, `promptUser`
  - `allowedActions` (array)
- Response:
  - `text` (string)
  - `citations` (array of strings)
  - `suggestedActions` (array of `{ kind, label, payload }`)

## Content Sync API

### GET `/v1/content/targets`
- Query:
  - `sinceRevision` (optional long)
- Response:
  - `revision` (long)
  - `targets` (array)
  - `scenes` (array)
  - `recognitionRules` (array)
  - `mediaAssets` (array)

## Analytics Ingest API

### POST `/v1/analytics/events`
- Request:
  - `sessionId` (string)
  - `environment` (string)
  - `events` (array of `{ name, timestamp, attributes }`)
- Response:
  - `accepted` (int)
  - `rejected` (int)

## Session Payload

```json
{
  "accessToken": "jwt-or-opaque",
  "refreshToken": "opaque-refresh-token",
  "expiresAtEpochMs": 1735689600000,
  "accountEmail": "user@example.com",
  "accountDisplayName": "User Name",
  "accountFirstName": "User",
  "accountLastName": "Name",
  "accountBirthDate": "1998-01-01"
}
```
