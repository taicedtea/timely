package com.taicedtea.timely.data

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.taicedtea.timely.db.TimelyDatabase

/** The JVM target only exists for tests, so this is an in-memory database. */
actual class DatabaseDriverFactory {
    actual fun create(): SqlDriver =
        JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { TimelyDatabase.Schema.create(it) }
}
