package app.teajudo.data.remote

import app.teajudo.data.auth.SessionStore
import app.teajudo.model.AppError
import app.teajudo.model.Page
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Route
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.IOException

val json = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
}

private fun retrofit(url: String, client: OkHttpClient) = Retrofit.Builder()
    .baseUrl(url)
    .client(client)
    .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
    .build()

class Network(url: String, store: SessionStore) {
    private val plain = OkHttpClient()
    val auth: AuthApi = retrofit(url, plain).create(AuthApi::class.java)
    val api: TeaApi = retrofit(
        url,
        plain.newBuilder()
            .addInterceptor(Interceptor { chain ->
                val token = store.session.value?.accessToken
                chain.proceed(
                    if (token == null) chain.request()
                    else chain.request().newBuilder().header("Authorization", "Bearer $token").build(),
                )
            })
            .authenticator(TokenAuthenticator(store, auth))
            .build(),
    ).create(TeaApi::class.java)
}

/** Renova o token uma única vez, mesmo com várias chamadas recebendo 401 juntas, e repete cada uma. */
private class TokenAuthenticator(private val store: SessionStore, private val auth: AuthApi) : Authenticator {
    override fun authenticate(route: Route?, response: okhttp3.Response): Request? {
        if (response.priorResponse != null) return null
        val used = response.request.header("Authorization")
        val session = synchronized(this) {
            val current = store.session.value ?: return null
            // Outra chamada já renovou enquanto esta esperava.
            if (used != "Bearer ${current.accessToken}") current
            else {
                val renewed = auth.refresh(RefreshBody(current.refreshToken)).execute()
                when {
                    renewed.isSuccessful -> store.replace(current, renewed.body()!!) ?: return null
                    renewed.code() == 401 || renewed.code() == 403 -> {
                        store.clear()
                        return null
                    }
                    // Falha passageira: não derruba a sessão.
                    else -> throw IOException("refresh ${renewed.code()}")
                }
            }
        }
        return response.request.newBuilder().header("Authorization", "Bearer ${session.accessToken}").build()
    }
}

/** Traduz qualquer falha de rede para [AppError]; o `detail` do problem+json é o que a tela mostra. */
suspend fun <T> call(block: suspend () -> T): T = try {
    block()
} catch (e: HttpException) {
    throw problem(e)
} catch (e: IOException) {
    throw AppError("Sem conexão com o servidor. Verifique a internet e tente de novo.")
} catch (e: SerializationException) {
    throw AppError("Resposta inesperada do servidor.")
}

/** Para as respostas sem corpo (204). */
suspend fun done(block: suspend () -> retrofit2.Response<Unit>) = call {
    val response = block()
    if (!response.isSuccessful) throw HttpException(response)
}

private fun problem(e: HttpException): AppError {
    val detail = runCatching {
        json.parseToJsonElement(e.response()!!.errorBody()!!.string()).jsonObject["detail"]!!.jsonPrimitive.content
    }.getOrNull()
    return AppError(
        detail ?: when (e.code()) {
            401 -> "Sua sessão expirou. Entre novamente."
            403 -> "Você não tem permissão para isso."
            404 -> "Não encontrado."
            429 -> "Muitas tentativas. Aguarde um pouco."
            else -> "O servidor não respondeu como esperado (${e.code()})."
        },
        e.code(),
    )
}

/** Junta todas as páginas de uma lista pequena que o app filtra localmente. */
// shortcut: teto de 20 páginas (1000 itens); acima disso o filtro precisa ir para o servidor.
suspend fun <T> allPages(fetch: suspend (String?) -> Page<T>): List<T> {
    val items = mutableListOf<T>()
    var cursor: String? = null
    var pages = 0
    do {
        val page = call { fetch(cursor) }
        items += page.items
        cursor = page.nextCursor
    } while (cursor != null && ++pages < 20)
    return items
}
