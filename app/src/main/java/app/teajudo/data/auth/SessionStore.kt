package app.teajudo.data.auth

import app.teajudo.data.remote.Session
import app.teajudo.data.remote.json
import app.teajudo.model.User
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Onde a sessão fica gravada (já cifrada pela implementação). */
interface Disk {
    fun read(): String?
    fun write(value: String?)
}

/** Sessão atual, persistida para sobreviver à morte do processo. */
class SessionStore(private val disk: Disk) {
    private val state = MutableStateFlow(disk.read()?.let { runCatching { json.decodeFromString<Session>(it) }.getOrNull() })
    private val userState = MutableStateFlow(state.value?.user)
    val session: StateFlow<Session?> = state
    val user: StateFlow<User?> = userState

    @Synchronized fun save(session: Session) = set(session)

    @Synchronized fun clear() = set(null)

    /** Só grava se a sessão renovada ainda é a atual (pode ter havido logout no meio). */
    @Synchronized fun replace(old: Session, new: Session): Session? {
        if (state.value?.refreshToken != old.refreshToken) return null
        set(new)
        return new
    }

    @Synchronized fun update(user: User) {
        val current = state.value ?: return
        if (current.user.id == user.id) set(current.copy(user = user))
    }

    private fun set(session: Session?) {
        disk.write(session?.let { json.encodeToString(Session.serializer(), it) })
        state.value = session
        userState.value = session?.user
    }
}
