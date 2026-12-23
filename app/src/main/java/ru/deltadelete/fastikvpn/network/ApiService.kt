package ru.deltadelete.fastikvpn.network

import ru.deltadelete.fastikvpn.data.api.LoginResponse
import ru.deltadelete.fastikvpn.data.api.RegisterResponse

interface ApiService {
    suspend fun login(login: String, password: String, generateToken: Boolean = false): Result<LoginResponse>
    suspend fun login(token: String): Result<LoginResponse>
    suspend fun register(
        login: String,
        password: String,
        name: String,
        /** hex: 0xFFFFFF */
        color: UInt,
        registerCode: String,
    ): Result<RegisterResponse>
}