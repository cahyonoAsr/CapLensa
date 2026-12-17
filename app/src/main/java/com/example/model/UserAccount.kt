package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class UserAccount(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val blocked: Boolean = false,
    val allowEditTimeAndLocation: Boolean = false,
    val authUid: String = "",
    val note: String = "",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null,
    val lastLoginAt: Timestamp? = null
)

data class UserAccessStatus(
    val blocked: Boolean = false,
    val allowEditTimeAndLocation: Boolean = false
)

sealed interface UserListUiState {
    data object Loading : UserListUiState
    data class Success(val users: List<UserAccount>) : UserListUiState
    data class Error(val message: String) : UserListUiState
}
