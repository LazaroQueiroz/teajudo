package app.teajudo.data.remote

import app.teajudo.model.Chat
import app.teajudo.model.Comment
import app.teajudo.model.Message
import app.teajudo.model.Page
import app.teajudo.model.Place
import app.teajudo.model.Post
import app.teajudo.model.Professional
import app.teajudo.model.ReportTarget
import app.teajudo.model.Role
import app.teajudo.model.User
import kotlinx.serialization.Serializable
import retrofit2.Call
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.HTTP
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

@Serializable
data class Session(val accessToken: String, val refreshToken: String, val expiresIn: Int, val user: User)

@Serializable
data class RegisterBody(
    val name: String,
    val occupation: String,
    val email: String,
    val password: String,
    val role: Role,
    val consentVersion: String,
    val adult: Boolean,
)

@Serializable data class LoginBody(val email: String, val password: String)
@Serializable data class RefreshBody(val refreshToken: String)
@Serializable data class NotificationsBody(val notifications: Boolean)
@Serializable data class ProfessionalBody(val specialty: String, val council: String, val registry: String)
@Serializable data class PasswordBody(val password: String)
@Serializable data class NewPostBody(val title: String, val body: String)
@Serializable data class TextBody(val text: String)
@Serializable data class OpenChatBody(val professionalId: String)
@Serializable data class NewMessageBody(val clientId: String, val text: String)
@Serializable data class ReadBody(val messageId: String)
@Serializable data class ReportBody(val targetType: ReportTarget, val targetId: String, val reason: String)

/** Rotas públicas: cliente sem token e sem renovação. */
interface AuthApi {
    @POST("auth/register") suspend fun register(@Body body: RegisterBody): Session
    @POST("auth/login") suspend fun login(@Body body: LoginBody): Session
    @POST("auth/refresh") fun refresh(@Body body: RefreshBody): Call<Session>
    @POST("auth/logout") suspend fun logout(@Body body: RefreshBody): Response<Unit>
}

interface TeaApi {
    @GET("me") suspend fun me(): User
    @PATCH("me") suspend fun updateMe(@Body body: NotificationsBody): User
    @PUT("me/professional") suspend fun registerProfessional(@Body body: ProfessionalBody): User
    @HTTP(method = "DELETE", path = "me", hasBody = true) suspend fun deleteMe(@Body body: PasswordBody): Response<Unit>
    @GET("me/saved") suspend fun saved(@Query("cursor") cursor: String?): Page<Post>

    @GET("posts") suspend fun posts(@Query("q") q: String?, @Query("cursor") cursor: String?): Page<Post>
    @POST("posts") suspend fun publish(@Body body: NewPostBody): Post
    @GET("posts/{id}") suspend fun post(@Path("id") id: String): Post
    @PUT("posts/{id}/like") suspend fun like(@Path("id") id: String): Response<Unit>
    @DELETE("posts/{id}/like") suspend fun unlike(@Path("id") id: String): Response<Unit>
    @PUT("posts/{id}/save") suspend fun save(@Path("id") id: String): Response<Unit>
    @DELETE("posts/{id}/save") suspend fun unsave(@Path("id") id: String): Response<Unit>
    @GET("posts/{id}/comments") suspend fun comments(@Path("id") id: String, @Query("cursor") cursor: String?): Page<Comment>
    @POST("posts/{id}/comments") suspend fun comment(@Path("id") id: String, @Body body: TextBody): Comment

    @GET("chats?limit=50") suspend fun chats(@Query("cursor") cursor: String?): Page<Chat>
    @POST("chats") suspend fun openChat(@Body body: OpenChatBody): Chat
    @PUT("chats/{id}/membership") suspend fun join(@Path("id") id: String): Response<Unit>
    @DELETE("chats/{id}/membership") suspend fun leave(@Path("id") id: String): Response<Unit>
    @GET("chats/{id}/messages") suspend fun messages(@Path("id") id: String, @Query("cursor") cursor: String?): Page<Message>
    @POST("chats/{id}/messages") suspend fun send(@Path("id") id: String, @Body body: NewMessageBody): Message
    @PUT("chats/{id}/read") suspend fun read(@Path("id") id: String, @Body body: ReadBody): Response<Unit>

    @GET("places?limit=50") suspend fun places(@Query("cursor") cursor: String?): Page<Place>
    @GET("professionals?limit=50") suspend fun professionals(@Query("cursor") cursor: String?): Page<Professional>
    @GET("professionals/{id}") suspend fun professional(@Path("id") id: String): Professional

    @POST("reports") suspend fun report(@Body body: ReportBody): Response<Unit>
    @PUT("users/{id}/block") suspend fun block(@Path("id") id: String): Response<Unit>
}
