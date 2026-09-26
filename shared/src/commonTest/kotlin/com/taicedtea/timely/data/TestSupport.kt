package com.taicedtea.timely.data

import com.taicedtea.timely.db.TimelyDatabase
import kotlinx.coroutines.Dispatchers
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Instant

/** A fresh, empty in-memory database. */
expect fun createTestDatabase(): TimelyDatabase

/** A clock the test moves by hand. */
class FakeClock(var now: Instant = Instant.parse("2026-08-24T15:20:00Z")) : Clock {
    override fun now(): Instant = now
    fun advance(by: Duration) { now += by }
}

/** All three repositories on one fresh database and one fake clock. */
class TestGraph {
    val clock = FakeClock()
    val db = createTestDatabase()
    val clients = ClientRepository(db, clock, Dispatchers.Unconfined)
    val jobs = JobRepository(db, clock, Dispatchers.Unconfined)
    val timer = TimerRepository(db, clock, Dispatchers.Unconfined)
}
