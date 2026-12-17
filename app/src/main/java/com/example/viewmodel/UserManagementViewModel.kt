package com.example.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.auth.GoogleAuthHelper
import com.example.data.UserAccountRepository
import com.example.model.UserAccount
import com.example.model.UserListUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class UserManagementViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = UserAccountRepository(application.applicationContext)

    val usersState: StateFlow<UserListUiState> = repository
        .observeManagedUsers()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = UserListUiState.Loading
        )

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    fun addUser(
        email: String,
        displayName: String,
        note: String,
        allowEditTimeAndLocation: Boolean,
        onSuccess: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.addUserAccount(
                emailInput = email,
                displayName = displayName,
                note = note,
                allowEditTimeAndLocation = allowEditTimeAndLocation
            )
            _isSubmitting.value = false
            if (result.isSuccess) {
                val permLabel = if (allowEditTimeAndLocation) "Aktif" else "Nonaktif"
                _actionMessage.value =
                    "User ${email.trim().lowercase()} ditambahkan (Edit Waktu & Lokasi: $permLabel)"
                onSuccess()
            } else {
                _actionMessage.value = result.exceptionOrNull()?.localizedMessage
                    ?: "Gagal menambahkan user"
            }
        }
    }

    fun editUser(
        user: UserAccount,
        newDisplayName: String,
        newNote: String,
        blocked: Boolean,
        allowEditTimeAndLocation: Boolean
    ) {
        val targetId = user.id.ifBlank { GoogleAuthHelper.emailToDocId(user.email) }
        if (targetId.isBlank()) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.updateUserAccount(
                targetDocId = targetId,
                displayName = newDisplayName.ifBlank { user.email.substringBefore("@") },
                note = newNote,
                blocked = blocked,
                allowEditTimeAndLocation = allowEditTimeAndLocation
            )
            _isSubmitting.value = false
            _actionMessage.value = if (result.isSuccess) {
                "Data user ${user.email} berhasil diperbarui"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Gagal memperbarui data user"
            }
        }
    }

    fun toggleEditTimeLocationAccess(user: UserAccount) {
        val targetId = user.id.ifBlank { GoogleAuthHelper.emailToDocId(user.email) }
        if (targetId.isBlank()) return
        val nextAllowed = !user.allowEditTimeAndLocation
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.setUserEditTimeLocationPermission(targetId, nextAllowed)
            _isSubmitting.value = false
            _actionMessage.value = if (result.isSuccess) {
                if (nextAllowed) {
                    "Izin Edit Waktu & Lokasi diaktifkan untuk ${user.email}"
                } else {
                    "Izin Edit Waktu & Lokasi dinonaktifkan untuk ${user.email}"
                }
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Gagal mengubah izin edit waktu & lokasi"
            }
        }
    }

    fun toggleBlockUser(user: UserAccount) {
        val targetId = user.id.ifBlank { GoogleAuthHelper.emailToDocId(user.email) }
        if (targetId.isBlank()) return
        val nextBlocked = !user.blocked
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.setUserBlocked(targetId, nextBlocked)
            _isSubmitting.value = false
            _actionMessage.value = if (result.isSuccess) {
                if (nextBlocked) {
                    "User ${user.email} diblokir (pesan 'Aplikasi Rusak' akan muncul)"
                } else {
                    "Blokir user ${user.email} dibuka"
                }
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Gagal mengubah status blokir"
            }
        }
    }

    fun deleteUser(user: UserAccount) {
        val targetId = user.id.ifBlank { GoogleAuthHelper.emailToDocId(user.email) }
        if (targetId.isBlank()) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.deleteUserAccount(targetId)
            _isSubmitting.value = false
            _actionMessage.value = if (result.isSuccess) {
                "User ${user.email} dihapus dari daftar"
            } else {
                result.exceptionOrNull()?.localizedMessage ?: "Gagal menghapus user"
            }
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }
}
