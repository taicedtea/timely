package com.taicedtea.timely.data

import app.cash.sqldelight.db.SqlDriver
import com.taicedtea.timely.db.TimelyDatabase

/** Each platform opens the SQLite file its own way. */
expect class DatabaseDriverFactory {
    fun create(): SqlDriver
}

internal const val DATABASE_NAME = "timely.db"

fun createDatabase(driverFactory: DatabaseDriverFactory): TimelyDatabase =
    TimelyDatabase(driverFactory.create())
