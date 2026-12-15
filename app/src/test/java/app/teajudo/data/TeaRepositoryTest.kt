package app.teajudo.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime

class TeaRepositoryTest {
    private val repo = TeaRepository()

    @Test fun `login com conta de demonstracao entra`() {
        assertNull(repo.login(" DEMO@teajudo.app ", "teajudo123"))
        assertEquals("Matheus Andrade", repo.currentUser?.name)
    }

    @Test fun `login com senha errada falha e nao entra`() {
        assertNotNull(repo.login("demo@teajudo.app", "errada"))
        assertNull(repo.currentUser)
    }

    @Test fun `cadastro valida campos e entra na conta`() {
        assertEquals("Informe seu nome", repo.register(" ", "Mãe", "a@b.com", "123456", Role.FAMILIA))
        assertEquals("E-mail inválido", repo.register("Ana", "Mãe", "ana", "123456", Role.FAMILIA))
        assertNotNull(repo.register("Ana", "Mãe", "ana@b.com", "123", Role.FAMILIA))
        assertNull(repo.register("Ana", "Mãe", "ana@b.com", "123456", Role.FAMILIA))
        assertEquals(Role.FAMILIA, repo.currentUser?.role)
        repo.logout()
        assertNull(repo.login("ana@b.com", "123456"))
    }

    @Test fun `cadastro recusa e-mail repetido`() {
        assertEquals("Já existe uma conta com esse e-mail",
            repo.register("Outro", "Pai", "Demo@TEAjudo.app", "123456", Role.FAMILIA))
    }

    @Test fun `curtir duas vezes volta ao estado inicial`() {
        val before = repo.posts.first { it.id == 1 }
        repo.toggleLike(1)
        assertEquals(before.likes + 1, repo.posts.first { it.id == 1 }.likes)
        repo.toggleLike(1)
        assertEquals(before, repo.posts.first { it.id == 1 })
    }

    @Test fun `busca no feed ignora maiusculas e procura no texto`() {
        assertEquals(listOf(2), repo.searchPosts("SENSORIAL").map { it.id })
        assertEquals(repo.posts.size, repo.searchPosts("").size)
    }

    @Test fun `busca ignora acentos e filtra a cada letra`() {
        assertEquals(listOf(4), repo.searchPosts("diagnostico").map { it.id })
        assertTrue(repo.searchPosts("cri").size >= repo.searchPosts("crises").size)
        assertTrue(repo.searchPosts("xyz").isEmpty())
        assertEquals("cao", fold("Ção"))
        assertEquals("quem bate no título vem primeiro", 3, repo.searchPosts("crises").first().id)
    }

    @Test fun `comentar acrescenta ao post e ignora texto em branco`() {
        repo.login("demo@teajudo.app", "teajudo123")
        assertFalse(repo.comment(1, "  "))
        assertFalse(repo.comment(999, "oi"))
        assertTrue(repo.comment(1, " Muito bom "))
        assertEquals(Comment("Matheus Andrade", "Muito bom"), repo.post(1)!!.comments.last())
    }

    @Test fun `filtro de distancia e busca por endereco na rede de apoio`() {
        val perto = repo.searchPlaces(null, "", maxKm = 2)
        assertTrue(perto.isNotEmpty() && perto.size < repo.places.size && perto.all { it.distanceKm <= 2 })
        assertEquals(listOf("Casa da Lili"), repo.searchPlaces(null, "jose de alencar").map { it.name })
    }

    @Test fun `filtro especificos mostra so conversas com profissionais`() {
        val esp = repo.searchChats("", especificos = true)
        assertTrue(esp.isNotEmpty() && esp.all { it.especifico })
        assertEquals(repo.chats.size, repo.searchChats("", especificos = false).size)
        assertEquals(listOf(1), repo.searchChats("atípicos", especificos = false).map { it.id })
    }

    @Test fun `enviar mensagem acrescenta ao fim e ignora texto em branco`() {
        repo.login("demo@teajudo.app", "teajudo123")
        val size = repo.chat(4)!!.messages.size
        assertFalse(repo.send(4, "   "))
        assertTrue(repo.send(4, " Tudo certo! ", LocalTime.of(14, 5)))
        val last = repo.chat(4)!!.messages.last()
        assertEquals(size + 1, repo.chat(4)!!.messages.size)
        assertEquals(Message("Matheus Andrade", "Tudo certo!", "14:05", mine = true), last)
        assertFalse(repo.send(999, "oi"))
    }

    @Test fun `abrir conversa zera nao lidas`() {
        repo.openChat(1)
        assertEquals(0, repo.chat(1)!!.unread)
    }

    @Test fun `rede de apoio filtra por tipo e ordena por distancia`() {
        val clinicas = repo.searchPlaces(PlaceType.CLINICA, "")
        assertTrue(clinicas.all { it.type == PlaceType.CLINICA })
        assertEquals(clinicas.sortedBy { it.distanceKm }, clinicas)
        assertEquals(repo.places.size, repo.searchPlaces(null, "").size)
        assertEquals(listOf("ACPA"), repo.searchPlaces(null, "acpa").map { it.name })
    }

    @Test fun `assinar premium so funciona com alguem logado`() {
        repo.subscribePremium()
        assertNull(repo.currentUser)
        repo.login("demo@teajudo.app", "teajudo123")
        repo.subscribePremium()
        assertTrue(repo.currentUser!!.premium)
        repo.logout()
        repo.login("demo@teajudo.app", "teajudo123")
        assertTrue("assinatura continua após sair e entrar", repo.currentUser!!.premium)
    }

    @Test fun `produto e profissional sao encontrados por id`() {
        assertEquals("Helena Prado", repo.professional(1)?.name)
        assertEquals(15.0, repo.product(2)!!.price, 0.0)
        assertNull(repo.product(999))
    }
}
