package com.uzairansar.hermesgo.ui.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.uzairansar.hermesgo.ui.SavedStatePolicy
import com.uzairansar.hermesgo.ui.setBoundedString
import com.uzairansar.hermesgo.core.runSuspendCatching
import com.uzairansar.hermesgo.core.network.parseCustomHeaderLines
import com.uzairansar.hermesgo.data.repository.AuthRepository
import com.uzairansar.hermesgo.data.repository.AuthState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class OnboardingUiState(
    val serverUrl: String = "",
    val username: String = "",
    val password: String = "",
    val customHeadersText: String = "",
    val isBusy: Boolean = false,
    val message: String? = null,
    val messageIsError: Boolean = false,
    val isPasswordRequired: Boolean = true,
    val isConnected: Boolean = false,
)

class OnboardingViewModel(
    private val authRepository: AuthRepository,
    private val savedStateHandle: SavedStateHandle? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(initialState())
    val state: StateFlow<OnboardingUiState> = _state

    fun updateServerUrl(value: String) = _state.update {
        val boundedValue = SavedStatePolicy.boundedInput(value)
        savedStateHandle?.setBoundedString(SAVED_SERVER_URL, boundedValue)
        it.copy(
            serverUrl = boundedValue,
            message = null,
            messageIsError = false,
            isPasswordRequired = true,
        )
    }

    fun updateUsername(value: String) = _state.update {
        it.copy(username = value, message = null, messageIsError = false)
    }

    fun updatePassword(value: String) = _state.update {
        it.copy(password = value, message = null, messageIsError = false)
    }

    fun updateCustomHeadersText(value: String) = _state.update {
        it.copy(customHeadersText = value, message = null, messageIsError = false)
    }

    fun testConnection() {
        val snapshot = _state.value
        val headers = parseHeadersOrShowMessage(snapshot.customHeadersText) ?: return
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, message = null, messageIsError = false) }
            runSuspendCatching { authRepository.testConnection(snapshot.serverUrl, headers) }
                .onSuccess { status ->
                    val usernamePasswordRequired = status.authEnabled == true && status.dashboardPasswordProvider != null
                    val passwordUnsupported = status.authEnabled == true && status.passwordAuthEnabled == false
                    _state.update {
                        it.copy(
                            isBusy = false,
                            message = when {
                                passwordUnsupported -> "This server doesn't offer username/password login."
                                usernamePasswordRequired -> "Connection ok. Username and password required."
                                status.authEnabled == true -> "Connection ok. Password required."
                                else -> "Connection ok. Password not required."
                            },
                            messageIsError = passwordUnsupported,
                            isPasswordRequired = status.authEnabled != false && status.passwordAuthEnabled != false,
                        )
                    }
                }
                .onFailure { error ->
                    _state.update {
                        it.copy(
                            isBusy = false,
                            message = error.message ?: "Connection failed.",
                            messageIsError = true,
                        )
                    }
                }
        }
    }

    fun connect() {
        val snapshot = _state.value
        val headers = parseHeadersOrShowMessage(snapshot.customHeadersText) ?: return
        viewModelScope.launch {
            _state.update { it.copy(isBusy = true, message = null, messageIsError = false) }
            runSuspendCatching {
                authRepository.configure(
                    snapshot.serverUrl,
                    snapshot.password,
                    headers,
                    username = snapshot.username,
                )
            }
                .onSuccess {
                    _state.update { it.copy(isBusy = false, isConnected = true) }
                }
                .onFailure { error ->
                    val message = error.message ?: "Sign in failed."
                    _state.update {
                        it.copy(
                            isBusy = false,
                            message = message,
                            messageIsError = true,
                            isPasswordRequired = it.isPasswordRequired ||
                                message.contains("password", ignoreCase = true),
                        )
                    }
                }
        }
    }

    private fun parseHeadersOrShowMessage(text: String) =
        runCatching { parseCustomHeaderLines(text) }
            .onFailure {
                _state.update {
                    it.copy(
                        message = "Could not parse custom headers.",
                        messageIsError = true,
                    )
                }
            }
            .getOrNull()

    private fun initialState(): OnboardingUiState {
        val authState = authRepository.state.value
        val savedServer = (authState as? AuthState.LoggedOut)?.server?.toString().orEmpty()
        val activeServerId = authRepository.servers.value.activeServerId
        val savedHeaders = activeServerId
            ?.let(authRepository::customHeaders)
            .orEmpty()
            .joinToString("\n") { header -> "${header.name}: ${header.value}" }
        return OnboardingUiState(
            serverUrl = SavedStatePolicy.boundedInput(
                savedStateHandle?.get<String>(SAVED_SERVER_URL) ?: savedServer,
            ),
            customHeadersText = savedHeaders,
        )
    }

    private companion object {
        const val SAVED_SERVER_URL = "onboarding_server_url"
    }
}
