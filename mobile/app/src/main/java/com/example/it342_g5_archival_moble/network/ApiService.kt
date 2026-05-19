package com.example.it342_g5_archival_mobile.network

import retrofit2.Response
import retrofit2.http.*

// ── Auth ─────────────────────────────────────────────────
data class AuthRequest(val name: String? = null, val email: String, val password: String)
data class ApiResponse(val success: Boolean, val message: String)

// ── User ─────────────────────────────────────────────────
data class UserData(val id: Long, val name: String, val email: String)
data class MeResponse(val success: Boolean, val message: String, val data: UserData?)

// ── Expenses ─────────────────────────────────────────────
data class Expense(
    val id: Long,
    val description: String,
    val amount: Double,
    val date: String,
    val type: String,
    val category: String,
    val categoryId: Long,
    val groupId: Long,
    val groupName: String,
    val addedBy: String
)

data class ExpenseRequest(
    val description: String,
    val amount: Double,
    val date: String,
    val categoryId: Long?,
    val type: String,
    val groupId: Long?
)

data class ExpenseListResponse(val success: Boolean, val message: String, val data: List<Expense>?)

// ── Categories ───────────────────────────────────────────
data class Category(val id: Long, val name: String, val custom: Boolean)
data class CategoryListResponse(val success: Boolean, val message: String, val data: List<Category>?)
data class CategoryRequest(val name: String)

// ── Groups ───────────────────────────────────────────────
data class Group(
    val id: Long,
    val name: String,
    val createdBy: String,
    val memberCount: Int,
    val createdAt: String
)

data class GroupMember(val id: Long, val name: String, val email: String)

data class GroupDetail(
    val id: Long,
    val name: String,
    val createdBy: String,
    val createdAt: String,
    val members: List<GroupMember>
)

data class GroupRequest(val name: String)
data class GroupListResponse(val success: Boolean, val message: String, val data: List<Group>?)
data class GroupDetailResponse(val success: Boolean, val message: String, val data: GroupDetail?)
data class GroupCreateResponse(val success: Boolean, val message: String, val data: Map<String, Long>?)

// ── Invites ──────────────────────────────────────────────
data class Invite(
    val id: Long,
    val groupId: Long,
    val groupName: String,
    val invitedBy: String,
    val createdAt: String
)

data class InviteListResponse(val success: Boolean, val message: String, val data: List<Invite>?)
data class InviteMemberRequest(val email: String)

interface ApiService {

    // Auth
    @POST("/api/auth/register")
    suspend fun register(@Body request: AuthRequest): Response<ApiResponse>

    @POST("/api/auth/login")
    suspend fun login(@Body request: AuthRequest): Response<ApiResponse>

    @POST("/api/auth/logout")
    suspend fun logout(): Response<ApiResponse>

    // User
    @GET("/api/user/me")
    suspend fun getMe(): Response<MeResponse>

    // Expenses
    @GET("/api/expenses")
    suspend fun getExpenses(): Response<ExpenseListResponse>

    @POST("/api/expenses")
    suspend fun addExpense(@Body request: ExpenseRequest): Response<ApiResponse>

    @PUT("/api/expenses/{id}")
    suspend fun updateExpense(@Path("id") id: Long, @Body request: ExpenseRequest): Response<ApiResponse>

    @DELETE("/api/expenses/{id}")
    suspend fun deleteExpense(@Path("id") id: Long): Response<ApiResponse>

    // Categories
    @GET("/api/categories")
    suspend fun getCategories(): Response<CategoryListResponse>

    @POST("/api/categories")
    suspend fun createCategory(@Body request: CategoryRequest): Response<ApiResponse>

    // Groups
    @GET("/api/groups")
    suspend fun getGroups(): Response<GroupListResponse>

    @POST("/api/groups")
    suspend fun createGroup(@Body request: GroupRequest): Response<GroupCreateResponse>

    @GET("/api/groups/{id}")
    suspend fun getGroupDetail(@Path("id") id: Long): Response<GroupDetailResponse>

    @PUT("/api/groups/{id}")
    suspend fun updateGroup(@Path("id") id: Long, @Body request: GroupRequest): Response<ApiResponse>

    @DELETE("/api/groups/{id}")
    suspend fun deleteGroup(@Path("id") id: Long): Response<ApiResponse>

    @POST("/api/groups/{id}/invite")
    suspend fun inviteMember(@Path("id") id: Long, @Body request: InviteMemberRequest): Response<ApiResponse>

    @DELETE("/api/groups/{id}/members/{userId}")
    suspend fun removeMember(@Path("id") id: Long, @Path("userId") userId: Long): Response<ApiResponse>

    @DELETE("/api/groups/{id}/leave")
    suspend fun leaveGroup(@Path("id") id: Long): Response<ApiResponse>

    // Invites
    @GET("/api/groups/invites")
    suspend fun getInvites(): Response<InviteListResponse>

    @POST("/api/groups/invites/{inviteId}/respond")
    suspend fun respondToInvite(
        @Path("inviteId") inviteId: Long,
        @Query("action") action: String
    ): Response<ApiResponse>
}