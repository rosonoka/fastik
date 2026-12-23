package ru.deltadelete.fastikvpn.data.api

import kotlinx.serialization.DeserializationStrategy
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonContentPolymorphicSerializer
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.boolean
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.reflect.KClass

@Serializable(with = ApiResponseSerializer::class)
sealed class ApiResponse<T> {
    abstract val ok: Boolean
    @Serializable
    data class Ok<T>(
        val result: T
    ) : ApiResponse<T>() {
        override val ok: Boolean = true
    }

    @Serializable
    data class Empty<T>(
        override val ok: Boolean
    ) : ApiResponse<T>()

    @Serializable
    data class Error<T>(
        val error: String
    ) : ApiResponse<T>() {
        override val ok: Boolean = false
    }
}

class ApiResponseSerializer<T>(
    private val dataSerializer: KSerializer<T>
) : JsonContentPolymorphicSerializer<ApiResponse<T>>(baseClass = baseClass()) {
    override fun selectDeserializer(element: JsonElement): DeserializationStrategy<ApiResponse<T>> {
        val jsonObject = element.jsonObject
        val okValue = jsonObject["ok"]?.jsonPrimitive?.booleanOrNull
        return when {
            "result" in jsonObject -> ApiResponse.Ok.serializer(dataSerializer)
            "error" in jsonObject -> ApiResponse.Error.serializer(dataSerializer)
            okValue != null -> ApiResponse.Empty.serializer(dataSerializer)
            else -> throw IllegalArgumentException("JSON must contain either 'result' or 'error' field: $jsonObject")
        }
    }

    companion object {
        @Suppress("UNCHECKED_CAST")
        private fun <T> baseClass(): KClass<ApiResponse<T>> =
            ApiResponse::class as KClass<ApiResponse<T>>
    }
}

@Serializable
data class LoginResponse(
    val name: String,
    val color: String,
    val role: String,
    val created: String,
    val pfpExists: Boolean,
    val subUrl: String,
    val token: String? = null,
)

@Serializable
class RegisterResponse