package com.mitaoe.civicpulse.data.model

import com.google.gson.annotations.SerializedName

data class HealthResponse(
    val status: String,
    val service: String? = null,
    val model: String? = null
)

data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class UserDto(
    val id: String,
    val name: String,
    val email: String,
    val role: String // "citizen" or "admin"
)

data class CurrentUserResponse(
    val status: String? = null,
    val user: UserDto
)
data class AuthResponse(
    @SerializedName("access_token") val accessToken: String? = null,
    val token: String? = null,
    val user: UserDto? = null,
    val message: String? = null
) {
    fun resolvedToken(): String? = accessToken ?: token
}

data class DetectionBox(
    val label: String,
    val confidence: Double? = null,
    // Normalized [x1, y1, x2, y2] in 0f..1f range returned by backend
    val bbox: List<Float>? = null
)

data class AnalyzeReportResponse(
    @SerializedName("suggested_category") val suggestedCategory: String,
    @SerializedName("detection_count") val detectionCount: Int,
    val detections: List<DetectionBox> = emptyList(),
    @SerializedName("analysis_completed") val analysisCompleted: Boolean = true,
    val message: String? = null
)

data class ReportDto(
    val id: String,
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName("reporter_name") val reporterName: String? = null,
    val category: String,
    @SerializedName("ai_suggested_category") val aiSuggestedCategory: String? = null,
    val description: String,
    val location: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val status: String, // "pending", "in_progress", "resolved"
    val priority: String = "medium",
    @SerializedName("image_path") val imagePath: String? = null,
    @SerializedName("image_url") val imageUrl: String? = null,
    @SerializedName("created_at") val createdAt: String? = null,
    @SerializedName("updated_at") val updatedAt: String? = null
)

data class ReportListResponse(
    val reports: List<ReportDto> = emptyList(),
    val summary: ReportSummaryDto? = null
)

data class ReportSummaryDto(
    val total: Int = 0,
    val pending: Int = 0,
    @SerializedName("in_progress") val inProgress: Int = 0,
    val resolved: Int = 0
)

data class SingleReportResponse(
    val report: ReportDto,
    val message: String? = null
)

data class UpdateStatusRequest(
    val status: String
)

data class ApiErrorResponse(
    val error: String? = null,
    val message: String? = null
)
