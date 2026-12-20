package com.mitaoe.civicpulse.data.repository

import android.content.ContentResolver
import android.net.Uri
import android.provider.OpenableColumns
import com.google.gson.Gson
import com.mitaoe.civicpulse.data.local.TokenManager
import com.mitaoe.civicpulse.data.model.AnalyzeReportResponse
import com.mitaoe.civicpulse.data.model.ApiErrorResponse
import com.mitaoe.civicpulse.data.model.LoginRequest
import com.mitaoe.civicpulse.data.model.RegisterRequest
import com.mitaoe.civicpulse.data.model.ReportDto
import com.mitaoe.civicpulse.data.model.ReportListResponse
import com.mitaoe.civicpulse.data.model.UpdateStatusRequest
import com.mitaoe.civicpulse.data.model.UserDto
import com.mitaoe.civicpulse.data.remote.CivicPulseApi
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.Response
import java.io.IOException

sealed class ApiResult<out T> {
    data class Success<T>(val data: T) : ApiResult<T>()
    data class Error(val message: String, val code: Int? = null) : ApiResult<Nothing>()
}

class CivicPulseRepository(
    private val api: CivicPulseApi,
    private val tokenManager: TokenManager
) {
    private val gson = Gson()

    suspend fun register(name: String, email: String, password: String): ApiResult<UserDto> {
        return safeCall {
            val response = api.register(RegisterRequest(name.trim(), email.trim(), password))
            handleAuthResponse(response)
        }
    }

    suspend fun login(email: String, password: String): ApiResult<UserDto> {
        return safeCall {
            val response = api.login(LoginRequest(email.trim(), password))
            handleAuthResponse(response)
        }
    }

    suspend fun fetchCurrentUser(): ApiResult<UserDto> {
        return safeCall {
            val response = api.getMe()

            if (response.isSuccessful && response.body() != null) {
                val user = response.body()!!.user

                tokenManager.getToken()?.let {
                    tokenManager.saveSession(it, user)
                }

                ApiResult.Success(user)
            } else {
                if (response.code() == 401) {
                    tokenManager.clearSession()
                }

                ApiResult.Error(parseError(response), response.code())
            }
        }
    }

    suspend fun analyzeImage(contentResolver: ContentResolver, uri: Uri): ApiResult<AnalyzeReportResponse> {
        return safeCall {
            val part = buildValidatedImagePart(contentResolver, uri)
                ?: return@safeCall ApiResult.Error("Invalid image. Allowed: JPG, JPEG, PNG, WEBP under 5 MB.")
            val response = api.analyzeReportImage(part)
            if (response.isSuccessful && response.body() != null) {
                ApiResult.Success(response.body()!!)
            } else {
                ApiResult.Error(parseError(response), response.code())
            }
        }
    }

    suspend fun submitReport(
        contentResolver: ContentResolver,
        uri: Uri,
        category: String,
        aiSuggestedCategory: String?,
        description: String,
        location: String,
        latitude: Double?,
        longitude: Double?
    ): ApiResult<ReportDto> {
        return safeCall {
            val part = buildValidatedImagePart(contentResolver, uri)
                ?: return@safeCall ApiResult.Error("Invalid image. Allowed: JPG, JPEG, PNG, WEBP under 5 MB.")

            val textType = "text/plain".toMediaTypeOrNull()
            val response = api.createReport(
                category = category.toRequestBody(textType),
                aiSuggestedCategory = aiSuggestedCategory?.toRequestBody(textType),
                description = description.trim().toRequestBody(textType),
                location = location.trim().toRequestBody(textType),
                latitude = latitude?.toString()?.toRequestBody(textType),
                longitude = longitude?.toString()?.toRequestBody(textType),
                image = part
            )
            if (response.isSuccessful && response.body() != null) {
                ApiResult.Success(response.body()!!.report)
            } else {
                ApiResult.Error(parseError(response), response.code())
            }
        }
    }

    suspend fun getReports(
        status: String? = null,
        category: String? = null,
        search: String? = null
    ): ApiResult<ReportListResponse> {
        return safeCall {
            val response = api.getReports(status = status, category = category, search = search)
            if (response.isSuccessful && response.body() != null) {
                ApiResult.Success(response.body()!!)
            } else {
                ApiResult.Error(parseError(response), response.code())
            }
        }
    }

    suspend fun getReportDetail(reportId: String): ApiResult<ReportDto> {
        return safeCall {
            val response = api.getReportDetail(reportId)
            if (response.isSuccessful && response.body() != null) {
                ApiResult.Success(response.body()!!.report)
            } else {
                ApiResult.Error(parseError(response), response.code())
            }
        }
    }

    suspend fun updateReportStatus(reportId: String, status: String): ApiResult<ReportDto> {
        return safeCall {
            val response = api.updateReportStatus(reportId, UpdateStatusRequest(status))
            if (response.isSuccessful && response.body() != null) {
                ApiResult.Success(response.body()!!.report)
            } else {
                ApiResult.Error(parseError(response), response.code())
            }
        }
    }

    fun logout() {
        tokenManager.clearSession()
    }

    private fun handleAuthResponse(response: Response<com.mitaoe.civicpulse.data.model.AuthResponse>): ApiResult<UserDto> {
        val body = response.body()
        val token = body?.resolvedToken()
        val user = body?.user
        return if (response.isSuccessful && !token.isNullOrBlank() && user != null) {
            tokenManager.saveSession(token, user)
            ApiResult.Success(user)
        } else {
            ApiResult.Error(parseError(response), response.code())
        }
    }

    private fun buildValidatedImagePart(contentResolver: ContentResolver, uri: Uri): MultipartBody.Part? {
        val mime = contentResolver.getType(uri)?.lowercase() ?: "image/jpeg"
        val allowedMimes = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")
        if (mime !in allowedMimes) return null

        var fileName = "civic_issue.jpg"
        contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
            if (cursor.moveToFirst()) {
                if (nameIdx >= 0) fileName = cursor.getString(nameIdx) ?: fileName
                if (sizeIdx >= 0) {
                    val fileSize = cursor.getLong(sizeIdx)
                    if (fileSize > MAX_IMAGE_BYTES) return null
                }
            }
        }

        val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
        if (bytes.size > MAX_IMAGE_BYTES) return null

        val requestBody = bytes.toRequestBody(mime.toMediaTypeOrNull())
        return MultipartBody.Part.createFormData("image", fileName, requestBody)
    }

    private fun <T> parseError(response: Response<T>): String {
        val raw = response.errorBody()?.string()
        if (!raw.isNullOrBlank()) {
            runCatching {
                val parsed = gson.fromJson(raw, ApiErrorResponse::class.java)
                val msg = parsed.error ?: parsed.message
                if (!msg.isNullOrBlank()) return msg
            }
        }
        return when (response.code()) {
            400 -> "Invalid request. Please check the entered fields."
            401 -> "Session expired or invalid credentials. Please log in again."
            403 -> "Access denied. Administrator permissions required."
            404 -> "Requested record was not found."
            413 -> "Image exceeds the 5 MB upload limit."
            in 500..599 -> "Server error (${response.code()}). Please try again shortly."
            else -> "Request failed (${response.code()})."
        }
    }

    private inline fun <T> safeCall(block: () -> ApiResult<T>): ApiResult<T> {
        return try {
            block()
        } catch (e: IOException) {
            ApiResult.Error("Network unavailable or server timed out. Check your internet connection.")
        } catch (e: Exception) {
            ApiResult.Error(e.localizedMessage ?: "Unexpected error occurred.")
        }
    }

    companion object {
        private const val MAX_IMAGE_BYTES = 5 * 1024 * 1024 // 5 MB
    }
}
