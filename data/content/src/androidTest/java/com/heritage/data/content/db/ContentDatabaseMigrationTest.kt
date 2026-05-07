package com.heritage.data.content.db

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.heritage.data.content.di.ContentDatabaseModule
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

    private companion object {
        const val TEST_DB = "content-migration-test"
    }
}
