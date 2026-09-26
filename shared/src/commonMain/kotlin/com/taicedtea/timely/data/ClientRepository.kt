package com.taicedtea.timely.data

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import app.cash.sqldelight.coroutines.mapToOneOrNull
import com.taicedtea.timely.db.TimelyDatabase
import com.taicedtea.timely.model.Client
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlin.time.Clock

class ClientRepository(
    private val db: TimelyDatabase,
    private val clock: Clock,
    private val dispatcher: CoroutineDispatcher,
) {
    private val queries = db.clientQueries

    fun observeClients(): Flow<List<Client>> =
        queries.selectActive().asFlow().mapToList(dispatcher).map { rows -> rows.map { it.toModel() } }

    fun observeClient(id: Long): Flow<Client?> =
        queries.selectById(id).asFlow().mapToOneOrNull(dispatcher).map { it?.toModel() }

    suspend fun getClient(id: Long): Client? = withContext(dispatcher) {
        queries.selectById(id).executeAsOneOrNull()?.toModel()
    }

    suspend fun addClient(name: String, colorHex: String): Client = withContext(dispatcher) {
        val cleanName = requireName(name)
        val cleanColor = requireColorHex(colorHex)
        val id = queries.transactionWithResult {
            queries.insert(cleanName, cleanColor, clock.now().toEpochMilliseconds())
            queries.lastInsertedId().executeAsOne()
        }
        queries.selectById(id).executeAsOne().toModel()
    }

    suspend fun updateClient(id: Long, name: String, colorHex: String) = withContext(dispatcher) {
        queries.update(requireName(name), requireColorHex(colorHex), id)
    }

    /**
     * Permanently deletes the client with all of its jobs, sessions, and pauses.
     * This can't be undone; the UI confirms first.
     */
    suspend fun deleteClient(id: Long) = withContext(dispatcher) {
        db.transaction {
            db.pauseQueries.deleteByClient(id)
            db.timeEntryQueries.deleteByClient(id)
            db.jobQueries.deleteByClient(id)
            queries.delete(id)
        }
    }

    /** Archived clients disappear from lists but keep their history. */
    suspend fun setArchived(id: Long, archived: Boolean) = withContext(dispatcher) {
        queries.setArchived(archived.toFlag(), id)
    }
}

internal fun requireName(name: String): String =
    requireNotNull(name.cleaned()) { "Name can't be blank" }

private val colorHexPattern = Regex("^#[0-9A-Fa-f]{6}$")

/** Colors are stored as "#RRGGBB". */
internal fun requireColorHex(colorHex: String): String {
    val value = colorHex.trim().uppercase()
    require(colorHexPattern.matches(value)) { "Color must look like #RRGGBB, got \"$colorHex\"" }
    return value
}
