package com.example.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.config.LanguageManager
import com.example.data.PublicDirectoryRepository
import com.example.model.PublicDirectoryUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

sealed interface PublicUsersUiState {
  data object Loading : PublicUsersUiState

  data class Ready(val users: List<PublicDirectoryUser>) : PublicUsersUiState

  data class Error(val message: String) : PublicUsersUiState
}

class RegisteredUsersViewModel(
  uid: String,
  repository: PublicDirectoryRepository,
  appContext: Context? = null,
) : ViewModel() {
  private val appCtx = appContext?.applicationContext

  private val _searchQuery = MutableStateFlow("")
  val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

  private fun str(resId: Int, fallback: String): String {
    return appCtx?.let { LanguageManager.getString(it, resId) } ?: fallback
  }

  val uiState: StateFlow<PublicUsersUiState> =
    repository
      .observePublicUsers(uid)
      .map<List<PublicDirectoryUser>, PublicUsersUiState> { PublicUsersUiState.Ready(it) }
      .catch { error ->
        val firestoreException =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (error is CancellationException && firestoreException == null) {
          throw error
        }
        val msg =
          when (firestoreException?.code) {
            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
              str(R.string.error_permission_denied, "Permission denied.")
            FirebaseFirestoreException.Code.UNAVAILABLE ->
              str(R.string.error_check_internet, "Check your internet connection.")
            else ->
              error.localizedMessage
                ?: str(R.string.registered_users_error, "Unable to load registered users.")
          }
        emit(PublicUsersUiState.Error(msg))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PublicUsersUiState.Loading,
      )

  val filteredUsers: StateFlow<List<PublicDirectoryUser>> =
    combine(uiState, _searchQuery) { state, query ->
        val users = (state as? PublicUsersUiState.Ready)?.users.orEmpty()
        if (query.isBlank()) users else users.filter { it.matchesQuery(query) }
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = emptyList(),
      )

  fun updateSearchQuery(query: String) {
    _searchQuery.value = query
  }
}
