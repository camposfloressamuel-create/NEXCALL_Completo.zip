package com.nexcall.app.data.remote

import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Query

data class RemotePhoneNumberDto(
    @SerializedName("normalized_number") val normalizedNumber: String,
    @SerializedName("country_code") val countryCode: String? = "CO",
    @SerializedName("category") val category: String? = "INSUFFICIENT_INFO",
    @SerializedName("risk_score") val riskScore: Int = 0,
    @SerializedName("confidence") val confidence: Double = 0.0,
    @SerializedName("reputation_label") val reputationLabel: String? = null,
    @SerializedName("total_reports") val totalReports: Int = 0,
    @SerializedName("recent_reports") val recentReports: Int = 0,
    @SerializedName("confirmed_reports") val confirmedReports: Int = 0,
    @SerializedName("rejected_reports") val rejectedReports: Int = 0,
    @SerializedName("verification_status") val verificationStatus: String? = "UNVERIFIED",
    @SerializedName("business_name") val businessName: String? = null,
    @SerializedName("last_activity_at") val lastActivityAt: String? = null
)

data class RemoteReportDto(
    @SerializedName("id") val id: String,
    @SerializedName("normalized_number") val normalizedNumber: String,
    @SerializedName("category") val category: String,
    @SerializedName("comment") val comment: String? = "",
    @SerializedName("status") val status: String? = "APPROVED",
    @SerializedName("created_at") val createdAt: String? = null
)

data class SubmitReportRpcRequest(
    @SerializedName("p_normalized_number") val normalizedNumber: String,
    @SerializedName("p_country_code") val countryCode: String,
    @SerializedName("p_category") val category: String,
    @SerializedName("p_comment") val comment: String,
    @SerializedName("p_is_dispute") val isDispute: Boolean = false
)

data class RemoteBusinessDto(
    @SerializedName("id") val id: String,
    @SerializedName("trade_name") val tradeName: String,
    @SerializedName("normalized_number") val normalizedNumber: String,
    @SerializedName("category") val category: String,
    @SerializedName("description") val description: String? = "",
    @SerializedName("website") val website: String? = null,
    @SerializedName("schedule") val schedule: String? = null,
    @SerializedName("verification_status") val verificationStatus: String? = "UNVERIFIED"
)

data class CreateBusinessRequest(
    @SerializedName("trade_name") val tradeName: String,
    @SerializedName("normalized_number") val normalizedNumber: String,
    @SerializedName("category") val category: String,
    @SerializedName("description") val description: String,
    @SerializedName("website") val website: String?,
    @SerializedName("schedule") val schedule: String?
)

data class AuthCredentialsRequest(
    @SerializedName("email") val email: String,
    @SerializedName("password") val password: String
)

data class AuthUserDto(
    @SerializedName("id") val id: String,
    @SerializedName("email") val email: String?
)

data class AuthResponseDto(
    @SerializedName("access_token") val accessToken: String? = null,
    @SerializedName("user") val user: AuthUserDto? = null
)

interface SupabaseApi {

    @GET("rest/v1/phone_numbers")
    suspend fun lookupNumber(
        @Query("normalized_number") eqFilter: String,
        @Query("select") select: String = "*"
    ): Response<List<RemotePhoneNumberDto>>

    @GET("rest/v1/reports")
    suspend fun getApprovedReports(
        @Query("normalized_number") eqFilter: String,
        @Query("status") statusFilter: String = "eq.APPROVED",
        @Query("order") order: String = "created_at.desc",
        @Query("limit") limit: Int = 20
    ): Response<List<RemoteReportDto>>

    @POST("rest/v1/rpc/submit_report_safe")
    suspend fun submitReport(
        @Header("Authorization") bearerToken: String,
        @Body request: SubmitReportRpcRequest
    ): Response<Map<String, Any>>

    @GET("rest/v1/businesses")
    suspend fun getBusinesses(
        @Query("select") select: String = "*",
        @Query("order") order: String = "verification_status.asc,trade_name.asc",
        @Query("limit") limit: Int = 100
    ): Response<List<RemoteBusinessDto>>

    @POST("rest/v1/businesses")
    suspend fun submitBusiness(
        @Header("Authorization") bearerToken: String,
        @Body request: CreateBusinessRequest
    ): Response<Unit>

    @POST("auth/v1/token?grant_type=password")
    suspend fun signInWithPassword(
        @Body credentials: AuthCredentialsRequest
    ): Response<AuthResponseDto>

    @POST("auth/v1/signup")
    suspend fun signUp(
        @Body credentials: AuthCredentialsRequest
    ): Response<AuthResponseDto>

    @POST("rest/v1/rpc/request_account_deletion")
    suspend fun requestAccountDeletion(
        @Header("Authorization") bearerToken: String
    ): Response<Unit>
}
