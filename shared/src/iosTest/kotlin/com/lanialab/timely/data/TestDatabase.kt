package com.lanialab.timely.data

import app.cash.sqldelight.driver.native.inMemoryDriver
import com.lanialab.timely.db.TimelyDatabase

actual fun createTestDatabase(): TimelyDatabase =
    TimelyDatabase(inMemoryDriver(TimelyDatabase.Schema))
