package org.delcom.pam_p5_ifs23016.ui.viewmodels

import android.util.Log
import androidx.annotation.Keep
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.delcom.pam_p5_ifs23016.network.todos.data.RequestAuthLogin
import org.delcom.pam_p5_ifs23016.network.todos.data.RequestAuthLogout
import org.delcom.pam_p5_ifs23016.network.todos.data.RequestAuthRefreshToken
import org.delcom.pam_p5_ifs23016.network.todos.data.RequestAuthRegister
import org.delcom.pam_p5_ifs23016.network.todos.data.ResponseAuthLogin
import org.delcom.pam_p5_ifs23016.network.todos.service.ITodoRepository
import org.delcom.pam_p5_ifs23016.prefs.AuthTokenPref
import javax.inject.Inject

sealed interface AuthUIState {
    data class Success(val data: ResponseAuthLogin) : AuthUIState
    data class Error(val message: String) : AuthUIState
    object Loading : AuthUIState
    object Idle : AuthUIState // Tambahkan Idle
}

sealed interface AuthActionUIState {
    data class Success(val message: String) : AuthActionUIState
    data class Error(val message: String) : AuthActionUIState
    object Loading : AuthActionUIState
    object Idle : AuthActionUIState // Tambahkan Idle
}

sealed interface AuthLogoutUIState {
    data class Success(val message: String) : AuthLogoutUIState
    data class Error(val message: String) : AuthLogoutUIState
    object Loading : AuthLogoutUIState
    object Idle : AuthLogoutUIState // Tambahkan Idle
}

data class UIStateAuth(
    val auth: AuthUIState = AuthUIState.Idle,
    var authRegister: AuthActionUIState = AuthActionUIState.Idle,
    var authLogout: AuthLogoutUIState = AuthLogoutUIState.Idle,
    var authRefreshToken: AuthActionUIState = AuthActionUIState.Idle,
)

@HiltViewModel
@Keep
class AuthViewModel @Inject constructor(
    private val repository: ITodoRepository,
    private val authTokenPref: AuthTokenPref
) : ViewModel() {
    private val _uiState = MutableStateFlow(UIStateAuth())
    val uiState = _uiState.asStateFlow()

    fun resetAuthActionState() {
        _uiState.update {
            it.copy(
                authRegister = AuthActionUIState.Idle,
                authLogout = AuthLogoutUIState.Idle,
                authRefreshToken = AuthActionUIState.Idle
            )
        }
    }

    fun register(
        name: String,
        username: String,
        password: String,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(authRegister = AuthActionUIState.Loading) }
            val tmpState = runCatching {
                repository.postRegister(
                    RequestAuthRegister(name = name, username = username, password = password)
                )
            }.fold(
                onSuccess = {
                    if (it.status == "success") AuthActionUIState.Success(it.data!!.userId)
                    else AuthActionUIState.Error(it.message)
                },
                onFailure = { AuthActionUIState.Error(it.message ?: "Unknown error") }
            )
            _uiState.update { it.copy(authRegister = tmpState) }
        }
    }

    fun login(
        username: String,
        password: String,
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(auth = AuthUIState.Loading) }
            val tmpState = runCatching {
                repository.postLogin(
                    RequestAuthLogin(username = username, password = password)
                )
            }.fold(
                onSuccess = {
                    if (it.status == "success" && it.data != null) {
                        authTokenPref.saveAuthToken(it.data.authToken)
                        authTokenPref.saveRefreshToken(it.data.refreshToken)
                        AuthUIState.Success(it.data)
                    } else {
                        AuthUIState.Error(it.message)
                    }
                },
                onFailure = { AuthUIState.Error(it.message ?: "Unknown error") }
            )
            _uiState.update { it.copy(auth = tmpState) }
        }
    }

    fun logout(authToken: String) {
        viewModelScope.launch {
            // Hapus token lokal dulu agar user langsung keluar secara UI
            authTokenPref.clearAuthToken()
            authTokenPref.clearRefreshToken()
            
            _uiState.update { it.copy(authLogout = AuthLogoutUIState.Loading) }
            val tmpState = runCatching {
                repository.postLogout(RequestAuthLogout(authToken = authToken))
            }.fold(
                onSuccess = {
                    if (it.status == "success") AuthLogoutUIState.Success(it.message)
                    else AuthLogoutUIState.Error(it.message)
                },
                onFailure = { AuthLogoutUIState.Error(it.message ?: "Unknown error") }
            )
            _uiState.update { 
                it.copy(
                    auth = AuthUIState.Idle,
                    authLogout = tmpState 
                )
            }
        }
    }

    fun refreshToken(authToken: String, refreshToken: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(authRefreshToken = AuthActionUIState.Loading) }
            runCatching {
                repository.postRefreshToken(
                    RequestAuthRefreshToken(authToken = authToken, refreshToken = refreshToken)
                )
            }.fold(
                onSuccess = {
                    if (it.status == "success") {
                        authTokenPref.saveAuthToken(it.data!!.authToken)
                        authTokenPref.saveRefreshToken(it.data.refreshToken)
                        _uiState.update { state ->
                            state.copy(
                                auth = AuthUIState.Success(it.data),
                                authRefreshToken = AuthActionUIState.Success(it.message)
                            )
                        }
                    } else {
                        _uiState.update { state ->
                            state.copy(
                                auth = AuthUIState.Error(it.message),
                                authRefreshToken = AuthActionUIState.Error(it.message)
                            )
                        }
                    }
                },
                onFailure = { error ->
                    _uiState.update { state ->
                        state.copy(
                            auth = AuthUIState.Error(error.message ?: "Refresh failed"),
                            authRefreshToken = AuthActionUIState.Error(error.message ?: "Refresh failed")
                        )
                    }
                }
            )
        }
    }

    fun loadTokenFromPreferences() {
        viewModelScope.launch {
            _uiState.update { it.copy(auth = AuthUIState.Loading) }
            val authToken = authTokenPref.getAuthToken()
            val refreshToken = authTokenPref.getRefreshToken()

            val loginState = if (authToken.isNullOrEmpty() || refreshToken.isNullOrEmpty()) {
                AuthUIState.Error("Token tidak tersedia")
            } else {
                AuthUIState.Success(ResponseAuthLogin(authToken = authToken, refreshToken = refreshToken))
            }
            _uiState.update { it.copy(auth = loginState) }
        }
    }
}