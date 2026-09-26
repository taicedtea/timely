package com.lanialab.timely.data

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver
import com.lanialab.timely.db.TimelyDatabase

actual class DatabaseDriverFactory {
    actual fun create(): SqlDriver =
        NativeSqliteDriver(TimelyDatabase.Schema, DATABASE_NAME)
}
