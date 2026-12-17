package com.example

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.GoogleAuthHelper
import com.example.data.UserAccountRepository
import com.example.ui.AuthScreen
import com.example.ui.BlockedAppScreen
import com.example.ui.CameraScreen
import com.example.ui.theme.CapLensaTheme
import com.example.viewmodel.CameraViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            CapLensaTheme {
                AppContent()
            }
        }
        // Pre-warm CameraX only after the initial window frame is queued so VRI SurfaceSyncGroup finishes immediately
        window?.decorView?.post {
            runCatching { ProcessCameraProvider.getInstance(applicationContext) }
        }
    }
}

@Composable
private fun AppContent() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManagerLazy = remember(context) { lazy { CredentialManager.create(context) } }
    val userAccountRepository = remember(context) { UserAccountRepository(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    AnimatedContent(
        targetState = currentUser?.uid,
        transitionSpec = {
            fadeIn(tween(150, easing = FastOutSlowInEasing))
                .togetherWith(fadeOut(tween(120, easing = FastOutSlowInEasing)))
        },
        label = "auth_camera_transition"
    ) { activeUid ->
        val user = currentUser
        if (activeUid == null || user == null) {
            LaunchedEffect(Unit) {
                context.findActivity()?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            }
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        } else {
            val isSuperUser = GoogleAuthHelper.isSuperUser(user)

            key(activeUid) {
                var isAccountBlocked by remember(activeUid) { mutableStateOf(false) }
                var allowEditTimeAndLocation by remember(activeUid, isSuperUser) {
                    mutableStateOf(isSuperUser)
                }
                var isClosingBlockedApp by remember(activeUid) { mutableStateOf(false) }

                // Register/sync user profile off the main thread so camera first-frame stays instant
                LaunchedEffect(activeUid) {
                    val syncResult = withContext(Dispatchers.IO) {
                        userAccountRepository.syncSignedInUser(user)
                    }
                    syncResult.getOrNull()?.let { accessStatus ->
                        if (!isSuperUser) {
                            if (accessStatus.blocked) {
                                isAccountBlocked = true
                            }
                            allowEditTimeAndLocation = accessStatus.allowEditTimeAndLocation
                        }
                    }
                }

                // Observe real-time blocked status & edit time/location access for non-super-user accounts
                LaunchedEffect(activeUid, user.email, isSuperUser) {
                    val userEmail = user.email.orEmpty()
                    if (!isSuperUser && userEmail.isNotBlank()) {
                        userAccountRepository.observeCurrentUserAccessStatus(userEmail)
                            .collectLatest { accessStatus ->
                                if (accessStatus.blocked) {
                                    isAccountBlocked = true
                                }
                                allowEditTimeAndLocation = accessStatus.allowEditTimeAndLocation
                            }
                    }
                }

                if (!isSuperUser && isAccountBlocked) {
                    LaunchedEffect(Unit) {
                        context.findActivity()?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    }
                    BlockedAppScreen(
                        onForceCloseApp = {
                            if (!isClosingBlockedApp) {
                                isClosingBlockedApp = true
                                GoogleAuthHelper.signOut(
                                    credentialManager = credentialManagerLazy.value,
                                    scope = scope,
                                    onSignOutComplete = {
                                        context.findActivity()?.finishAffinity()
                                    }
                                )
                            }
                        }
                    )
                } else {
                    val cameraViewModel: CameraViewModel = viewModel(key = activeUid)
                    val effectiveCanEdit = isSuperUser || allowEditTimeAndLocation
                    LaunchedEffect(activeUid, user.email, user.displayName, isSuperUser, effectiveCanEdit) {
                        cameraViewModel.setAuthenticatedUser(
                            email = user.email.orEmpty(),
                            displayName = user.displayName.orEmpty(),
                            isSuperUser = isSuperUser,
                            canEditTimeAndLocation = effectiveCanEdit
                        )
                    }
                    CameraScreen(
                        viewModel = cameraViewModel,
                        onSignOut = {
                            GoogleAuthHelper.signOut(
                                credentialManager = credentialManagerLazy.value,
                                scope = scope,
                                onSignOutComplete = { currentUser = null }
                            )
                        }
                    )
                }
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
