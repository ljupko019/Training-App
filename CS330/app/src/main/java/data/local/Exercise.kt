package data.local
import androidx.room.*
import kotlinx.serialization.Serializable

enum class MuscleGroup { CHEST, BACK, LEGS, SHOULDERS, ARMS }


@Serializable
@Entity(tableName = "exercises")
data class Exercise(
    @PrimaryKey val id: Long = 0,
    val name: String,
    val muscleGroup: MuscleGroup,
    val isBodyweight: Boolean = false,
    val sets: Int,
    val reps: Int,
    val imageUrl: String? = null
)
