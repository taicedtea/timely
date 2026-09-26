package com.lanialab.timely.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.lanialab.timely.db.TimelyDatabase

actual fun createTestDatabase(): TimelyDatabase {
    val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
    TimelyDatabase.Schema.create(driver)
    return TimelyDatabase(driver)
}
