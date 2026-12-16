package com.flipanddown.app.data

import android.content.Context
import androidx.room.*
import com.flipanddown.app.domain.*
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.*
import kotlinx.coroutines.flow.*

interface SessionRepository {
    val timer: StateFlow<Timer>

    fun publish(value: Timer)

    val sessions: Flow<List<Session>>

    suspend fun record(vararg rows: Session)

    suspend fun clear()
}

@Singleton
class LocalSessions @Inject constructor(@ApplicationContext context: Context) : SessionRepository {
    private val state = MutableStateFlow(Timer())
    override val timer = state.asStateFlow()

    override fun publish(value: Timer) {
        state.value = value
    }

    private val dao =
        Room.databaseBuilder(context, DatabaseStore::class.java, "history.db").build().history()
    override val sessions = dao.observe()

    override suspend fun record(vararg rows: Session) = dao.add(*rows)

    override suspend fun clear() = dao.clear()
}
