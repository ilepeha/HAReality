# Database Guide

Back to [Documentation Index](./index.md)

## Database Technology

- Local database: Room (`androidx.room`)
- Database class: `ContentDatabase`
- File name: `heritage_content.db`
- Version: `6`
- Schema export: enabled (`exportSchema = true`)

## Schema Root

`data/content/src/main/java/com/heritage/data/content/db/ContentDatabase.kt`

Entities declared:

- `TargetEntity`
- `SceneEntity`
- `BodyBlockEntity`
- `RecognitionRuleEntity`
- `MediaAssetEntity`
- `ExternalReferenceEntity`
- `AppActionEntity`
- `ReenactmentConfigEntity`

## Migrations

Migration chain is registered in:

`data/content/src/main/java/com/heritage/data/content/di/ContentDataModule.kt`

Current sequence:

- `1 -> 2`
- `2 -> 3`
- `3 -> 4`
- `4 -> 5`
- `5 -> 6`

## Exported Schemas

Room JSON schemas are under:

- `data/content/schemas/com.heritage.data.content.db.ContentDatabase/`

## Operational Notes

- Repository seeding/content logic lives in `data/content/seed`.
- Database migration instrumentation coverage exists in:
  - `data/content/src/androidTest/java/com/heritage/data/content/db/ContentDatabaseMigrationTest.kt`

## To Be Confirmed

- Database backup/restore policy for production users.
- Long-term migration policy across major app versions.
