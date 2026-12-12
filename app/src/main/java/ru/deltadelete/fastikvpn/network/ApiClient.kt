package ru.deltadelete.fastikvpn.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.UserAgent
import io.ktor.client.request.header
import io.ktor.client.request.host
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.HttpStatusCode
import io.ktor.http.URLProtocol
import io.ktor.http.path
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import ru.deltadelete.fastikvpn.data.api.ApiResponse
import ru.deltadelete.fastikvpn.data.api.LoginResponse
import ru.deltadelete.fastikvpn.data.api.RegisterResponse
import java.security.MessageDigest
import javax.inject.Inject


class ApiClient @Inject constructor(
    private val client: HttpClient
) : ApiService {
    companion object {
        @JvmStatic
        val HOST = "bpfeakqb8wea.shares.zrok.io"
    }

    override suspend fun login(
        login: String,
        password: String,
        generateToken: Boolean
    ): Result<LoginResponse> {
        val payload = buildJsonObject {
            put("login", login)
            put("password", hashPassword(password))
            put("generateToken", generateToken)
        }
        val resp = client.post {
            url {
                protocol = URLProtocol.HTTPS
                host = HOST
                path("login")
            }
            setBody(payload)
        }
        if (resp.status != HttpStatusCode.OK) {
            return Result.failure(Exception("Сервер вернул не 200 OK"))
        }
        val body: ApiResponse<LoginResponse> = resp.body()
        return when (body) {
            is ApiResponse.Ok if (body.ok) -> {
                Result.success(body.result)
            }

            is ApiResponse.Error if (!body.ok) -> {
                Result.failure(Exception("Ошибка авторизации: ${body.error}"))
            }

            else -> {
                Result.failure(IllegalStateException("Набор полей ответа не совпадает с прогнозируемым на основе поля `ok`"))
            }
        }
    }

    override suspend fun login(token: String): Result<LoginResponse> {
        val resp = client.post {
            header("Authorization", "Bearer $token")
            url {
                protocol = URLProtocol.HTTPS
                host = HOST
                path("login")
            }
        }
        if (resp.status != HttpStatusCode.OK) {
            return Result.failure(Exception("Сервер вернул не 200 OK"))
        }
        val body: ApiResponse<LoginResponse> = resp.body()
        return when (body) {
            is ApiResponse.Ok if (body.ok) -> {
                Result.success(body.result)
            }

            is ApiResponse.Error if (!body.ok) -> {
                Result.failure(Exception("Ошибка авторизации: ${body.error}"))
            }

            else -> {
                Result.failure(IllegalStateException("Набор полей ответа не совпадает с прогнозируемым на основе поля `ok`"))
            }
        }
    }

    override suspend fun register(
        login: String,
        password: String,
        nicename: String,
        color: UInt,
        registerCode: String,
    ): Result<RegisterResponse> {
        val payload = buildJsonObject {
            put("login", login)
            put("password", hashPassword(password))
            put("nicename", nicename)
            put("color", color.toString(16))
            put("registerCode", registerCode)
        }
        val resp = client.post {
            url {
                protocol = URLProtocol.HTTPS
                host = HOST
                path("register")
            }
            setBody(payload)
        }
        if (resp.status != HttpStatusCode.OK) {
            return Result.failure(Exception("Сервер вернул не 200 OK"))
        }
        val body: ApiResponse<RegisterResponse> = resp.body()
        return when (body) {
            is ApiResponse.Ok if (body.ok) -> {
                Result.success(body.result)
            }

            is ApiResponse.Error if (!body.ok) -> {
                Result.failure(Exception("Ошибка авторизации: ${body.error}"))
            }

            else -> {
                Result.failure(IllegalStateException("Набор полей ответа не совпадает с прогнозируемым на основе поля `ok`"))
            }
        }
    }

    private fun hashPassword(input: String): String {
        val digest = MessageDigest.getInstance("SHA-512")
        val hashBytes = digest.digest("${input}FASTIKVPN :3".toByteArray(Charsets.UTF_8))
        return hashBytes.toHexString()
    }
}