package ui.screens.session

import data.local.Exercise
import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import data.db.ExerciseApiService
import data.local.AppDatabase
import data.local.MuscleGroup
import data.local.SessionExerciseCrossRef
import data.local.SessionWithExercises
import data.local.TrainingHistory
import data.local.WorkoutSession
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * ViewModel za rad sa Workout Session-ima i njihovim vezbama.
 * Oslanja se direktno na Room DAO (bez Hilt-a za sada).
 */
class SessionViewModel(app: Application) : AndroidViewModel(app) {

    private val dao = AppDatabase.get(app).sessionDao()
    private val historyDao = AppDatabase.get(app).trainingHistoryDao()

    /** Istorija svih sesija sa vežbama (sort DESC po datumu – u DAO upitu). */
    val sessions: StateFlow<List<SessionWithExercises>> =
        dao.observeSessions()
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val exercises: StateFlow<List<Exercise>> =
        dao.observeExercises()
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    val history: StateFlow<List<TrainingHistory>> =
        historyDao.getAll()
            .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    private val _apiExercises = MutableStateFlow<List<Exercise>>(emptyList())
    val apiExercises: StateFlow<List<Exercise>> = _apiExercises


    /**
     * Kreira novu sesiju i povezuje je sa izabranim vežbama po zadatom redosledu.
     * @param exerciseIdsInOrder lista ID-jeva vežbi u redosledu izvođenja (0..n-1)
     * @param onCreated callback sa ID-em novokreirane sesije (npr. za navigaciju)
     */
    fun createSessionWithExercises(
        exerciseIdsInOrder: List<Long>,
        title: String,
        onCreated: (Long) -> Unit = {}
    ) {
        viewModelScope.launch {
            val sessionId = dao.insertSession(
                WorkoutSession(
                    title = title,
                    dateTime = System.currentTimeMillis(),
                )
            )

            val links = exerciseIdsInOrder.mapIndexed { index, exId ->
                SessionExerciseCrossRef(
                    sessionId = sessionId,
                    exerciseId = exId,
                    order = index
                )
            }
            dao.insertLinks(links)

            onCreated(sessionId)
        }
    }

    /**
     * Učitaj jednu sesiju sa vežbama (za detalje/prikaz jedne po jedne vežbe).
     */
    suspend fun getSession(sessionId: Long): SessionWithExercises =
        dao.getSessionWithExercises(sessionId)

   /* fun seedDefaultExercisesIfEmpty() {
        viewModelScope.launch {
            if (dao.observeExercises().first().isEmpty()) {
                dao.insertExercises(
                    Exercise(name = "Bench Press", muscleGroup = MuscleGroup.CHEST),
                    Exercise(name = "Incline Bench", muscleGroup = MuscleGroup.CHEST),
                    Exercise(name = "Squat", muscleGroup = MuscleGroup.LEGS),
                    Exercise(name = "Deadlift", muscleGroup = MuscleGroup.BACK),
                    Exercise(name = "Overhead Press", muscleGroup = MuscleGroup.SHOULDERS),
                    Exercise(name = "Plank", muscleGroup = MuscleGroup.CORE)
                )
            }
        }
    }*/

    fun deleteSession(id: Long) {
        viewModelScope.launch {
            dao.deleteById(id)
        }
    }

    fun updateSession(
        id: Long,
        newTitle: String,
        newExerciseIdsInOrder: List<Long>
    ) {
        viewModelScope.launch {
            val current = dao.getSessionWithExercises(id).session
            val updated = current.copy(
                title = newTitle,
            )
            dao.updateSession(updated)

            dao.deleteLinksForSession(id)

            val newLinks = newExerciseIdsInOrder.mapIndexed { index, exId ->
                SessionExerciseCrossRef(
                    sessionId = id,
                    exerciseId = exId,
                    order = index
                )
            }
            dao.insertLinks(newLinks)
        }
    }

    fun observeSession(id: Long): Flow<SessionWithExercises> {
        return dao.observeSessionWithExercises(id)
    }

    fun fetchExercisesFromApi() {
        viewModelScope.launch {
            try {
                val exercises = ExerciseApiService.api.getExercises()
                Log.d("API_TEST", "Fetched: $exercises")
                _apiExercises.value = exercises
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    fun syncExercisesToRoom(exercises: List<Exercise>) {
        viewModelScope.launch {
            if (exercises.isNotEmpty()) {
                dao.insertExercises(*exercises.toTypedArray())
            }
        }
    }

    fun logTraining(sessionId: Long) {
        viewModelScope.launch {
            historyDao.insert(
                TrainingHistory(sessionId = sessionId)
            )
        }
    }
}
