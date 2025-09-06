package data.db

import data.local.Exercise
import retrofit2.http.*

interface ExerciseApi {
    @GET("exercises")
    suspend fun getExercises(): List<Exercise>

    @GET("exercises/{id}")
    suspend fun getExercise(@Path("id") id: Long): Exercise

    @POST("exercises")
    suspend fun addExercise(@Body exercise: Exercise): Exercise

    @PUT("exercises/{id}")
    suspend fun updateExercise(@Path("id") id: Long, @Body exercise: Exercise): Exercise

    @DELETE("exercises/{id}")
    suspend fun deleteExercise(@Path("id") id: Long)
}

