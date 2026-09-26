package com.taicedtea.timely.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.taicedtea.timely.db.TimelyDatabase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Real data exists on devices now, so every schema change must upgrade it in place. */
class MigrationTest {
    @Test
    fun version1DatabaseUpgradesWithoutLosingData() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        // The schema as shipped in version 1.
        listOf(
            "CREATE TABLE client (id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, name TEXT NOT NULL, colorHex TEXT NOT NULL, createdAt INTEGER NOT NULL, archived INTEGER NOT NULL DEFAULT 0)",
            "CREATE TABLE job (id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, clientId INTEGER NOT NULL REFERENCES client(id), name TEXT NOT NULL, description TEXT, colorHex TEXT NOT NULL, createdAt INTEGER NOT NULL, archived INTEGER NOT NULL DEFAULT 0)",
            "CREATE TABLE timeEntry (id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, jobId INTEGER REFERENCES job(id), startedAt INTEGER NOT NULL, endedAt INTEGER, notes TEXT, createdAt INTEGER NOT NULL)",
            "CREATE TABLE pause (id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT, entryId INTEGER NOT NULL REFERENCES timeEntry(id), pausedAt INTEGER NOT NULL, resumedAt INTEGER)",
            "INSERT INTO client (name, colorHex, createdAt) VALUES ('Totim', '#FFB186', 0)",
            "INSERT INTO job (clientId, name, colorHex, createdAt) VALUES (1, 'iOS App', '#FFB186', 0)",
            "INSERT INTO timeEntry (jobId, startedAt, endedAt, createdAt) VALUES (1, 0, 3600000, 0)",
        ).forEach { driver.execute(null, it, 0) }

        TimelyDatabase.Schema.migrate(driver, oldVersion = 1, newVersion = TimelyDatabase.Schema.version)

        val db = TimelyDatabase(driver)
        val job = db.jobQueries.selectById(1).executeAsOne()
        assertEquals("iOS App", job.name)
        assertNull(job.hiddenFromRecentAt)
        assertEquals(1, db.jobQueries.selectRecent(10).executeAsList().size)
        assertEquals(2L, TimelyDatabase.Schema.version)
    }
}
