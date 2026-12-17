package com.example.data

import android.content.Context
import android.util.Patterns
import com.example.R
import com.example.auth.GoogleAuthHelper
import com.example.model.UserAccessStatus
import com.example.model.UserAccount
import com.example.model.UserListUiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class UserAccountRepository(context: Context) {

    private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
        context.applicationContext.getString(R.string.firestore_database_id)
    )

    private fun requireUserId(): String =
        Firebase.auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Pengguna belum masuk ke akun Google.")

    /**
     * Registers a signed-in Google user on first login or records their login heartbeat.
     * Keyed by normalized email doc ID so pre-added users created by Super User seamlessly match.
     * Returns current UserAccessStatus (blocked + allowEditTimeAndLocation).
     */
    suspend fun syncSignedInUser(user: FirebaseUser): Result<UserAccessStatus> {
        val uid = user.uid.takeIf { it.isNotBlank() }
            ?: return Result.failure(IllegalStateException("UID pengguna kosong."))
        val email = user.email?.trim()?.lowercase().orEmpty()
        if (email.length < 3 || email.length > 128) {
            return Result.failure(IllegalArgumentException("Email akun Google tidak valid."))
        }
        val isSuper = GoogleAuthHelper.isSuperUser(user)
        val docId = GoogleAuthHelper.emailToDocId(email)
        val path = "users/$docId"
        return try {
            val docRef = db.collection("users").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val isBlocked = existing.getBoolean("blocked") == true && !isSuper
                val canEdit = isSuper || existing.getBoolean("allowEditTimeAndLocation") == true
                docRef.update(
                    mapOf(
                        "authUid" to uid,
                        "lastLoginAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(UserAccessStatus(blocked = isBlocked, allowEditTimeAndLocation = canEdit))
            } else {
                val safeName = user.displayName
                    ?.trim()
                    ?.ifEmpty { email.substringBefore("@") }
                    ?.take(100)
                    ?: email.substringBefore("@").take(100)
                val payload = mapOf(
                    "email" to email,
                    "displayName" to safeName,
                    "blocked" to false,
                    "allowEditTimeAndLocation" to false,
                    "authUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                    "lastLoginAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(UserAccessStatus(blocked = false, allowEditTimeAndLocation = isSuper))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Live listener observing both blocked state and edit time/location access for a regular user.
     */
    fun observeCurrentUserAccessStatus(email: String): Flow<UserAccessStatus> {
        val cleanEmail = email.trim().lowercase()
        if (cleanEmail.length < 3) {
            return flowOf(UserAccessStatus(blocked = false, allowEditTimeAndLocation = false))
        }
        if (GoogleAuthHelper.isSuperUserEmail(cleanEmail)) {
            return flowOf(UserAccessStatus(blocked = false, allowEditTimeAndLocation = true))
        }
        val docId = GoogleAuthHelper.emailToDocId(cleanEmail)
        val path = "users/$docId"
        return db.collection("users")
            .document(docId)
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    UserAccessStatus(
                        blocked = snapshot.getBoolean("blocked") == true,
                        allowEditTimeAndLocation = snapshot.getBoolean("allowEditTimeAndLocation") == true
                    )
                } else {
                    UserAccessStatus(blocked = false, allowEditTimeAndLocation = false)
                }
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && firestoreError == null) {
                    throw error
                }
                handleFirestoreError(firestoreError ?: error, OperationType.GET, path)
                emit(UserAccessStatus(blocked = false, allowEditTimeAndLocation = false))
            }
    }

    /**
     * Super User realtime stream of all registered / pre-added non-super-user accounts.
     */
    fun observeManagedUsers(): Flow<UserListUiState> {
        val currentUser = Firebase.auth.currentUser
        if (currentUser == null || !GoogleAuthHelper.isSuperUser(currentUser)) {
            return flowOf(UserListUiState.Error("Akses khusus Super User."))
        }
        return db.collection("users")
            .snapshots()
            .map<_, UserListUiState> { snapshot ->
                val users = snapshot.documents
                    .mapNotNull { doc ->
                        doc.toObject(
                            UserAccount::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    .filterNot { GoogleAuthHelper.isSuperUserEmail(it.email) }
                    .sortedByDescending {
                        it.lastLoginAt?.seconds ?: it.updatedAt?.seconds ?: it.createdAt?.seconds ?: 0L
                    }
                UserListUiState.Success(users)
            }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (error is CancellationException && firestoreError == null) {
                    throw error
                }
                handleFirestoreError(firestoreError ?: error, OperationType.LIST, "users")
                emit(
                    UserListUiState.Error(
                        firestoreError?.localizedMessage
                            ?: error.localizedMessage
                            ?: "Gagal memuat daftar user."
                    )
                )
            }
    }

    /**
     * Super User adds a new user account by Google email with configurable edit time & location access.
     */
    suspend fun addUserAccount(
        emailInput: String,
        displayName: String,
        note: String,
        allowEditTimeAndLocation: Boolean
    ): Result<Unit> {
        val cleanEmail = emailInput.trim().lowercase()
        if (cleanEmail.length < 3 || cleanEmail.length > 128 || !Patterns.EMAIL_ADDRESS.matcher(cleanEmail).matches()) {
            return Result.failure(IllegalArgumentException("Format email Google tidak valid."))
        }
        if (GoogleAuthHelper.isSuperUserEmail(cleanEmail)) {
            return Result.failure(IllegalArgumentException("Akun Super User tidak perlu ditambahkan sebagai user biasa."))
        }
        val docId = GoogleAuthHelper.emailToDocId(cleanEmail)
        val path = "users/$docId"
        return try {
            requireUserId()
            val docRef = db.collection("users").document(docId)
            val existing = docRef.get().await()
            if (existing.exists()) {
                return Result.failure(IllegalStateException("Email $cleanEmail sudah terdaftar di Pengaturan User."))
            }
            val safeName = displayName.trim().ifEmpty { cleanEmail.substringBefore("@") }.take(100)
            val cleanNote = note.trim().take(300)
            val payload = buildMap<String, Any> {
                put("email", cleanEmail)
                put("displayName", safeName)
                put("blocked", false)
                put("allowEditTimeAndLocation", allowEditTimeAndLocation)
                if (cleanNote.isNotEmpty()) put("note", cleanNote)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    /**
     * Super User edits a user's display name, admin note, blocked state, and edit time/location access.
     */
    suspend fun updateUserAccount(
        targetDocId: String,
        displayName: String,
        note: String,
        blocked: Boolean,
        allowEditTimeAndLocation: Boolean
    ): Result<Unit> {
        val cleanId = targetDocId.trim()
        if (cleanId.isEmpty()) {
            return Result.failure(IllegalArgumentException("ID user tidak valid."))
        }
        val path = "users/$cleanId"
        return try {
            requireUserId()
            val payload = mapOf(
                "displayName" to displayName.trim().take(100),
                "note" to note.trim().take(300),
                "blocked" to blocked,
                "allowEditTimeAndLocation" to allowEditTimeAndLocation,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(cleanId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Super User quickly toggles the edit time & location access permission for a user account.
     */
    suspend fun setUserEditTimeLocationPermission(
        targetDocId: String,
        allowed: Boolean
    ): Result<Unit> {
        val cleanId = targetDocId.trim()
        if (cleanId.isEmpty()) {
            return Result.failure(IllegalArgumentException("ID user tidak valid."))
        }
        val path = "users/$cleanId"
        return try {
            requireUserId()
            db.collection("users").document(cleanId).update(
                mapOf(
                    "allowEditTimeAndLocation" to allowed,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Super User quickly toggles the blocked status of a user account.
     */
    suspend fun setUserBlocked(targetDocId: String, blocked: Boolean): Result<Unit> {
        val cleanId = targetDocId.trim()
        if (cleanId.isEmpty()) {
            return Result.failure(IllegalArgumentException("ID user tidak valid."))
        }
        val path = "users/$cleanId"
        return try {
            requireUserId()
            db.collection("users").document(cleanId).update(
                mapOf(
                    "blocked" to blocked,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Super User deletes a user account record from Firestore.
     */
    suspend fun deleteUserAccount(targetDocId: String): Result<Unit> {
        val cleanId = targetDocId.trim()
        if (cleanId.isEmpty()) {
            return Result.failure(IllegalArgumentException("ID user tidak valid."))
        }
        val path = "users/$cleanId"
        return try {
            requireUserId()
            db.collection("users").document(cleanId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
