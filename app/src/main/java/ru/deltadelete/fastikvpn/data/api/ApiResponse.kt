package ru.deltadelete.fastikvpn.data.api

sealed class ApiResponse<T>(
    val ok: Boolean
) {
    data class Ok<T>(
        val result: T
    ) : ApiResponse<T>(true)

    data class Error<T>(
        val error: String
    ) : ApiResponse<T>(false)
}

data class LoginResponse(
    val nicename: String,
    val color: String,
    val subUrl: String,
    val token: String?,
)

class RegisterResponse