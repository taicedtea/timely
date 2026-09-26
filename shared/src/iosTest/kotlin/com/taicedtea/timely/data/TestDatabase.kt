package com.taicedtea.timely.data

import app.cash.sqldelight.driver.native.inMemoryDriver
import com.taicedtea.timely.db.TimelyDatabase

actual fun createTestDatabase(): TimelyDatabase =
    TimelyDatabase(inMemoryDriver(TimelyDatabase.Schema))
