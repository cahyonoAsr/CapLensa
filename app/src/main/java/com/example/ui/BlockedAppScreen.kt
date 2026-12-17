package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OpticalIce
import com.example.ui.theme.OpticalMuted
import kotlinx.coroutines.delay

@Composable
fun BlockedAppScreen(
    onForceCloseApp: () -> Unit
) {
    var secondsLeft by remember { mutableIntStateOf(3) }

    // Prevent back button bypass; pressing back also closes the app immediately
    BackHandler(enabled = true) {
        onForceCloseApp()
    }

    LaunchedEffect(Unit) {
        for (remaining in 3 downTo 1) {
            secondsLeft = remaining
            delay(1000L)
        }
        onForceCloseApp()
    }

    BoxWithConstraints(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(24.dp)
    ) {
        val isLandscape = maxWidth > maxHeight

        if (isLandscape) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(CarbonSurface)
                    .border(1.5.dp, CinemaCrimson.copy(alpha = 0.75f), RoundedCornerShape(24.dp))
                    .padding(24.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(CinemaCrimson.copy(alpha = 0.16f))
                        .border(2.dp, CinemaCrimson, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = "Aplikasi Rusak",
                        tint = CinemaCrimson,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "Aplikasi Rusak",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = OpticalIce,
                        modifier = Modifier.testTag("blocked_message_text")
                    )
                    Text(
                        text = "Aplikasi akan ditutup otomatis dalam $secondsLeft detik.",
                        fontFamily = JetBrainsMonoFamily,
                        style = MaterialTheme.typography.bodyMedium,
                        color = OpticalMuted
                    )
                    Button(
                        onClick = onForceCloseApp,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CinemaCrimson,
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("close_blocked_app_button")
                    ) {
                        Text("Tutup Aplikasi", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(CarbonSurface)
                    .border(1.5.dp, CinemaCrimson.copy(alpha = 0.75f), RoundedCornerShape(24.dp))
                    .padding(28.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(CinemaCrimson.copy(alpha = 0.16f))
                        .border(2.dp, CinemaCrimson, CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Block,
                        contentDescription = "Aplikasi Rusak",
                        tint = CinemaCrimson,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Text(
                    text = "Aplikasi Rusak",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = OpticalIce,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.testTag("blocked_message_text")
                )

                Text(
                    text = "Aplikasi akan ditutup otomatis dalam $secondsLeft detik.",
                    fontFamily = JetBrainsMonoFamily,
                    style = MaterialTheme.typography.bodyMedium,
                    color = OpticalMuted,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(4.dp))

                Button(
                    onClick = onForceCloseApp,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CinemaCrimson,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("close_blocked_app_button")
                ) {
                    Text("Tutup Aplikasi", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
