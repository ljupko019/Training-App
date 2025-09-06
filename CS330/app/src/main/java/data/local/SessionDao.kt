package data.local

import data.local.Exercise
import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SessionDao {

    @Insert
    suspend fun insertSession(entity: WorkoutSession): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLinks(links: List<SessionExerciseCrossRef>)

    @Transaction
    @Query("SELECT * FROM workout_sessions ORDER BY dateTime DESC")
    fun observeSessions(): Flow<List<SessionWithExercises>>

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE id = :id")
    suspend fun getSessionWithExercises(id: Long): SessionWithExercises

    @Query("SELECT * FROM exercises ORDER BY name")
    fun observeExercises(): kotlinx.coroutines.flow.Flow<List<Exercise>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertExercises(vararg ex: Exercise)

    @Delete
    suspend fun delete(session: WorkoutSession)

    @Query("DELETE FROM workout_sessions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Update
    suspend fun updateSession(session: WorkoutSession)

    @Transaction
    @Query("SELECT * FROM workout_sessions WHERE id = :id")
    fun observeSessionWithExercises(id: Long): Flow<SessionWithExercises>


    @Query("DELETE FROM session_exercises WHERE sessionId = :sessionId")
    suspend fun deleteLinksForSession(sessionId: Long)
}
