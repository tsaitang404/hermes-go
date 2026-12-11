package com.uzairansar.hermesgo

import android.app.Application
import com.uzairansar.hermesgo.core.network.HermesApiClient
import com.uzairansar.hermesgo.core.network.HttpKanbanEventStreamingClient
import com.uzairansar.hermesgo.core.network.PersistentCookieJar
import com.uzairansar.hermesgo.core.network.SseStreamClient
import com.uzairansar.hermesgo.data.db.HermesGoDatabase
import com.uzairansar.hermesgo.data.db.ServerCacheOwnership
import com.uzairansar.hermesgo.data.preferences.LocalSettingsRepository
import com.uzairansar.hermesgo.data.repository.AuthRepository
import com.uzairansar.hermesgo.data.repository.CacheMaintenanceRepository
import com.uzairansar.hermesgo.data.repository.ChatRepository
import com.uzairansar.hermesgo.data.repository.GitRepository
import com.uzairansar.hermesgo.data.repository.KanbanRepository
import com.uzairansar.hermesgo.data.repository.PanelsRepository
import com.uzairansar.hermesgo.data.repository.SessionRepository
import com.uzairansar.hermesgo.data.repository.WorkspaceRepository
import com.uzairansar.hermesgo.data.secure.AndroidSecretStore
import com.uzairansar.hermesgo.data.secure.ServerRegistry
import com.uzairansar.hermesgo.data.secure.UnavailableSecretStore
import com.uzairansar.hermesgo.data.share.SharedDraftStore
import com.uzairansar.hermesgo.ui.chat.StreamRecoveryService
import com.uzairansar.hermesgo.ui.createExportDirectory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

class HermesGoApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        AppVisibilityTracker.register(this)
        container = AppContainer(this)
    }

    suspend fun resetSecureStorage(): Result<Unit> {
        val replacement = withContext(Dispatchers.IO) {
            runCatching {
                AndroidSecretStore.reset(this@HermesGoApplication)
                AppContainer(this@HermesGoApplication)
            }
        }
        replacement.onSuccess { container = it }
        return replacement.map { }
    }
}

class AppContainer(private val application: Application) {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val secretStoreResult = runCatching { AndroidSecretStore(application) }
    private val secretStore = secretStoreResult.getOrElse(::UnavailableSecretStore)
    val registry = ServerRegistry(secretStore)
    val secureStorageFailure: Throwable? = secretStoreResult.exceptionOrNull() ?: registry.loadFailure
    val localSettingsRepository = LocalSettingsRepository(application)
    val sharedDraftStore = SharedDraftStore(application)
    private val cookieJar = PersistentCookieJar(secretStore)
    private val okHttpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()
    private val database = HermesGoDatabase.create(application)
    private val cacheOwnership = ServerCacheOwnership()
    val cacheMaintenanceRepository = CacheMaintenanceRepository(database.cacheDao(), cacheOwnership)

    val authRepository = AuthRepository(
        registry = registry,
        clientFactory = ::apiClient,
        probeClientFactory = { baseUrl, headers ->
            HermesApiClient(
                baseUrl = baseUrl,
                client = okHttpClient,
                customHeaders = { headers },
            )
        },
        cookieJar = cookieJar,
        clearCachedServer = { serverUrl ->
            StreamRecoveryService.clearServer(application, serverUrl)
            cacheOwnership.invalidateAndClear(serverUrl) { database.cacheDao().clearServer(serverUrl) }
        },
    )

    fun apiClient(baseUrl: HttpUrl): HermesApiClient {
        val authGeneration = authRepository.currentAuthGeneration(baseUrl)
        return HermesApiClient(
            baseUrl = baseUrl,
            client = okHttpClient,
            customHeaders = {
                val serverId = ServerRegistry.normalizedId(baseUrl)
                registry.customHeaders(serverId)
            },
            onUnauthorized = { server ->
                applicationScope.launch { authRepository.handleUnauthorized(server, authGeneration) }
            },
            onProfileChanged = { server, _ ->
                val serverUrl = server.toString()
                cacheOwnership.invalidateAndClear(serverUrl) { database.cacheDao().clearServer(serverUrl) }
            },
        )
    }

    fun sessionRepository(baseUrl: HttpUrl): SessionRepository =
        SessionRepository(
            apiClient(baseUrl),
            database.cacheDao(),
            cacheOwnership,
            exportDirectoryProvider = { application.createExportDirectory("session") },
        )

    fun chatRepository(baseUrl: HttpUrl): ChatRepository {
        val client = apiClient(baseUrl)
        val authGeneration = authRepository.currentAuthGeneration(baseUrl)
        return ChatRepository(
            client = client,
            cacheDao = database.cacheDao(),
            cacheOwnership = cacheOwnership,
            sse = SseStreamClient(
                baseUrl = baseUrl,
                client = okHttpClient,
                onUnauthorized = { server ->
                    applicationScope.launch { authRepository.handleUnauthorized(server, authGeneration) }
                },
                customHeaders = {
                    registry.customHeaders(ServerRegistry.normalizedId(baseUrl))
                },
            ),
        )
    }

    fun panelsRepository(baseUrl: HttpUrl): PanelsRepository = PanelsRepository(apiClient(baseUrl))
    fun workspaceRepository(baseUrl: HttpUrl): WorkspaceRepository = WorkspaceRepository(apiClient(baseUrl))
    fun kanbanRepository(baseUrl: HttpUrl): KanbanRepository {
        val authGeneration = authRepository.currentAuthGeneration(baseUrl)
        return KanbanRepository(
            client = apiClient(baseUrl),
            streamingClient = HttpKanbanEventStreamingClient(
                baseUrl = baseUrl,
                client = okHttpClient,
                onUnauthorized = { server ->
                    applicationScope.launch { authRepository.handleUnauthorized(server, authGeneration) }
                },
                customHeaders = {
                    registry.customHeaders(ServerRegistry.normalizedId(baseUrl))
                },
            ),
        )
    }
    fun gitRepository(baseUrl: HttpUrl): GitRepository = GitRepository(apiClient(baseUrl))
}
