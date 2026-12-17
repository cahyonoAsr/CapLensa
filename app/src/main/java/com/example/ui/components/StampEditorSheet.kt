package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.model.DateFormatStyle
import com.example.model.StampColorPresets
import com.example.model.StampFontStyle
import com.example.model.StampPosition
import com.example.model.WatermarkConfig
import com.example.model.WatermarkTemplate
import com.example.ui.theme.CarbonSurface
import com.example.ui.theme.GunmetalElevated
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.ObsidianBlack
import com.example.ui.theme.OpticalIce
import com.example.ui.theme.OpticalMuted
import com.example.ui.theme.PlusJakartaSansFamily
import com.example.ui.theme.ShutterAmber
import com.example.ui.theme.ShutterAmberBright
import com.example.ui.theme.ShutterAmberContainer
import com.example.ui.theme.SlateOutline
import com.example.ui.theme.TelemetryEmerald
import com.example.ui.theme.resolveStampFontFamily
import java.util.Calendar
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun StampEditorSheet(
    watermark: WatermarkConfig,
    liveFormattedDateTime: String,
    isFetchingGps: Boolean,
    canEditTimeAndLocation: Boolean,
    onDismiss: () -> Unit,
    onSelectTemplate: (WatermarkTemplate) -> Unit,
    onSelectPosition: (StampPosition) -> Unit,
    onUpdateWatermark: ((WatermarkConfig) -> WatermarkConfig) -> Unit,
    onToggleAutoTime: (Boolean) -> Unit,
    onPickManualDateMillis: (Long) -> Unit,
    onPickManualTime: (Int, Int) -> Unit,
    onSelectDateFormat: (DateFormatStyle) -> Unit,
    onRequestGpsLocation: () -> Unit,
    onSaveLocationPreset: (String) -> Unit,
    onRemoveLocationPreset: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember(canEditTimeAndLocation) { mutableIntStateOf(0) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = CarbonSurface,
        contentColor = OpticalIce,
        scrimColor = Color.Black.copy(alpha = 0.45f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .displayCutoutPadding()
                .padding(bottom = 16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Studio Stempel & Watermark",
                        style = MaterialTheme.typography.titleLarge,
                        color = OpticalIce
                    )
                    Text(
                        text = liveFormattedDateTime,
                        style = MaterialTheme.typography.labelMedium,
                        color = ShutterAmber
                    )
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_stamp_sheet_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Tutup", tint = OpticalMuted)
                }
            }

            Spacer(Modifier.height(10.dp))

            val tabs = if (canEditTimeAndLocation) {
                listOf("Gaya Stempel", "Waktu & Nama", "Lokasi")
            } else {
                listOf("Gaya Stempel", "Nama & Info")
            }
            val safeSelectedTab = selectedTab.coerceIn(0, tabs.lastIndex)
            TabRow(
                selectedTabIndex = safeSelectedTab,
                containerColor = CarbonSurface,
                contentColor = ShutterAmber,
                indicator = { tabPositions ->
                    TabRowDefaults.SecondaryIndicator(
                        modifier = Modifier.tabIndicatorOffset(tabPositions[safeSelectedTab]),
                        color = ShutterAmber
                    )
                }
            ) {
                tabs.forEachIndexed { idx, title ->
                    Tab(
                        selected = safeSelectedTab == idx,
                        onClick = { selectedTab = idx },
                        modifier = Modifier.testTag("stamp_tab_$idx"),
                        text = {
                            Text(
                                text = title,
                                fontWeight = if (safeSelectedTab == idx) FontWeight.Bold else FontWeight.Medium,
                                color = if (safeSelectedTab == idx) ShutterAmber else OpticalMuted
                            )
                        }
                    )
                }
            }

            AnimatedContent(
                targetState = safeSelectedTab,
                transitionSpec = {
                    val forward = targetState >= initialState
                    (fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                        slideInHorizontally(tween(210, easing = FastOutSlowInEasing)) { if (forward) it / 10 else -it / 10 }) togetherWith
                        (fadeOut(tween(130, easing = FastOutSlowInEasing)) +
                            slideOutHorizontally(tween(150, easing = FastOutSlowInEasing)) { if (forward) -it / 12 else it / 12 })
                },
                label = "stamp_editor_tab_content"
            ) { activeTab ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (activeTab) {
                    0 -> {
                        // Template gallery
                        Text(
                            text = "Pilih Gaya Watermark (${WatermarkTemplate.entries.size - 1} Template)",
                            style = MaterialTheme.typography.titleMedium,
                            color = OpticalIce
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            WatermarkTemplate.entries.chunked(2).forEach { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { tpl ->
                                        val isSelected = watermark.template == tpl
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .tactileSurfaceClickable(
                                                    shape = RoundedCornerShape(14.dp),
                                                    backgroundColor = if (isSelected) ShutterAmberContainer else GunmetalElevated,
                                                    borderColor = if (isSelected) ShutterAmber else SlateOutline,
                                                    borderWidth = if (isSelected) 1.5.dp else 1.dp,
                                                    pressScale = 0.90f,
                                                    pressTranslateY = 3.5.dp,
                                                    restElevation = 4.dp,
                                                    onClick = { onSelectTemplate(tpl) }
                                                )
                                                .padding(12.dp)
                                                .testTag("template_${tpl.name.lowercase()}")
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = tpl.label,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = if (isSelected) ShutterAmber else OpticalIce,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.weight(1f)
                                                    )
                                                    if (isSelected) {
                                                        Icon(
                                                            imageVector = Icons.Rounded.Check,
                                                            contentDescription = null,
                                                            tint = ShutterAmber,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    text = tpl.description,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontSize = 11.sp,
                                                    color = OpticalMuted,
                                                    maxLines = 2,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                    if (rowItems.size == 1) {
                                        Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        if (watermark.template != WatermarkTemplate.NONE && !watermark.template.usesFrameBorder) {
                            Text(
                                text = "Posisi Stempel",
                                style = MaterialTheme.typography.titleMedium,
                                color = OpticalIce
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                StampPosition.entries.forEach { pos ->
                                    FilterChip(
                                        selected = watermark.position == pos,
                                        onClick = { onSelectPosition(pos) },
                                        label = { Text(pos.label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = ShutterAmberContainer,
                                            selectedLabelColor = ShutterAmber
                                        ),
                                        modifier = Modifier.testTag("stamp_pos_${pos.name.lowercase()}")
                                    )
                                }
                            }
                        }

                        if (watermark.template != WatermarkTemplate.NONE) {
                            StampAppearanceCustomizationCard(
                                watermark = watermark,
                                liveFormattedDateTime = liveFormattedDateTime,
                                onUpdateWatermark = onUpdateWatermark
                            )
                        }
                    }

                    1 -> {
                        // Direct Editable Name, Note, Date & Time
                        SettingToggleRow(
                            title = "Tampilkan Nama / Pemilik",
                            checked = watermark.showName,
                            onCheckedChange = { checked -> onUpdateWatermark { it.copy(showName = checked) } }
                        )

                        OutlinedTextField(
                            value = watermark.photographerName,
                            onValueChange = { txt -> onUpdateWatermark { it.copy(photographerName = txt) } },
                            label = { Text("Nama Fotografer / Stempel") },
                            placeholder = { Text("Contoh: Budi Santoso / Proyek A") },
                            singleLine = true,
                            colors = darkTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("watermark_name_input")
                        )

                        OutlinedTextField(
                            value = watermark.customNote,
                            onValueChange = { txt -> onUpdateWatermark { it.copy(customNote = txt) } },
                            label = { Text("Catatan / Label Tambahan (Opsional)") },
                            placeholder = { Text("Contoh: Inspeksi Pagi, Liburan Bali") },
                            singleLine = true,
                            colors = darkTextFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("watermark_note_input")
                        )

                        SettingToggleRow(
                            title = "Tampilkan Tanggal & Waktu",
                            checked = watermark.showDateTime,
                            onCheckedChange = { checked -> onUpdateWatermark { it.copy(showDateTime = checked) } }
                        )

                        if (watermark.showDateTime) {
                            // Only privileged account (saputragadel@gmail.com) sees manual time/date editing
                            if (canEditTimeAndLocation) {
                                SettingToggleRow(
                                    title = "Waktu Otomatis (Real-time)",
                                    subtitle = if (watermark.useAutoTime) {
                                        "Mengikuti jam perangkat secara langsung"
                                    } else {
                                        "Mode Edit Manual — ubah tanggal & jam bebas"
                                    },
                                    checked = watermark.useAutoTime,
                                    onCheckedChange = onToggleAutoTime
                                )
                            }

                            if (canEditTimeAndLocation && !watermark.useAutoTime) {
                                // Live running edited clock indicator
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(ShutterAmberContainer.copy(alpha = 0.45f))
                                        .border(1.dp, ShutterAmber.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 14.dp, vertical = 10.dp)
                                ) {
                                    Column {
                                        Text(
                                            text = "Jam Berjalan Aktif",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = OpticalMuted
                                        )
                                        Text(
                                            text = liveFormattedDateTime,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.5.sp,
                                            color = ShutterAmber
                                        )
                                    }
                                    Text(
                                        text = "LIVE",
                                        fontFamily = JetBrainsMonoFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        color = ObsidianBlack,
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(TelemetryEmerald)
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }

                                // Manual Direct Date & Time Editing (privileged account only; keeps ticking!)
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = watermark.manualDateText,
                                        onValueChange = { txt -> onUpdateWatermark { it.copy(manualDateText = txt) } },
                                        label = { Text("Tanggal Manual") },
                                        placeholder = { Text("28 Nov 2026") },
                                        singleLine = true,
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { showDatePicker = true },
                                                modifier = Modifier.testTag("pick_manual_date_button")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.CalendarMonth,
                                                    contentDescription = "Pilih tanggal",
                                                    tint = ShutterAmber
                                                )
                                            }
                                        },
                                        colors = darkTextFieldColors(),
                                        modifier = Modifier
                                            .weight(1.15f)
                                            .testTag("manual_date_input")
                                    )
                                    OutlinedTextField(
                                        value = watermark.manualTimeText,
                                        onValueChange = { txt -> onUpdateWatermark { it.copy(manualTimeText = txt) } },
                                        label = { Text("Jam (HH:mm:ss)") },
                                        placeholder = { Text("19:00:00") },
                                        singleLine = true,
                                        trailingIcon = {
                                            IconButton(
                                                onClick = { showTimePicker = true },
                                                modifier = Modifier.testTag("pick_manual_time_button")
                                            ) {
                                                Icon(
                                                    Icons.Rounded.Schedule,
                                                    contentDescription = "Pilih jam",
                                                    tint = ShutterAmber
                                                )
                                            }
                                        },
                                        colors = darkTextFieldColors(),
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("manual_time_input")
                                    )
                                }
                            }

                            Text(
                                text = "Format Tampilan Tanggal & Detik",
                                style = MaterialTheme.typography.labelLarge,
                                color = OpticalMuted
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                DateFormatStyle.entries.forEach { fmt ->
                                    val selected = watermark.dateFormatStyle == fmt
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .tactileSurfaceClickable(
                                                shape = RoundedCornerShape(12.dp),
                                                backgroundColor = if (selected) ShutterAmberContainer else GunmetalElevated,
                                                borderColor = if (selected) ShutterAmber else SlateOutline,
                                                pressScale = 0.94f,
                                                pressTranslateY = 3.dp,
                                                restElevation = 3.dp,
                                                onClick = { onSelectDateFormat(fmt) }
                                            )
                                            .padding(horizontal = 14.dp, vertical = 11.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = fmt.label,
                                            fontFamily = JetBrainsMonoFamily,
                                            fontSize = 13.sp,
                                            color = if (selected) ShutterAmber else OpticalIce
                                        )
                                        if (selected) {
                                            Icon(
                                                Icons.Rounded.Check,
                                                contentDescription = null,
                                                tint = ShutterAmber,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // For non-privileged users, allow showing automatic GPS without any manual location edit UI
                        if (!canEditTimeAndLocation) {
                            SettingToggleRow(
                                title = "Tampilkan Lokasi GPS Otomatis",
                                subtitle = watermark.locationText.ifBlank { "Mengikuti lokasi GPS perangkat" },
                                checked = watermark.showLocation,
                                onCheckedChange = { checked -> onUpdateWatermark { it.copy(showLocation = checked) } }
                            )
                            SettingToggleRow(
                                title = "Sertakan Koordinat GPS",
                                subtitle = watermark.coordinatesText.ifBlank { "Otomatis terisi saat GPS dideteksi" },
                                checked = watermark.showCoordinates,
                                onCheckedChange = { checked -> onUpdateWatermark { it.copy(showCoordinates = checked) } }
                            )
                            val gpsUserInteraction = remember { MutableInteractionSource() }
                            Button(
                                onClick = onRequestGpsLocation,
                                enabled = !isFetchingGps,
                                interactionSource = gpsUserInteraction,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ShutterAmber,
                                    contentColor = ObsidianBlack
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .tactileButtonFeel(
                                        interactionSource = gpsUserInteraction,
                                        enabled = !isFetchingGps,
                                        bevelColor = Color(0xFFB37400),
                                        bevelCornerRadius = 14.dp
                                    )
                                    .testTag("fetch_gps_button")
                            ) {
                                if (isFetchingGps) {
                                    CircularProgressIndicator(
                                        color = ObsidianBlack,
                                        strokeWidth = 2.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("Mendeteksi Lokasi GPS…", fontWeight = FontWeight.Bold)
                                } else {
                                    Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Perbarui Lokasi GPS", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    2 -> if (canEditTimeAndLocation) {
                        // Customizable Location & GPS
                        SettingToggleRow(
                            title = "Tampilkan Lokasi di Foto",
                            checked = watermark.showLocation,
                            onCheckedChange = { checked -> onUpdateWatermark { it.copy(showLocation = checked) } }
                        )

                        SettingToggleRow(
                            title = "Sertakan Koordinat GPS",
                            subtitle = watermark.coordinatesText.ifBlank { "Otomatis terisi saat GPS dideteksi" },
                            checked = watermark.showCoordinates,
                            onCheckedChange = { checked -> onUpdateWatermark { it.copy(showCoordinates = checked) } }
                        )

                        val gpsAdminInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = onRequestGpsLocation,
                            enabled = !isFetchingGps,
                            interactionSource = gpsAdminInteraction,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ShutterAmber,
                                contentColor = ObsidianBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .tactileButtonFeel(
                                    interactionSource = gpsAdminInteraction,
                                    enabled = !isFetchingGps,
                                    bevelColor = Color(0xFFB37400),
                                    bevelCornerRadius = 14.dp
                                )
                                .testTag("fetch_gps_button")
                        ) {
                            if (isFetchingGps) {
                                CircularProgressIndicator(
                                    color = ObsidianBlack,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Mendeteksi Lokasi GPS…", fontWeight = FontWeight.Bold)
                            } else {
                                Icon(Icons.Rounded.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Deteksi Lokasi GPS Otomatis", fontWeight = FontWeight.Bold)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = watermark.locationText,
                                onValueChange = { txt -> onUpdateWatermark { it.copy(locationText = txt) } },
                                label = { Text("Tulis / Edit Lokasi Manual") },
                                placeholder = { Text("Contoh: Jl. Thamrin, Jakarta") },
                                singleLine = true,
                                leadingIcon = {
                                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = TelemetryEmerald)
                                },
                                colors = darkTextFieldColors(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("custom_location_input")
                            )
                            val saveLocInteraction = remember { MutableInteractionSource() }
                            OutlinedButton(
                                onClick = { onSaveLocationPreset(watermark.locationText) },
                                interactionSource = saveLocInteraction,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .height(54.dp)
                                    .tactileButtonFeel(interactionSource = saveLocInteraction)
                                    .testTag("save_location_preset_button")
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Simpan lokasi", tint = ShutterAmber)
                            }
                        }

                        if (watermark.savedLocations.isNotEmpty()) {
                            Text(
                                text = "Pilihan Lokasi Tersimpan",
                                style = MaterialTheme.typography.labelLarge,
                                color = OpticalMuted
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                watermark.savedLocations.forEach { loc ->
                                    val selected = watermark.locationText.equals(loc, ignoreCase = true)
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier
                                            .tactileSurfaceClickable(
                                                shape = CircleShape,
                                                backgroundColor = if (selected) ShutterAmberContainer else GunmetalElevated,
                                                borderColor = if (selected) ShutterAmber else SlateOutline,
                                                pressScale = 0.90f,
                                                pressTranslateY = 2.5.dp,
                                                restElevation = 2.dp,
                                                onClick = {
                                                    onUpdateWatermark { it.copy(locationText = loc, showLocation = true) }
                                                }
                                            )
                                            .padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp)
                                    ) {
                                        Text(
                                            text = loc,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = if (selected) ShutterAmber else OpticalIce,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Box(
                                            contentAlignment = Alignment.Center,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(CircleShape)
                                                .clickable { onRemoveLocationPreset(loc) }
                                        ) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "Hapus lokasi",
                                                tint = OpticalMuted,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            }
        }
    }

    if (canEditTimeAndLocation && showDatePicker) {
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = System.currentTimeMillis() + watermark.manualTimeOffsetMs
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            onPickManualDateMillis(millis)
                        }
                        showDatePicker = false
                    }
                ) { Text("Pilih", color = ShutterAmber) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Batal") }
            }
        ) {
            Box(modifier = Modifier.verticalScroll(rememberScrollState())) {
                DatePicker(state = datePickerState)
            }
        }
    }

    if (canEditTimeAndLocation && showTimePicker) {
        val cal = Calendar.getInstance().apply {
            timeInMillis = System.currentTimeMillis() + watermark.manualTimeOffsetMs
        }
        val timePickerState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = true
        )
        Dialog(onDismissRequest = { showTimePicker = false }) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(CarbonSurface)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp)
            ) {
                Text(
                    text = "Pilih Jam Stempel",
                    style = MaterialTheme.typography.titleMedium,
                    color = OpticalIce
                )
                Spacer(Modifier.height(14.dp))
                TimePicker(state = timePickerState)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = { showTimePicker = false }) { Text("Batal") }
                    TextButton(
                        onClick = {
                            onPickManualTime(timePickerState.hour, timePickerState.minute)
                            showTimePicker = false
                        }
                    ) { Text("Terapkan", color = ShutterAmber) }
                }
            }
        }
    }
}

@Composable
private fun StampAppearanceCustomizationCard(
    watermark: WatermarkConfig,
    liveFormattedDateTime: String,
    onUpdateWatermark: ((WatermarkConfig) -> WatermarkConfig) -> Unit
) {
    val hasCustomStyle = watermark.dateTimeScale != 1.0f ||
        watermark.fontScale != 1.0f ||
        watermark.dateTimeColorArgb != 0L ||
        watermark.textColorArgb != 0L ||
        watermark.fontStyle != StampFontStyle.DEFAULT

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(GunmetalElevated)
            .border(1.dp, SlateOutline, RoundedCornerShape(16.dp))
            .padding(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Ukuran, Warna & Font Stempel",
                style = MaterialTheme.typography.titleMedium,
                color = OpticalIce
            )
            if (hasCustomStyle) {
                TextButton(
                    onClick = {
                        onUpdateWatermark {
                            it.copy(
                                dateTimeScale = 1.0f,
                                fontScale = 1.0f,
                                dateTimeColorArgb = 0L,
                                textColorArgb = 0L,
                                fontStyle = StampFontStyle.DEFAULT
                            )
                        }
                    },
                    modifier = Modifier.testTag("reset_stamp_style_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset gaya stempel",
                        tint = ShutterAmber,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Reset", color = ShutterAmber, fontSize = 12.sp)
                }
            }
        }

        // Compact live style preview right inside the sheet
        val previewDateFont = resolveStampFontFamily(watermark.fontStyle, JetBrainsMonoFamily)
        val previewTextFont = resolveStampFontFamily(watermark.fontStyle, PlusJakartaSansFamily)
        val previewDateColor = if (watermark.dateTimeColorArgb != 0L) {
            Color(watermark.dateTimeColorArgb)
        } else {
            ShutterAmberBright
        }
        val previewTextColor = if (watermark.textColorArgb != 0L) {
            Color(watermark.textColorArgb)
        } else {
            Color.White
        }
        val previewBg = if (watermark.dateTimeColorArgb == 0xFF111318L || watermark.textColorArgb == 0xFF111318L) {
            Color(0xFFE5E7EB)
        } else {
            ObsidianBlack
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(2.dp),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(previewBg)
                .border(1.dp, SlateOutline, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = "PRATINJAU STEMPEL",
                style = MaterialTheme.typography.labelSmall,
                color = if (previewBg == ObsidianBlack) OpticalMuted else Color(0xFF4B5563)
            )
            if (watermark.showDateTime) {
                Text(
                    text = liveFormattedDateTime,
                    fontFamily = previewDateFont,
                    fontWeight = FontWeight.Bold,
                    fontSize = (12.5f * watermark.dateTimeScale.coerceIn(0.7f, 1.8f)).sp,
                    color = previewDateColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val sampleText = buildString {
                if (watermark.showName && watermark.photographerName.isNotBlank()) {
                    append(watermark.photographerName.trim())
                }
                if (watermark.showLocation && watermark.locationText.isNotBlank()) {
                    if (isNotEmpty()) append(" • ")
                    append(watermark.locationText.trim())
                }
            }.ifBlank { "CapLensa Studio" }
            Text(
                text = sampleText,
                fontFamily = previewTextFont,
                fontWeight = FontWeight.SemiBold,
                fontSize = (11f * watermark.fontScale.coerceIn(0.7f, 1.8f)).sp,
                color = previewTextColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // 1. Change Font Picker
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = "Ubah Font Stempel",
                style = MaterialTheme.typography.labelLarge,
                color = OpticalMuted
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StampFontStyle.entries.forEach { fontStyle ->
                    val selected = watermark.fontStyle == fontStyle
                    val chipFont = resolveStampFontFamily(fontStyle, PlusJakartaSansFamily)
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .tactileSurfaceClickable(
                                shape = RoundedCornerShape(12.dp),
                                backgroundColor = if (selected) ShutterAmberContainer else CarbonSurface,
                                borderColor = if (selected) ShutterAmber else SlateOutline,
                                borderWidth = if (selected) 1.5.dp else 1.dp,
                                pressScale = 0.86f,
                                pressTranslateY = 3.dp,
                                restElevation = 3.dp,
                                onClick = {
                                    onUpdateWatermark { it.copy(fontStyle = fontStyle) }
                                }
                            )
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                            .testTag("stamp_font_${fontStyle.name.lowercase()}")
                    ) {
                        Text(
                            text = fontStyle.label,
                            fontFamily = chipFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (fontStyle == StampFontStyle.SCRIPT) 15.sp else 13.sp,
                            color = if (selected) ShutterAmber else OpticalIce
                        )
                    }
                }
            }
        }

        // 2. Date & Time Size Scale Slider
        StampScaleSlider(
            label = "Pembesar Jam & Tanggal",
            value = watermark.dateTimeScale,
            onValueChange = { scale ->
                onUpdateWatermark { it.copy(dateTimeScale = scale.coerceIn(0.7f, 1.8f)) }
            },
            testTag = "stamp_datetime_scale_slider"
        )

        // 3. Stamp Font / Text Size Scale Slider
        StampScaleSlider(
            label = "Pembesar Font Teks",
            value = watermark.fontScale,
            onValueChange = { scale ->
                onUpdateWatermark { it.copy(fontScale = scale.coerceIn(0.7f, 1.8f)) }
            },
            testTag = "stamp_font_scale_slider"
        )

        // 4. Date & Time Color Picker
        StampColorPickerRow(
            label = "Warna Jam & Tanggal",
            selectedArgb = watermark.dateTimeColorArgb,
            onSelectColor = { argb ->
                onUpdateWatermark { it.copy(dateTimeColorArgb = argb) }
            },
            tagPrefix = "stamp_datetime_color"
        )

        // 5. Stamp Text Color Picker
        StampColorPickerRow(
            label = "Warna Teks & Font Stempel",
            selectedArgb = watermark.textColorArgb,
            onSelectColor = { argb ->
                onUpdateWatermark { it.copy(textColorArgb = argb) }
            },
            tagPrefix = "stamp_text_color"
        )
    }
}

@Composable
private fun StampScaleSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    testTag: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = OpticalIce
            )
            Text(
                text = "${(value * 100f).roundToInt()}%",
                fontFamily = JetBrainsMonoFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = ShutterAmber
            )
        }
        Slider(
            value = value.coerceIn(0.7f, 1.8f),
            onValueChange = onValueChange,
            valueRange = 0.7f..1.8f,
            steps = 21,
            colors = SliderDefaults.colors(
                thumbColor = ShutterAmber,
                activeTrackColor = ShutterAmber,
                inactiveTrackColor = SlateOutline
            ),
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
    }
}

@Composable
private fun StampColorPickerRow(
    label: String,
    selectedArgb: Long,
    onSelectColor: (Long) -> Unit,
    tagPrefix: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val selectedLabel = StampColorPresets.firstOrNull { it.argb == selectedArgb }?.label ?: "Bawaan"
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = OpticalIce
            )
            Text(
                text = selectedLabel,
                style = MaterialTheme.typography.labelMedium,
                color = ShutterAmber
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StampColorPresets.forEachIndexed { index, option ->
                val isSelected = selectedArgb == option.argb
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(48.dp)
                        .tactileClickable(
                            pressScale = 0.80f,
                            pressTranslateY = 3.dp,
                            onClick = { onSelectColor(option.argb) }
                        )
                        .clip(CircleShape)
                        .testTag("${tagPrefix}_$index")
                ) {
                    val isDefault = option.argb == 0L
                    val swatchModifier = if (isDefault) {
                        Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.sweepGradient(
                                    listOf(
                                        ShutterAmber,
                                        Color.White,
                                        TelemetryEmerald,
                                        Color(0xFF38BDF8),
                                        ShutterAmber
                                    )
                                )
                            )
                    } else {
                        Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color(option.argb))
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = swatchModifier.border(
                            width = if (isSelected) 2.5.dp else 1.2.dp,
                            color = if (isSelected) ShutterAmber else Color.White.copy(alpha = 0.45f),
                            shape = CircleShape
                        )
                    ) {
                        if (isSelected) {
                            val checkTint = when (option.argb) {
                                0xFFFFFFFFL, 0xFFFBBF24L -> ObsidianBlack
                                else -> Color.White
                            }
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Warna ${option.label} dipilih",
                                tint = checkTint,
                                modifier = Modifier.size(16.dp)
                            )
                        } else if (isDefault) {
                            Text(
                                text = "A",
                                fontFamily = JetBrainsMonoFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                color = ObsidianBlack
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun SettingToggleRow(
    title: String,
    subtitle: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(GunmetalElevated)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium, color = OpticalIce)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    fontSize = 11.5.sp,
                    color = OpticalMuted
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = ObsidianBlack,
                checkedTrackColor = ShutterAmber
            )
        )
    }
}

@Composable
internal fun darkTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ShutterAmber,
    unfocusedBorderColor = SlateOutline,
    focusedLabelColor = ShutterAmber,
    unfocusedLabelColor = OpticalMuted,
    focusedTextColor = OpticalIce,
    unfocusedTextColor = OpticalIce,
    cursorColor = ShutterAmber
)
