package data.local

import data.local.Exercise
import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WorkoutSession::class,
        Exercise::class,
        SessionExerciseCrossRef::class,
    TrainingHistory::class
    ],
    version = 6,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
    abstract  fun trainingHistoryDao(): TrainingHistoryDao
    companion object {
        @Volatile private var INSTANCE: AppDatabase? = null
        fun get(context: Context): AppDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "training.db"
                ).fallbackToDestructiveMigration().build().also { INSTANCE = it }
            }
    }
}
