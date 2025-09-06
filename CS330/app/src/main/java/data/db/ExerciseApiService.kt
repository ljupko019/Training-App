package data.db

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object ExerciseApiService {
    private val retrofit = Retrofit.Builder()
        .baseUrl("http://10.0.2.2:3000/")
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    val api: ExerciseApi = retrofit.create(ExerciseApi::class.java)
}

