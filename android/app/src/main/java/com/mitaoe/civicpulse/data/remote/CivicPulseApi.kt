package com.mitaoe.civicpulse.data.remote

import com.mitaoe.civicpulse.data.model.AnalyzeReportResponse
import com.mitaoe.civicpulse.data.model.AuthResponse
import com.mitaoe.civicpulse.data.model.HealthResponse
import com.mitaoe.civicpulse.data.model.LoginRequest
import com.mitaoe.civicpulse.data.model.RegisterRequest
import com.mitaoe.civicpulse.data.model.ReportListResponse
import com.mitaoe.civicpulse.data.model.SingleReportResponse
import com.mitaoe.civicpulse.data.model.UpdateStatusRequest
import com.mitaoe.civicpulse.data.model.CurrentUserResponse
import com.mitaoe.civicpulse.data.model.UserDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

interface CivicPulseApi {

    @GET("api/v1/health")
    suspend fun checkHealth(): Response<HealthResponse>

    @POST("api/v1/auth/register")
    suspend fun register(@Body request: RegisterRequest): Response<AuthResponse>

    @POST("api/v1/auth/login")
    suspend fun login(@Body request: LoginRequest): Response<AuthResponse>

    @GET("api/v1/auth/me")
    suspend fun getMe(): Response<CurrentUserResponse>

    @Multipart
    @POST("api/v1/reports/analyze")
    suspend fun analyzeReportImage(
        @Part image: MultipartBody.Part
    ): Response<AnalyzeReportResponse>

    @Multipart
    @POST("api/v1/reports")
    suspend fun createReport(
        @Part("category") category: RequestBody,
        @Part("ai_suggested_category") aiSuggestedCategory: RequestBody?,
        @Part("description") description: RequestBody,
        @Part("location") location: RequestBody,
        @Part("latitude") latitude: RequestBody?,
        @Part("longitude") longitude: RequestBody?,
        @Part image: MultipartBody.Part
    ): Response<SingleReportResponse>

    @GET("api/v1/reports")
    suspend fun getReports(
        @Query("status") status: String? = null,
        @Query("category") category: String? = null,
        @Query("search") search: String? = null
    ): Response<ReportListResponse>

    @GET("api/v1/reports/{report_id}")
    suspend fun getReportDetail(
        @Path("report_id") reportId: String
    ): Response<SingleReportResponse>

    @PATCH("api/v1/reports/{report_id}/status")
    suspend fun updateReportStatus(
        @Path("report_id") reportId: String,
        @Body body: UpdateStatusRequest
    ): Response<SingleReportResponse>
}
