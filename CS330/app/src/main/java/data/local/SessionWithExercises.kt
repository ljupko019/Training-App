package data.local

import data.local.Exercise
import androidx.room.Embedded
import androidx.room.Junction
import androidx.room.Relation

data class SessionWithExercises(
    @Embedded val session: WorkoutSession,
    @Relation(
        parentColumn = "id",
        entityColumn = "id",
        associateBy = Junction(
            value = SessionExerciseCrossRef::class,
            parentColumn = "sessionId",
            entityColumn = "exerciseId"
        )
    )
    val exercises: List<Exercise>
)
