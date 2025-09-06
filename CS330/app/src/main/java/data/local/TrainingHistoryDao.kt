package data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface TrainingHistoryDao {
    @Insert
    suspend fun insert(history: TrainingHistory)

    @Query("SELECT * FROM training_history ORDER BY date DESC")
    fun getAll(): Flow<List<TrainingHistory>>
}
