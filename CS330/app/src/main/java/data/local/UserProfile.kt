package data.local

data class UserProfile(
    val firstName: String = "",
    val lastName: String = "",
    val height: Int = 0,   // cm
    val weight: Int = 0,   // kg
    val email: String = "",
    val photoUrl: String = ""
)
