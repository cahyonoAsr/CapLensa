package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.auth.GoogleAuthHelper
import com.example.ui.components.tactileButtonFeel
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.CinemaCrimsonContainer
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OpticalIce
import com.example.ui.theme.OpticalMuted
import com.example.ui.theme.ShutterAmber
import com.example.ui.theme.ShutterAmberContainer
import com.example.ui.theme.SlateOutline

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var isAutoChecking by remember { mutableStateOf(true) }
    var isSigningIn by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        GoogleAuthHelper.attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isAutoChecking = false
                onAuthSuccess()
            },
            onUnauthenticated = {
                isAutoChecking = false
            },
            scope = scope
        )
    }

    val onSignInClick = {
        errorMessage = null
        isSigningIn = true
        GoogleAuthHelper.onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = {
                isSigningIn = false
                onAuthSuccess()
            },
            onAuthError = { msg ->
                isSigningIn = false
                errorMessage = msg
            },
            scope = scope,
            onAuthCancelled = {
                isSigningIn = false
            }
        )
    }

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF151923), ObsidianBlack)
                )
            )
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp)
    ) {
        val isLandscape = maxWidth > maxHeight

        if (isLandscape) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 680.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(CarbonSurface)
                    .border(1.dp, SlateOutline, RoundedCornerShape(24.dp))
                    .padding(horizontal = 26.dp, vertical = 22.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(0.85f)
                ) {
                    AuthBrandHeader(compact = true)
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(180.dp)
                        .background(SlateOutline.copy(alpha = 0.7f))
                )

                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1.15f)
                ) {
                    AuthActionContent(
                        isAutoChecking = isAutoChecking,
                        isSigningIn = isSigningIn,
                        errorMessage = errorMessage,
                        textAlign = TextAlign.Start,
                        onSignInClick = onSignInClick
                    )
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(CarbonSurface)
                    .border(1.dp, SlateOutline, RoundedCornerShape(26.dp))
                    .padding(horizontal = 24.dp, vertical = 32.dp)
            ) {
                AuthBrandHeader(compact = false)
                AuthActionContent(
                    isAutoChecking = isAutoChecking,
                    isSigningIn = isSigningIn,
                    errorMessage = errorMessage,
                    textAlign = TextAlign.Center,
                    onSignInClick = onSignInClick
                )
            }
        }
    }
}

@Composable
private fun AuthBrandHeader(compact: Boolean) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(if (compact) 72.dp else 84.dp)
            .clip(CircleShape)
            .background(ShutterAmberContainer)
            .border(2.dp, ShutterAmber, CircleShape)
    ) {
        Icon(
            imageVector = Icons.Rounded.CameraAlt,
            contentDescription = "Logo CapLensa",
            tint = ShutterAmber,
            modifier = Modifier.size(if (compact) 34.dp else 40.dp)
        )
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = "CapLensa",
            style = MaterialTheme.typography.headlineMedium,
            color = OpticalIce
        )
        Text(
            text = "Masuk dengan Akun Google",
            style = MaterialTheme.typography.titleMedium,
            color = ShutterAmber,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun AuthActionContent(
    isAutoChecking: Boolean,
    isSigningIn: Boolean,
    errorMessage: String?,
    textAlign: TextAlign,
    onSignInClick: () -> Unit
) {
    Text(
        text = "Login akun Google wajib dilakukan sebelum menggunakan kamera, stempel otomatis, filter warna, dan galeri CapLensa.",
        style = MaterialTheme.typography.bodyMedium,
        color = OpticalMuted,
        textAlign = textAlign,
        lineHeight = 20.sp
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GunmetalElevated)
            .border(1.dp, SlateOutline, RoundedCornerShape(14.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Lock,
            contentDescription = null,
            tint = ShutterAmber,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = "Autentikasi Google aman menggunakan Credential Manager Android.",
            style = MaterialTheme.typography.bodyMedium,
            fontSize = 12.sp,
            color = OpticalMuted
        )
    }

    AnimatedVisibility(visible = errorMessage != null) {
        errorMessage?.let { msg ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(CinemaCrimsonContainer)
                    .border(1.dp, CinemaCrimson.copy(alpha = 0.7f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = CinemaCrimson,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = msg,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.sp,
                    color = OpticalIce
                )
            }
        }
    }

    val signInInteraction = remember { MutableInteractionSource() }
    Button(
        onClick = onSignInClick,
        enabled = !isSigningIn && !isAutoChecking,
        interactionSource = signInInteraction,
        colors = ButtonDefaults.buttonColors(
            containerColor = ShutterAmber,
            contentColor = ObsidianBlack,
            disabledContainerColor = ShutterAmberContainer,
            disabledContentColor = OpticalMuted
        ),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .tactileButtonFeel(
                interactionSource = signInInteraction,
                enabled = !isSigningIn && !isAutoChecking,
                bevelColor = Color(0xFFB37400),
                bevelCornerRadius = 16.dp
            )
            .testTag("google_sign_in_button")
    ) {
        if (isSigningIn || isAutoChecking) {
            CircularProgressIndicator(
                color = ObsidianBlack,
                strokeWidth = 2.2.dp,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = if (isAutoChecking) "Memeriksa sesi Google…" else "Menghubungkan ke Google…",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Login,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = "Masuk dengan Google",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
