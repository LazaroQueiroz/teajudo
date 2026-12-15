package app.teajudo

import app.teajudo.model.Place
import app.teajudo.model.PlaceType
import app.teajudo.model.ProfessionalStatus
import app.teajudo.model.ReportTarget
import app.teajudo.model.Role
import app.teajudo.model.fold
import app.teajudo.model.shortTime
import app.teajudo.ui.account.AccountViewModel
import app.teajudo.ui.auth.AuthViewModel
import app.teajudo.ui.chat.ChatViewModel
import app.teajudo.ui.chat.ChatsViewModel
import app.teajudo.ui.components.ModerationViewModel
import app.teajudo.ui.feed.DEBOUNCE_MS
import app.teajudo.ui.feed.FeedViewModel
import app.teajudo.ui.feed.PostViewModel
import app.teajudo.ui.places.PlacesViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

@OptIn(ExperimentalCoroutinesApi::class)
class ViewModelTest {
    @Test fun `busca espera a digitacao parar e poe o titulo primeiro`() = vmTest {
        val feed = FakeFeed()
        val vm = FeedViewModel(feed, FakeAuth())
        vm.onQuery("cri")
        advanceTimeBy(DEBOUNCE_MS / 2)
        vm.onQuery("crises")
        advanceUntilIdle()
        assertEquals(listOf("search crises"), feed.calls.filter { it.startsWith("search") })
        assertEquals(listOf("2", "1"), vm.state.value.posts.map { it.id })
        vm.toggleLike(vm.state.value.posts.first())
        assertTrue(vm.state.value.posts.first().liked)
        vm.onQuery("")
        assertEquals(listOf("1", "2"), vm.state.value.posts.map { it.id })
    }

    @Test fun `feed mostra erro, tenta de novo e so verificado publica`() = vmTest {
        val feed = FakeFeed().apply { error = "Sem conexão" }
        val auth = FakeAuth()
        val vm = FeedViewModel(feed, auth)
        assertEquals("Sem conexão", vm.state.value.error)
        assertTrue(vm.state.value.posts.isEmpty() && !vm.state.value.loading && !vm.state.value.canPublish)
        feed.error = null
        vm.refresh()
        assertNull(vm.state.value.error)
        assertEquals(2, vm.state.value.posts.size)
        auth.user.value = user(ProfessionalStatus.VERIFIED)
        assertTrue(vm.state.value.canPublish)
    }

    @Test fun `comentario em branco e ignorado e o campo so limpa se publicou`() = vmTest {
        val feed = FakeFeed()
        val vm = PostViewModel(feed, FakeAuth(), "1")
        var cleared = 0
        vm.comment("  ") { cleared++ }
        feed.error = "Muitas tentativas"
        vm.comment("oi") { cleared++ }
        assertEquals(0, cleared)
        assertEquals("Muitas tentativas", vm.state.value.error)
        feed.error = null
        vm.comment(" oi ") { cleared++ }
        assertEquals(1, cleared)
        assertEquals("oi", vm.state.value.comments.single().text)
        assertEquals(1, vm.state.value.post!!.commentCount)
    }

    @Test fun `cadastro exige campos, maioridade e consentimento`() = vmTest {
        val auth = FakeAuth(null)
        val vm = AuthViewModel(auth)
        fun sign(password: String = "12345678", consent: Boolean = true, adult: Boolean = true) =
            vm.register("Ana", "Mãe", " ANA@b.com ", password, Role.FAMILY, consent, adult)
        sign(password = "1234567"); assertNotNull(vm.state.value.error)
        sign(adult = false); assertNotNull(vm.state.value.error)
        sign(consent = false); assertNotNull(vm.state.value.error)
        assertTrue(auth.calls.isEmpty())
        sign()
        assertEquals(listOf("register ana@b.com"), auth.calls)
        auth.error = "E-mail ou senha incorretos"
        vm.login("ana@b.com", "errada")
        assertEquals("E-mail ou senha incorretos", vm.state.value.error)
    }

    @Test fun `reenviar a mesma mensagem repete o clientId`() = vmTest {
        val repo = FakeChats(group(joined = true))
        val vm = ChatViewModel(repo, "g1")
        repo.error = "Sem conexão"
        vm.send("oi") {}
        repo.error = null
        vm.send("oi") {}
        vm.send("oi") {}
        assertEquals(repo.sentIds[0], repo.sentIds[1])
        assertTrue(repo.sentIds[2] != repo.sentIds[1])
    }

