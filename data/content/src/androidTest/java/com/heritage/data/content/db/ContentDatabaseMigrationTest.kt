package com.heritage.data.content.db

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.heritage.data.content.di.ContentDatabaseModule
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ContentDatabaseMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        ContentDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    fun migrateFromFiveToSix_preservesSchema() {
        helper.createDatabase(TEST_DB, 5).apply {
            close()
        }

        helper.runMigrationsAndValidate(
            TEST_DB,
            6,
            true,
            *ContentDatabaseModule.contentMigrations()
        )
    }

    @Test
    fun migrateFromOneToSix_preservesSchema() {
        helper.createDatabase(TEST_DB, 1).apply {
            close()
        }

        helper.runMigrationsAndValidate(
            TEST_DB,
            6,
            true,
            *ContentDatabaseModule.contentMigrations()
        )
    }

    @Test
    fun migrateFromOneToSix_containsCoreTables() {
        helper.createDatabase(TEST_DB, 1).apply {
            close()
        }

        val migrated = helper.runMigrationsAndValidate(
            TEST_DB,
            6,
            true,
            *ContentDatabaseModule.contentMigrations()
        )

        val tableNames = migrated.readTableNames()
        assertTrue("targets" in tableNames)
        assertTrue("scenes" in tableNames)
        assertTrue("body_blocks" in tableNames)
        assertTrue("recognition_rules" in tableNames)
        assertTrue("media_assets" in tableNames)
        assertTrue("external_references" in tableNames)
        assertTrue("app_actions" in tableNames)
        assertTrue("reenactment_configs" in tableNames)
    }

    private fun SupportSQLiteDatabase.readTableNames(): Set<String> =
        query("SELECT name FROM sqlite_master WHERE type='table'")
            .use { cursor ->
                buildSet {
                    while (cursor.moveToNext()) {
                        add(cursor.getString(0))
                    }
                }
            }

    private companion object {
        const val TEST_DB = "content-migration-test"
    }
}
