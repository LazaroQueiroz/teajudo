package app.teajudo

import android.app.Application
import android.content.Context
import androidx.room.Room
import app.teajudo.data.AuthRepository
import app.teajudo.data.ChatRepository
import app.teajudo.data.DefaultAuthRepository
import app.teajudo.data.DefaultChatRepository
import app.teajudo.data.DefaultFeedRepository
import app.teajudo.data.DefaultPlaceRepository
import app.teajudo.data.DefaultProfessionalRepository
import app.teajudo.data.FeedRepository
import app.teajudo.data.PlaceRepository
import app.teajudo.data.ProfessionalRepository
import app.teajudo.data.auth.KeystoreDisk
import app.teajudo.data.auth.SessionStore
import app.teajudo.data.local.CacheDb
import app.teajudo.data.remote.Network
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Injeção de dependências manual; tudo é criado só quando usado. */
class AppContainer(context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val store by lazy { SessionStore(KeystoreDisk(context)) }
    private val db by lazy {
        Room.databaseBuilder(context, CacheDb::class.java, "cache.db").fallbackToDestructiveMigration().build()
    }
    private val net by lazy { Network(BuildConfig.API_URL, store) }

    private suspend fun wipe() = withContext(Dispatchers.IO) { db.clearAllTables() }

    val auth: AuthRepository by lazy { DefaultAuthRepository(net, store, db.dao(), ::wipe, scope) }
    val feed: FeedRepository by lazy { DefaultFeedRepository(net, db.dao()) }
    val chats: ChatRepository by lazy { DefaultChatRepository(net, db.dao()) }
    val places: PlaceRepository by lazy { DefaultPlaceRepository(net, db.dao()) }
    val professionals: ProfessionalRepository by lazy { DefaultProfessionalRepository(net) }

    /** Sessão encerrada por qualquer caminho (inclusive refresh recusado) apaga o cache. */
    fun watchSession() = scope.launch { auth.user.collect { if (it == null) wipe() } }
}

class TeaApp : Application() {
    val container by lazy { AppContainer(this) }

    override fun onCreate() {
        super.onCreate()
        container.watchSession()
    }
}