    @Test fun `grupo em que nao entrei nao busca mensagens ate entrar`() = vmTest {
        val repo = FakeChats(group(joined = false))
        val vm = ChatViewModel(repo, "g1")
        vm.refresh()
        assertTrue(repo.calls.isEmpty())
        vm.join()
        assertEquals(listOf("membership true", "messages reset=true"), repo.calls)
        vm.refresh()
        assertEquals("messages reset=false", repo.calls.last())
    }

    @Test fun `filtro especificos oferece profissionais sem conversa`() = vmTest {
        val vm = ChatsViewModel(FakeChats(group(joined = true)), FakeProfessionals(), FakeAuth())
        vm.refresh()
        assertEquals(1, vm.state.value.chats.size)
        assertTrue(vm.state.value.professionals.isEmpty())
        vm.onFilter(true)
        assertTrue(vm.state.value.chats.isEmpty())
        assertEquals("p1", vm.state.value.professionals.single().id)
    }

    @Test fun `rede de apoio filtra por texto sem acento, tipo e distancia`() = vmTest {
        val near = Place("1", "Casa da Lili", PlaceType.NGO, "Apoio", "Rua José de Alencar", null, -7.2223, -35.8957)
        val far = Place("2", "Clínica", PlaceType.CLINIC, "TEA", "Longe", null, -7.30, -35.95)
        val vm = PlacesViewModel(FakePlaces(listOf(far, near)))
        assertEquals(listOf("1", "2"), vm.state.value.places.map { it.id })
        vm.onQuery("jose de")
        assertEquals(listOf("1"), vm.state.value.places.map { it.id })
        vm.onQuery("")
        vm.onType(PlaceType.CLINIC)
        assertEquals(listOf("2"), vm.state.value.places.map { it.id })
        vm.onMaxKm(2)
        assertTrue(vm.state.value.places.isEmpty())
    }

    @Test fun `denuncia exige motivo e bloqueio avisa a tela`() = vmTest {
        val auth = FakeAuth()
        val vm = ModerationViewModel(auth)
        vm.report(ReportTarget.message, "m1")
        vm.sendReport(" ")
        assertTrue(auth.calls.isEmpty())
        vm.sendReport("spam")
        assertTrue(vm.state.value.reported)
        vm.askBlock(author)
        vm.confirmBlock()
        assertEquals("u2", vm.state.value.blockedId)
        assertEquals(listOf("report message m1 spam", "block u2"), auth.calls)
    }

    @Test fun `registro profissional exige os campos, fica em analise e senha errada nao sai da conta`() = vmTest {
        val auth = FakeAuth()
        val vm = AccountViewModel(auth, FakeChats())
        vm.registerProfessional("Pediatria", " ", "123")
        assertNotNull(vm.state.value.error)
        assertTrue(auth.calls.isEmpty())
        vm.registerProfessional(" Pediatria ", "CRM-PB", "123")
        assertEquals(listOf("professional Pediatria CRM-PB 123"), auth.calls)
        assertEquals(ProfessionalStatus.PENDING, vm.state.value.user?.professionalStatus)
        // GET /me manda: a verificação aparece ao abrir a conta.
        auth.user.value = user(ProfessionalStatus.VERIFIED)
        assertEquals(ProfessionalStatus.VERIFIED, vm.state.value.user?.professionalStatus)
        auth.error = "Senha incorreta."
        vm.deleteAccount("errada123")
        assertEquals("Senha incorreta.", vm.state.value.error)
        assertNotNull(vm.state.value.user)
    }

    @Test fun `texto sem acentos e hora curta`() {
        assertEquals("cao", fold("Ção"))
        val now = Instant.parse("2026-12-14T20:00:00Z")
        assertEquals("13:05", shortTime("2026-12-14T13:05:00.123Z", ZoneOffset.UTC, now))
        assertEquals("13:05", shortTime("2026-12-14T13:05:00+00:00", ZoneOffset.UTC, now))
        assertEquals("13/12", shortTime("2026-12-13T13:05:00Z", ZoneOffset.UTC, now))
    }

    @Test fun `empate de horario segue a ordem dos ids`() {
        val t = "2026-12-15T00:00:00Z"
        assertEquals(listOf("2", "9", "10"), listOf("10", "2", "9").sortedWith(app.teajudo.model.oldestFirst({ t }, { it })))
    }
}
