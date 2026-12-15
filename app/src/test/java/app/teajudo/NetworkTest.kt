package app.teajudo

import app.teajudo.data.auth.Disk
import app.teajudo.data.auth.SessionStore
import app.teajudo.data.remote.LoginBody
import app.teajudo.data.remote.Network
import app.teajudo.data.remote.PasswordBody
import app.teajudo.data.remote.ReportBody
import app.teajudo.data.remote.Session
import app.teajudo.data.remote.allPages
import app.teajudo.data.remote.call
import app.teajudo.data.remote.done
import app.teajudo.data.remote.json
import app.teajudo.model.AppError
import app.teajudo.model.ReportTarget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.Dispatcher
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import okhttp3.mockwebserver.RecordedRequest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicInteger

private class MemoryDisk : Disk {
    var value: String? = null
    override fun read() = value
    override fun write(value: String?) {
        this.value = value
    }
}

private fun session(access: String, refresh: String) = Session(access, refresh, 900, user())
private fun ok(body: String) = MockResponse().setBody(body).setHeader("Content-Type", "application/json")

class NetworkTest {
    private val server = MockWebServer()
    private val disk = MemoryDisk()
    private val store = SessionStore(disk).apply { save(session("velho", "r1")) }
    private val net by lazy { Network(server.url("/v1/").toString(), store) }

    @After fun stop() = server.shutdown()

    private fun serve(handle: (RecordedRequest) -> MockResponse) {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) = handle(request)
        }
    }

    @Test fun `401 simultaneos renovam uma vez so e repetem as chamadas`() = runBlocking {
        val refreshes = AtomicInteger()
        // Os dois 401 só saem quando as duas chamadas já chegaram.
        val both = CountDownLatch(2)
        serve { request ->
            when {
                request.path == "/v1/auth/refresh" -> {
                    refreshes.incrementAndGet()
                    ok(json.encodeToString(Session.serializer(), session("novo", "r2"))).setBodyDelay(100, TimeUnit.MILLISECONDS)
                }
                request.getHeader("Authorization") != "Bearer novo" -> {
                    both.countDown()
                    both.await(5, TimeUnit.SECONDS)
                    MockResponse().setResponseCode(401)
                }
                else -> ok("""{"items":[]}""")
            }
        }
        List(2) { async(Dispatchers.IO) { call { net.api.posts(null, null) } } }.awaitAll()
        assertEquals(1, refreshes.get())
        assertEquals("r2", store.session.value?.refreshToken)
        // Sobrevive à morte do processo.
        assertEquals("r2", SessionStore(disk).session.value?.refreshToken)
    }

    @Test fun `refresh recusado encerra a sessao`() = runBlocking {
        serve { MockResponse().setResponseCode(401) }
        assertEquals(401, error { net.api.me() }.status)
        assertNull(store.session.value)
        assertNull(disk.value)
    }

    @Test fun `falha passageira no refresh mantem a sessao`() = runBlocking {
        serve { MockResponse().setResponseCode(if (it.path == "/v1/auth/refresh") 503 else 401) }
        error { net.api.me() }
        assertNotNull(store.session.value)
    }

    @Test fun `problem+json vira a frase em detail e rota publica nao leva token nem renova`() = runBlocking {
        serve {
            MockResponse().setResponseCode(401).setHeader("Content-Type", "application/problem+json")
                .setBody("""{"title":"x","status":401,"detail":"E-mail ou senha incorretos"}""")
        }
        assertEquals("E-mail ou senha incorretos", error { net.auth.login(LoginBody("a@b.com", "x")) }.message)
        assertNull(server.takeRequest().getHeader("Authorization"))
        assertEquals(1, server.requestCount)
    }

    @Test fun `204 sem corpo, DELETE com senha e paginas em sequencia`() = runBlocking {
        serve {
            when (it.path) {
                "/v1/me" -> MockResponse().setResponseCode(204)
                "/v1/places?limit=50" -> ok("""{"items":[],"nextCursor":"abc"}""")
                else -> ok("""{"items":[{"id":"1","name":"A","type":"ngo","description":"d","address":"e","lat":1.0,"lng":2.0,"novo":true}]}""")
            }
        }
        done { net.api.deleteMe(PasswordBody("segredo12")) }
        val request = server.takeRequest()
        assertEquals("DELETE", request.method)
        assertEquals("""{"password":"segredo12"}""", request.body.readUtf8())
        assertEquals("1", allPages { net.api.places(it) }.single().id)
    }

    @Test fun `201 com corpo null na denuncia e 403 na exclusao nao quebram nem deslogam`() = runBlocking {
        serve {
            if (it.path == "/v1/reports") ok("null").setResponseCode(201)
            else MockResponse().setResponseCode(403).setHeader("Content-Type", "application/problem+json")
                .setBody("""{"status":403,"detail":"Senha incorreta."}""")
        }
        done { net.api.report(ReportBody(ReportTarget.post, "1", "spam")) }
        val failure = error { done { net.api.deleteMe(PasswordBody("errada123")) } }
        assertEquals("Senha incorreta.", failure.message)
        assertEquals(403, failure.status)
        assertNotNull(store.session.value)
        assertEquals(2, server.requestCount)
    }

    private suspend fun error(block: suspend () -> Any?): AppError = try {
        call { block() }
        fail("era para falhar")
        error("")
    } catch (e: AppError) {
        e
    }
}
