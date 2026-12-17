package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EditLocationAlt
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PeopleOutline
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.GoogleAuthHelper
import com.example.model.UserAccount
import com.example.model.UserListUiState
import com.example.ui.components.darkTextFieldColors
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.CinemaCrimson
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OpticalIce
import com.example.ui.theme.OpticalMuted
import com.example.ui.theme.ShutterAmber
import com.example.ui.theme.ShutterAmberContainer
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.TelemetryEmerald
import com.example.ui.theme.TelemetryEmeraldContainer
import com.example.viewmodel.UserManagementViewModel
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun UserManagementScreen(
    viewModel: UserManagementViewModel,
    onBack: () -> Unit
) {
    val usersState by viewModel.usersState.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var showAddUserDialog by remember { mutableStateOf(false) }
    var editingUser by remember { mutableStateOf<UserAccount?>(null) }
    var deletingUser by remember { mutableStateOf<UserAccount?>(null) }

    BackHandler(onBack = onBack)

    LaunchedEffect(actionMessage) {
        actionMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionMessage()
        }
    }

    Scaffold(
        containerColor = ObsidianBlack,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddUserDialog = true },
                containerColor = ShutterAmber,
                contentColor = ObsidianBlack,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.PersonAdd,
                        contentDescription = "Tambah User"
                    )
                },
                text = {
                    Text(
                        text = "Tambah User",
                        fontWeight = FontWeight.Bold
                    )
                },
                modifier = Modifier
                    .navigationBarsPadding()
                    .displayCutoutPadding()
                    .testTag("add_user_button")
            )
        },
        modifier = Modifier.fillMaxSize()
    ) { innerPadding ->
        BoxWithConstraints(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
                .displayCutoutPadding()
        ) {
            val isWideLandscape = maxWidth >= 600.dp

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = if (isWideLandscape) 940.dp else 680.dp)
            ) {
                // Top Bar
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = if (isWideLandscape) 6.dp else 12.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("user_management_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Kembali ke kamera",
                            tint = OpticalIce
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Pengaturan User",
                            style = MaterialTheme.typography.titleLarge,
                            color = OpticalIce
                        )
                        Text(
                            text = "Super User • ${GoogleAuthHelper.SUPER_USER_EMAIL}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ShutterAmber,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ShutterAmberContainer)
                            .border(1.dp, ShutterAmber.copy(alpha = 0.6f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AdminPanelSettings,
                            contentDescription = "Super User",
                            tint = ShutterAmber,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }

                // Body
                when (val state = usersState) {
                    is UserListUiState.Loading -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                CircularProgressIndicator(color = ShutterAmber)
                                Spacer(Modifier.height(12.dp))
                                Text(
                                    text = "Memuat daftar user…",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OpticalMuted
                                )
                            }
                        }
                    }

                    is UserListUiState.Error -> {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(CarbonSurface)
                                    .border(1.dp, CinemaCrimson.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                                    .padding(20.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = CinemaCrimson,
                                    modifier = Modifier.size(36.dp)
                                )
                                Text(
                                    text = "Gagal Memuat Daftar User",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = OpticalIce
                                )
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = OpticalMuted,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    is UserListUiState.Success -> {
                        val users = state.users
                        val blockedCount = users.count { it.blocked }
                        val editAccessCount = users.count { it.allowEditTimeAndLocation && !it.blocked }

                        // Summary Telemetry Strip
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            SummaryStatChip(
                                label = "Total User",
                                value = "${users.size}",
                                accent = ShutterAmber,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryStatChip(
                                label = "Izin Edit",
                                value = "$editAccessCount",
                                accent = TelemetryEmerald,
                                modifier = Modifier.weight(1f)
                            )
                            SummaryStatChip(
                                label = "Diblokir",
                                value = "$blockedCount",
                                accent = CinemaCrimson,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Spacer(Modifier.height(8.dp))

                        if (users.isEmpty()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(24.dp)
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(CarbonSurface)
                                        .border(1.dp, SlateOutline, RoundedCornerShape(20.dp))
                                        .padding(24.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PeopleOutline,
                                        contentDescription = null,
                                        tint = OpticalMuted,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Text(
                                        text = "Belum Ada Akun User",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = OpticalIce
                                    )
                                    Text(
                                        text = "Tekan tombol Tambah User di bawah untuk menambahkan akun Google user serta mengatur izin akses edit waktu & lokasi.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = OpticalMuted,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(if (isWideLandscape) 2 else 1),
                                contentPadding = PaddingValues(
                                    start = 16.dp,
                                    end = 16.dp,
                                    top = 8.dp,
                                    bottom = 96.dp
                                ),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(
                                    items = users,
                                    key = { it.id.ifBlank { it.email } }
                                ) { account ->
                                    ManagedUserCard(
                                        account = account,
                                        enabled = !isSubmitting,
                                        onToggleEditTimeLocation = {
                                            viewModel.toggleEditTimeLocationAccess(account)
                                        },
                                        onEdit = { editingUser = account },
                                        onDelete = { deletingUser = account },
                                        onToggleBlock = { viewModel.toggleBlockUser(account) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add User Dialog (Super User only)
    if (showAddUserDialog) {
        AddUserDialog(
            isSubmitting = isSubmitting,
            onDismiss = { showAddUserDialog = false },
            onAdd = { email, name, note, allowEdit ->
                viewModel.addUser(
                    email = email,
                    displayName = name,
                    note = note,
                    allowEditTimeAndLocation = allowEdit,
                    onSuccess = { showAddUserDialog = false }
                )
            }
        )
    }

    // Edit User Dialog
    editingUser?.let { target ->
        EditUserDialog(
            account = target,
            isSubmitting = isSubmitting,
            onDismiss = { editingUser = null },
            onSave = { name, note, blocked, allowEdit ->
                viewModel.editUser(target, name, note, blocked, allowEdit)
                editingUser = null
            }
        )
    }

    // Delete Confirmation Dialog
    deletingUser?.let { target ->
        AlertDialog(
            onDismissRequest = { deletingUser = null },
            containerColor = CarbonSurface,
            titleContentColor = OpticalIce,
            textContentColor = OpticalMuted,
            title = { Text("Hapus Akun User?") },
            text = {
                Text(
                    "User ${target.email} akan dihapus dari daftar Pengaturan User. Jika Anda ingin mencegah user ini masuk dengan pesan 'Aplikasi Rusak', gunakan tombol Blok."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.deleteUser(target)
                        deletingUser = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CinemaCrimson,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.testTag("confirm_delete_user_button")
                ) {
                    Text("Hapus", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingUser = null }) {
                    Text("Batal", color = OpticalIce)
                }
            }
        )
    }
}

@Composable
private fun AddUserDialog(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onAdd: (email: String, name: String, note: String, allowEditTimeAndLocation: Boolean) -> Unit
) {
    var email by remember { mutableStateOf("") }
    var displayName by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var allowEditTimeAndLocation by remember { mutableStateOf(true) }
    var localError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        containerColor = CarbonSurface,
        titleContentColor = OpticalIce,
        textContentColor = OpticalMuted,
        title = {
            Column {
                Text("Tambah User Baru", style = MaterialTheme.typography.titleLarge, color = OpticalIce)
                Text(
                    "Atur email user dan izin akses edit waktu & lokasi",
                    style = MaterialTheme.typography.bodySmall,
                    color = OpticalMuted
                )
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = email,
                    onValueChange = {
                        if (it.length <= 128) {
                            email = it
                            localError = null
                        }
                    },
                    label = { Text("Email Akun Google User") },
                    placeholder = { Text("contoh: user@gmail.com") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    colors = darkTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_user_email_input")
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 100) displayName = it },
                    label = { Text("Nama User (Opsional)") },
                    placeholder = { Text("Contoh: Budi Santoso") },
                    singleLine = true,
                    colors = darkTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_user_name_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 300) note = it },
                    label = { Text("Catatan (Opsional)") },
                    placeholder = { Text("Contoh: Petugas Lapangan") },
                    maxLines = 2,
                    colors = darkTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("add_user_note_input")
                )
                // Permission Toggle: Izin Edit Waktu & Lokasi
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GunmetalElevated)
                        .border(
                            1.dp,
                            if (allowEditTimeAndLocation) ShutterAmber.copy(alpha = 0.65f) else SlateOutline,
                            RoundedCornerShape(12.dp)
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Izin Edit Waktu & Lokasi",
                            style = MaterialTheme.typography.titleSmall,
                            color = OpticalIce
                        )
                        Text(
                            text = if (allowEditTimeAndLocation) {
                                "Aktif — boleh edit waktu & lokasi manual"
                            } else {
                                "Nonaktif — hanya waktu & GPS otomatis"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (allowEditTimeAndLocation) TelemetryEmerald else OpticalMuted
                        )
                    }
                    Switch(
                        checked = allowEditTimeAndLocation,
                        onCheckedChange = { allowEditTimeAndLocation = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBlack,
                            checkedTrackColor = ShutterAmber
                        ),
                        modifier = Modifier.testTag("add_user_edit_permission_switch")
                    )
                }
                if (localError != null) {
                    Text(
                        text = localError!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = CinemaCrimson
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val trimmed = email.trim().lowercase()
                    when {
                        trimmed.isEmpty() || !trimmed.contains("@") || !trimmed.contains(".") -> {
                            localError = "Masukkan alamat email Google yang valid."
                        }
                        GoogleAuthHelper.isSuperUserEmail(trimmed) -> {
                            localError = "Email ini adalah akun Super User."
                        }
                        else -> onAdd(trimmed, displayName, note, allowEditTimeAndLocation)
                    }
                },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ShutterAmber,
                    contentColor = ObsidianBlack
                ),
                modifier = Modifier.testTag("confirm_add_user_button")
            ) {
                Text("Tambah", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Batal", color = OpticalIce)
            }
        }
    )
}

@Composable
private fun SummaryStatChip(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(CarbonSurface)
            .border(1.dp, SlateOutline, RoundedCornerShape(14.dp))
            .padding(vertical = 10.dp, horizontal = 8.dp)
    ) {
        Text(
            text = value,
            fontFamily = JetBrainsMonoFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 18.sp,
            color = accent
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = OpticalMuted
        )
    }
}

@Composable
private fun ManagedUserCard(
    account: UserAccount,
    enabled: Boolean,
    onToggleEditTimeLocation: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleBlock: () -> Unit
) {
    val keyTag = account.id.ifBlank { GoogleAuthHelper.emailToDocId(account.email) }
    val lastLoginFormatted = remember(account.lastLoginAt) {
        account.lastLoginAt?.toDate()?.let { date ->
            SimpleDateFormat("dd MMM yyyy • HH:mm", Locale.forLanguageTag("id-ID")).format(date)
        } ?: "Belum pernah login"
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(CarbonSurface)
            .border(
                width = 1.dp,
                color = if (account.blocked) CinemaCrimson.copy(alpha = 0.65f) else SlateOutline,
                shape = RoundedCornerShape(18.dp)
            )
            .padding(14.dp)
            .testTag("managed_user_card_$keyTag")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(if (account.blocked) CinemaCrimson.copy(alpha = 0.18f) else GunmetalElevated)
                    .border(
                        1.dp,
                        if (account.blocked) CinemaCrimson else SlateOutline,
                        CircleShape
                    )
            ) {
                Icon(
                    imageVector = if (account.blocked) Icons.Rounded.Block else Icons.Rounded.Person,
                    contentDescription = null,
                    tint = if (account.blocked) CinemaCrimson else ShutterAmber,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = account.displayName.ifBlank { account.email.substringBefore("@") },
                    style = MaterialTheme.typography.titleMedium,
                    color = OpticalIce,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = account.email,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 12.5.sp,
                    color = OpticalMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Login: $lastLoginFormatted",
                    fontFamily = JetBrainsMonoFamily,
                    fontSize = 10.5.sp,
                    color = OpticalMuted.copy(alpha = 0.85f)
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (account.blocked) CinemaCrimson.copy(alpha = 0.2f)
                        else TelemetryEmeraldContainer
                    )
                    .border(
                        1.dp,
                        if (account.blocked) CinemaCrimson else TelemetryEmerald,
                        CircleShape
                    )
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (account.blocked) "DIBLOKIR" else "USER AKTIF",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    color = if (account.blocked) CinemaCrimson else TelemetryEmerald
                )
            }
        }

        // Quick Toggle for Edit Time & Location Access Permission
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(GunmetalElevated)
                .border(
                    1.dp,
                    if (account.allowEditTimeAndLocation) ShutterAmber.copy(alpha = 0.55f) else SlateOutline,
                    RoundedCornerShape(12.dp)
                )
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f).padding(end = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.EditLocationAlt,
                    contentDescription = null,
                    tint = if (account.allowEditTimeAndLocation) ShutterAmber else OpticalMuted,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Izin Edit Waktu & Lokasi",
                        style = MaterialTheme.typography.titleSmall,
                        color = OpticalIce
                    )
                    Text(
                        text = if (account.allowEditTimeAndLocation) {
                            "Aktif — user dapat edit waktu & lokasi"
                        } else {
                            "Nonaktif — otomatis jam & GPS perangkat"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontSize = 11.sp,
                        color = if (account.allowEditTimeAndLocation) TelemetryEmerald else OpticalMuted
                    )
                }
            }
            Switch(
                checked = account.allowEditTimeAndLocation,
                onCheckedChange = { onToggleEditTimeLocation() },
                enabled = enabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = ObsidianBlack,
                    checkedTrackColor = ShutterAmber
                ),
                modifier = Modifier.testTag("toggle_edit_permission_switch_$keyTag")
            )
        }

        if (account.note.isNotBlank()) {
            Text(
                text = "Catatan: ${account.note}",
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 12.sp,
                color = OpticalIce.copy(alpha = 0.85f),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(GunmetalElevated)
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            )
        }

        // Action Row: Edit | Hapus | Blok (or Buka)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedButton(
                onClick = onEdit,
                enabled = enabled,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("edit_user_button_$keyTag")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "Edit user",
                    tint = ShutterAmber,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("Edit", color = OpticalIce, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            }

            OutlinedButton(
                onClick = onDelete,
                enabled = enabled,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("delete_user_button_$keyTag")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Delete,
                    contentDescription = "Hapus user",
                    tint = CinemaCrimson,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("Hapus", color = OpticalIce, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            }

            Button(
                onClick = onToggleBlock,
                enabled = enabled,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (account.blocked) TelemetryEmerald else CinemaCrimson,
                    contentColor = if (account.blocked) ObsidianBlack else Color.White
                ),
                modifier = Modifier
                    .weight(1.1f)
                    .height(48.dp)
                    .testTag("block_user_button_$keyTag")
            ) {
                Icon(
                    imageVector = if (account.blocked) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
                    contentDescription = if (account.blocked) "Buka blokir user" else "Blokir user",
                    modifier = Modifier.size(16.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(
                    text = if (account.blocked) "Buka" else "Blok",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun EditUserDialog(
    account: UserAccount,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, Boolean, Boolean) -> Unit
) {
    var displayName by remember(account.email) { mutableStateOf(account.displayName) }
    var note by remember(account.email) { mutableStateOf(account.note) }
    var blocked by remember(account.email) { mutableStateOf(account.blocked) }
    var allowEditTimeAndLocation by remember(account.email) {
        mutableStateOf(account.allowEditTimeAndLocation)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CarbonSurface,
        titleContentColor = OpticalIce,
        textContentColor = OpticalMuted,
        title = {
            Column {
                Text("Edit Akun User", style = MaterialTheme.typography.titleLarge, color = OpticalIce)
                Text(account.email, style = MaterialTheme.typography.labelMedium, color = ShutterAmber)
            }
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { if (it.length <= 100) displayName = it },
                    label = { Text("Nama User") },
                    singleLine = true,
                    colors = darkTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_user_name_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 300) note = it },
                    label = { Text("Catatan Super User (Opsional)") },
                    maxLines = 2,
                    colors = darkTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("edit_user_note_input")
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GunmetalElevated)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Izin Edit Waktu & Lokasi",
                            style = MaterialTheme.typography.titleSmall,
                            color = OpticalIce
                        )
                        Text(
                            text = if (allowEditTimeAndLocation) "Aktif" else "Nonaktif",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (allowEditTimeAndLocation) TelemetryEmerald else OpticalMuted
                        )
                    }
                    Switch(
                        checked = allowEditTimeAndLocation,
                        onCheckedChange = { allowEditTimeAndLocation = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBlack,
                            checkedTrackColor = ShutterAmber
                        ),
                        modifier = Modifier.testTag("edit_user_edit_permission_switch")
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GunmetalElevated)
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        Text(
                            text = "Status Blokir",
                            style = MaterialTheme.typography.titleSmall,
                            color = OpticalIce
                        )
                        Text(
                            text = if (blocked) "Diblokir (pesan 'Aplikasi Rusak')" else "Aktif",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (blocked) CinemaCrimson else TelemetryEmerald
                        )
                    }
                    Switch(
                        checked = blocked,
                        onCheckedChange = { blocked = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = CinemaCrimson
                        ),
                        modifier = Modifier.testTag("edit_user_blocked_switch")
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(displayName, note, blocked, allowEditTimeAndLocation) },
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ShutterAmber,
                    contentColor = ObsidianBlack
                ),
                modifier = Modifier.testTag("save_user_edit_button")
            ) {
                Text("Simpan", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Batal", color = OpticalIce)
            }
        }
    )
}
