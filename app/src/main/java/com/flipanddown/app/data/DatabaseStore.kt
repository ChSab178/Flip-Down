package com.flipanddown.app.data

import androidx.room.*
import com.flipanddown.app.domain.*
import kotlinx.coroutines.flow.*

@Dao
interface History {
    @Query("SELECT * FROM Session ORDER BY endedAt DESC") fun observe(): Flow<List<Session>>

    @Insert(onConflict = OnConflictStrategy.IGNORE) suspend fun add(vararg rows: Session)

    @Query("DELETE FROM Session") suspend fun clear()
}

@Database(entities = [Session::class], version = 1, exportSchema = false)
abstract class DatabaseStore : RoomDatabase() {
    abstract fun history(): History
}
