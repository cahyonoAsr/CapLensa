package com.example.ui

import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelectAll
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.CapturedMediaItem
import com.example.model.PhotoEditParams
import com.example.ui.components.SmoothTransitions
import com.example.ui.components.tactileButtonFeel
import com.example.ui.components.tactileSurfaceClickable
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class GalleryFilter(val label: String) {
    ALL("Semua"),
    PHOTOS("Foto"),
    VIDEOS("Video"),
    MARKED("Ditandai")
}

private enum class GallerySubView {
    GRID,
    VIEWER,
    EDITOR
}

@Composable
fun GalleryGridScreen(
    items: List<CapturedMediaItem>,
    markedMediaUris: Set<String>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onToggleMarkMedia: (Uri) -> Unit,
    onSetMarkedBatch: (Set<Uri>, Boolean) -> Unit,
    onDeleteItem: (CapturedMediaItem) -> Unit,
    onDeleteItems: (List<CapturedMediaItem>) -> Unit,
    onSaveEditedPhoto: (Uri, PhotoEditParams, (Uri?) -> Unit) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf(GalleryFilter.ALL) }
    var viewingIndex by remember { mutableStateOf<Int?>(null) }
    var editingItem by remember { mutableStateOf<CapturedMediaItem?>(null) }
    var isSelectionMode by remember { mutableStateOf(false) }
    var selectedUris by remember { mutableStateOf<Set<Uri>>(emptySet()) }

    val filteredItems = remember(items, selectedFilter, markedMediaUris) {
        when (selectedFilter) {
            GalleryFilter.ALL -> items
            GalleryFilter.PHOTOS -> items.filter { !it.isVideo }
            GalleryFilter.VIDEOS -> items.filter { it.isVideo }
            GalleryFilter.MARKED -> items.filter { it.uri.toString() in markedMediaUris }
        }
    }

    // Keep selection set in sync if items are deleted or filtered out
    LaunchedEffect(items) {
        val existingUris = items.map { it.uri }.toSet()
        val pruned = selectedUris.intersect(existingUris)
        if (pruned != selectedUris) {
            selectedUris = pruned
        }
        if (pruned.isEmpty() && isSelectionMode && items.isEmpty()) {
            isSelectionMode = false
        }
    }

    // Close detail viewer cleanly if items shrink past selected index
    LaunchedEffect(filteredItems.size) {
        val current = viewingIndex
        if (current != null && filteredItems.isEmpty()) {
            viewingIndex = null
        } else if (current != null && current >= filteredItems.size) {
            viewingIndex = filteredItems.lastIndex
        }
    }

    BackHandler {
        when {
            editingItem != null -> editingItem = null
            viewingIndex != null -> viewingIndex = null
            isSelectionMode -> {
                isSelectionMode = false
                selectedUris = emptySet()
            }
            else -> onBack()
        }
    }

    val currentView = when {
        editingItem != null -> GallerySubView.EDITOR
        viewingIndex != null && filteredItems.isNotEmpty() -> GallerySubView.VIEWER
        else -> GallerySubView.GRID
    }

    AnimatedContent(
        targetState = currentView,
        transitionSpec = { SmoothTransitions.viewerEnter togetherWith SmoothTransitions.viewerExit },
        label = "gallery_subview_transition"
    ) { subView ->
        when (subView) {
            GallerySubView.EDITOR -> {
                val target = editingItem
                if (target != null) {
                    GalleryPhotoEditorScreen(
                        item = target,
                        onCancel = { editingItem = null },
                        onSave = { edits, onDone ->
                            onSaveEditedPhoto(target.uri, edits) { savedUri ->
                                onDone()
                                if (savedUri != null) {
                                    editingItem = null
                                    viewingIndex = null
                                    isSelectionMode = false
                                    selectedUris = emptySet()
                                }
                            }
                        }
                    )
                }
            }

            GallerySubView.VIEWER -> {
                val detailIdx = (viewingIndex ?: 0).coerceIn(0, (filteredItems.size - 1).coerceAtLeast(0))
                if (filteredItems.isNotEmpty()) {
                    MediaDetailViewer(
                        items = filteredItems,
                        initialIndex = detailIdx,
                        markedMediaUris = markedMediaUris,
                        onBackToGrid = { viewingIndex = null },
                        onToggleMark = onToggleMarkMedia,
                        onEditPhoto = { photoItem -> editingItem = photoItem },
                        onDeleteItem = onDeleteItem
                    )
                }
            }

            GallerySubView.GRID -> {
                GalleryGridContent(
                    allItems = items,
                    filteredItems = filteredItems,
                    markedMediaUris = markedMediaUris,
                    selectedFilter = selectedFilter,
                    isLoading = isLoading,
                    isSelectionMode = isSelectionMode,
                    selectedUris = selectedUris,
                    onSelectFilter = { selectedFilter = it },
                    onRefresh = onRefresh,
                    onBackToCamera = onBack,
                    onOpenItem = { idx -> viewingIndex = idx },
                    onEnterSelectionMode = { initialUri ->
                        isSelectionMode = true
                        selectedUris = if (initialUri != null) setOf(initialUri) else emptySet()
                    },
                    onExitSelectionMode = {
                        isSelectionMode = false
                        selectedUris = emptySet()
                    },
                    onToggleSelectUri = { uri ->
                        val next = if (uri in selectedUris) selectedUris - uri else selectedUris + uri
                        selectedUris = next
                    },
                    onToggleSelectAll = {
                        val visibleUris = filteredItems.map { it.uri }.toSet()
                        selectedUris = if (selectedUris.containsAll(visibleUris) && visibleUris.isNotEmpty()) {
                            emptySet()
                        } else {
                            visibleUris
                        }
                    },
                    onBatchMark = { uris, mark ->
                        onSetMarkedBatch(uris, mark)
                        isSelectionMode = false
                        selectedUris = emptySet()
                    },
                    onEditSelectedPhoto = { photoItem ->
                        editingItem = photoItem
                    },
                    onShareSelected = { selectedItems ->
                        shareMediaItems(context, selectedItems)
                    },
                    onDeleteSelected = { selectedItems ->
                        onDeleteItems(selectedItems)
                        isSelectionMode = false
                        selectedUris = emptySet()
                    }
                )
            }
        }
    }
}

@Composable
private fun GalleryGridContent(
    allItems: List<CapturedMediaItem>,
    filteredItems: List<CapturedMediaItem>,
    markedMediaUris: Set<String>,
    selectedFilter: GalleryFilter,
    isLoading: Boolean,
    isSelectionMode: Boolean,
    selectedUris: Set<Uri>,
    onSelectFilter: (GalleryFilter) -> Unit,
    onRefresh: () -> Unit,
    onBackToCamera: () -> Unit,
    onOpenItem: (Int) -> Unit,
    onEnterSelectionMode: (Uri?) -> Unit,
    onExitSelectionMode: () -> Unit,
    onToggleSelectUri: (Uri) -> Unit,
    onToggleSelectAll: () -> Unit,
    onBatchMark: (Set<Uri>, Boolean) -> Unit,
    onEditSelectedPhoto: (CapturedMediaItem) -> Unit,
    onShareSelected: (List<CapturedMediaItem>) -> Unit,
    onDeleteSelected: (List<CapturedMediaItem>) -> Unit
) {
    val photoCount = remember(allItems) { allItems.count { !it.isVideo } }
    val videoCount = remember(allItems) { allItems.count { it.isVideo } }
    val markedCount = remember(allItems, markedMediaUris) {
        allItems.count { it.uri.toString() in markedMediaUris }
    }
    val selectedItems = remember(allItems, selectedUris) {
        allItems.filter { it.uri in selectedUris }
    }
    val allSelectedAreMarked = remember(selectedUris, markedMediaUris) {
        selectedUris.isNotEmpty() && selectedUris.all { it.toString() in markedMediaUris }
    }
    val singleEditablePhoto = remember(selectedItems) {
        if (selectedItems.size == 1 && !selectedItems.first().isVideo) selectedItems.first() else null
    }
    var showBatchDeleteConfirm by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
    ) {
        val isLandscape = maxWidth > maxHeight

        Column(modifier = Modifier.fillMaxSize()) {
            // Top App Bar (Normal vs Multi-Select Mode)
            if (isSelectionMode) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CarbonSurface)
                        .padding(horizontal = 8.dp, vertical = if (isLandscape) 4.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onExitSelectionMode,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("gallery_selection_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Keluar mode pilih",
                                tint = OpticalIce
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Column {
                            Text(
                                text = "${selectedUris.size} Dipilih",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = ShutterAmber
                            )
                            Text(
                                text = "Ketuk media untuk memilih",
                                style = MaterialTheme.typography.labelSmall,
                                color = OpticalMuted
                            )
                        }
                    }

                    val allVisibleSelected = filteredItems.isNotEmpty() &&
                        filteredItems.all { it.uri in selectedUris }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .height(40.dp)
                            .tactileSurfaceClickable(
                                shape = CircleShape,
                                backgroundColor = if (allVisibleSelected) ShutterAmberContainer else GunmetalElevated,
                                borderColor = if (allVisibleSelected) ShutterAmber else SlateOutline,
                                pressScale = 0.88f,
                                pressTranslateY = 2.5.dp,
                                restElevation = 3.dp,
                                onClick = onToggleSelectAll
                            )
                            .padding(horizontal = 12.dp)
                            .testTag("gallery_select_all_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SelectAll,
                            contentDescription = "Pilih semua",
                            tint = if (allVisibleSelected) ShutterAmber else OpticalIce,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (allVisibleSelected) "Batal Semua" else "Pilih Semua",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (allVisibleSelected) ShutterAmber else OpticalIce
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = if (isLandscape) 4.dp else 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBackToCamera,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("gallery_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Kembali ke kamera",
                                tint = OpticalIce
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Column {
                            Text(
                                text = "Galeri CapLensa",
                                style = if (isLandscape) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleLarge,
                                color = OpticalIce
                            )
                            Text(
                                text = "$photoCount Foto • $videoCount Video" +
                                    if (markedCount > 0) " • $markedCount Ditandai" else "",
                                style = MaterialTheme.typography.labelMedium,
                                color = ShutterAmber,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isLandscape) {
                            Spacer(Modifier.width(12.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                GalleryFilter.entries.forEach { filter ->
                                    GalleryFilterChip(
                                        filter = filter,
                                        badgeCount = if (filter == GalleryFilter.MARKED) markedCount else 0,
                                        selected = selectedFilter == filter,
                                        onClick = { onSelectFilter(filter) }
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (filteredItems.isNotEmpty()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .height(38.dp)
                                    .tactileSurfaceClickable(
                                        shape = CircleShape,
                                        backgroundColor = GunmetalElevated,
                                        borderColor = SlateOutline,
                                        pressScale = 0.88f,
                                        pressTranslateY = 2.5.dp,
                                        restElevation = 3.dp,
                                        onClick = { onEnterSelectionMode(null) }
                                    )
                                    .padding(horizontal = 12.dp)
                                    .testTag("gallery_enter_select_mode_button")
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Pilih media",
                                        tint = ShutterAmber,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Pilih",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = OpticalIce
                                    )
                                }
                            }
                        }

                        IconButton(
                            onClick = onRefresh,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("gallery_refresh_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(
                                    color = ShutterAmber,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Muat ulang galeri",
                                    tint = OpticalIce
                                )
                            }
                        }
                    }
                }
            }

            // Filter Pills Row (Portrait only; inline in Landscape)
            if (!isLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    GalleryFilter.entries.forEach { filter ->
                        GalleryFilterChip(
                            filter = filter,
                            badgeCount = if (filter == GalleryFilter.MARKED) markedCount else 0,
                            selected = selectedFilter == filter,
                            onClick = { onSelectFilter(filter) }
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
            }

            // Main Content: Empty State or LazyVerticalGrid
            if (filteredItems.isEmpty() && !isLoading) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(if (isLandscape) 16.dp else 32.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(80.dp)
                                .clip(CircleShape)
                                .background(GunmetalElevated)
                                .border(1.5.dp, SlateOutline, CircleShape)
                        ) {
                            Icon(
                                imageVector = when (selectedFilter) {
                                    GalleryFilter.VIDEOS -> Icons.Rounded.Videocam
                                    GalleryFilter.MARKED -> Icons.Rounded.Star
                                    else -> Icons.Rounded.PhotoLibrary
                                },
                                contentDescription = null,
                                tint = ShutterAmber,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        Text(
                            text = when (selectedFilter) {
                                GalleryFilter.ALL -> "Belum ada foto atau video"
                                GalleryFilter.PHOTOS -> "Belum ada foto tersimpan"
                                GalleryFilter.VIDEOS -> "Belum ada rekaman video"
                                GalleryFilter.MARKED -> "Belum ada media yang ditandai"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = OpticalIce
                        )
                        Text(
                            text = if (selectedFilter == GalleryFilter.MARKED) {
                                "Tekan lama foto atau buka media lalu ketuk tombol Tandai agar tampil di sini."
                            } else {
                                "Setiap jepretan dan rekaman dari CapLensa otomatis tersimpan dan tampil rapi di sini."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = OpticalMuted,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        val emptyBtnInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = if (selectedFilter == GalleryFilter.MARKED) {
                                { onSelectFilter(GalleryFilter.ALL) }
                            } else {
                                onBackToCamera
                            },
                            interactionSource = emptyBtnInteraction,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ShutterAmber,
                                contentColor = ObsidianBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .tactileButtonFeel(
                                    interactionSource = emptyBtnInteraction,
                                    bevelColor = Color(0xFFB37400),
                                    bevelCornerRadius = 14.dp
                                )
                                .testTag("gallery_empty_camera_button")
                        ) {
                            Icon(
                                imageVector = if (selectedFilter == GalleryFilter.MARKED) Icons.Rounded.PhotoLibrary else Icons.Rounded.CameraAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (selectedFilter == GalleryFilter.MARKED) "Lihat Semua Media" else "Kembali ke Kamera",
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 112.dp),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 24.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .testTag("gallery_media_grid")
                ) {
                    itemsIndexed(
                        items = filteredItems,
                        key = { _, item -> item.uri.toString() }
                    ) { index, item ->
                        val isMarked = item.uri.toString() in markedMediaUris
                        val isSelected = item.uri in selectedUris
                        GalleryGridTile(
                            item = item,
                            isMarked = isMarked,
                            isSelectionMode = isSelectionMode,
                            isSelected = isSelected,
                            onClick = {
                                if (isSelectionMode) {
                                    onToggleSelectUri(item.uri)
                                } else {
                                    onOpenItem(index)
                                }
                            },
                            onLongClick = {
                                if (!isSelectionMode) {
                                    onEnterSelectionMode(item.uri)
                                } else {
                                    onToggleSelectUri(item.uri)
                                }
                            },
                            modifier = Modifier.testTag("gallery_tile_$index")
                        )
                    }
                }
            }

            // Bottom Multi-Select Action Bar (Tandai, Edit, Bagikan, Hapus)
            AnimatedVisibility(
                visible = isSelectionMode,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CarbonSurface)
                        .border(1.dp, SlateOutline.copy(alpha = 0.55f))
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val hasSelection = selectedItems.isNotEmpty()
                    SelectionActionItem(
                        icon = if (allSelectedAreMarked) Icons.Rounded.StarOutline else Icons.Rounded.Star,
                        label = if (allSelectedAreMarked) "Lepas Tanda" else "Tandai",
                        tint = ShutterAmber,
                        enabled = hasSelection,
                        onClick = { onBatchMark(selectedUris, !allSelectedAreMarked) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gallery_batch_mark_button")
                    )
                    SelectionActionItem(
                        icon = Icons.Rounded.Edit,
                        label = "Edit",
                        tint = OpticalIce,
                        enabled = singleEditablePhoto != null,
                        onClick = { singleEditablePhoto?.let(onEditSelectedPhoto) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gallery_batch_edit_button")
                    )
                    SelectionActionItem(
                        icon = Icons.Rounded.Share,
                        label = "Bagikan",
                        tint = OpticalIce,
                        enabled = hasSelection,
                        onClick = { onShareSelected(selectedItems) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gallery_batch_share_button")
                    )
                    SelectionActionItem(
                        icon = Icons.Rounded.DeleteOutline,
                        label = "Hapus",
                        tint = CinemaCrimson,
                        enabled = hasSelection,
                        onClick = { showBatchDeleteConfirm = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("gallery_batch_delete_button")
                    )
                }
            }
        }
    }

    if (showBatchDeleteConfirm && selectedItems.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { showBatchDeleteConfirm = false },
            containerColor = CarbonSurface,
            titleContentColor = OpticalIce,
            textContentColor = OpticalMuted,
            title = { Text("Hapus ${selectedItems.size} Media?") },
            text = {
                Text(
                    "${selectedItems.size} file yang dipilih akan dihapus permanen dari Galeri perangkat Anda."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showBatchDeleteConfirm = false
                        onDeleteSelected(selectedItems)
                    }
                ) {
                    Text("Hapus Semua", color = CinemaCrimson, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showBatchDeleteConfirm = false }) {
                    Text("Batal", color = OpticalIce)
                }
            }
        )
    }
}

@Composable
private fun SelectionActionItem(
    icon: ImageVector,
    label: String,
    tint: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(52.dp)
            .tactileSurfaceClickable(
                shape = RoundedCornerShape(12.dp),
                backgroundColor = GunmetalElevated,
                borderColor = if (enabled) SlateOutline else SlateOutline.copy(alpha = 0.35f),
                enabled = enabled,
                pressScale = 0.88f,
                pressTranslateY = 3.dp,
                restElevation = 3.dp,
                onClick = onClick
            )
            .padding(horizontal = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) tint else OpticalMuted.copy(alpha = 0.45f),
            modifier = Modifier.size(19.dp)
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (enabled) tint else OpticalMuted.copy(alpha = 0.45f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun GalleryFilterChip(
    filter: GalleryFilter,
    badgeCount: Int,
    selected: Boolean,
    onClick: () -> Unit
) {
    val labelColor by animateColorAsState(
        targetValue = if (selected) ShutterAmber else OpticalMuted,
        animationSpec = tween(160),
        label = "gallery_filter_label"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .height(36.dp)
            .tactileSurfaceClickable(
                shape = CircleShape,
                backgroundColor = if (selected) ShutterAmberContainer else GunmetalElevated,
                borderColor = if (selected) ShutterAmber else SlateOutline,
                pressScale = 0.87f,
                pressTranslateY = 3.dp,
                restElevation = 3.dp,
                onClick = onClick
            )
            .padding(horizontal = 14.dp)
            .testTag("gallery_filter_${filter.name.lowercase()}")
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (filter == GalleryFilter.MARKED) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = null,
                    tint = if (selected) ShutterAmber else OpticalMuted,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(
                text = if (badgeCount > 0) "${filter.label} ($badgeCount)" else filter.label,
                style = MaterialTheme.typography.labelLarge,
                color = labelColor
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GalleryGridTile(
    item: CapturedMediaItem,
    isMarked: Boolean,
    isSelectionMode: Boolean,
    isSelected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val scale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.91f
            isSelected -> 0.96f
            else -> 1f
        },
        animationSpec = spring(dampingRatio = 0.50f, stiffness = Spring.StiffnessHigh),
        label = "tile_press_scale"
    )
    val translateY by animateDpAsState(
        targetValue = if (isPressed) 3.dp else 0.dp,
        animationSpec = spring(dampingRatio = 0.50f, stiffness = Spring.StiffnessHigh),
        label = "tile_press_y"
    )

    val shape = RoundedCornerShape(12.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                translationY = with(density) { translateY.toPx() }
            }
            .clip(shape)
            .background(GunmetalElevated)
            .border(
                width = if (isSelected) 2.2.dp else 1.dp,
                color = if (isSelected) ShutterAmber else SlateOutline.copy(alpha = 0.65f),
                shape = shape
            )
            .combinedClickable(
                interactionSource = interactionSource,
                indication = ripple(bounded = true, color = ShutterAmber),
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
    ) {
        if (item.isVideo) {
            VideoThumbnailImage(
                uri = item.uri,
                contentDescription = item.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle bottom gradient & duration badge for videos
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(38.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.78f))
                        )
                    )
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.65f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = "Video",
                    tint = ShutterAmber,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = formatDurationMs(item.durationMs),
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    color = Color.White
                )
            }
        } else {
            AsyncImage(
                model = item.uri,
                contentDescription = item.displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Compact HEIC format tag when image is saved as HEIF/HEIC
            if (item.displayName.endsWith(".heic", ignoreCase = true) ||
                item.displayName.endsWith(".heif", ignoreCase = true)
            ) {
                Text(
                    text = "HEIC",
                    fontFamily = JetBrainsMonoFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 8.5.sp,
                    color = ShutterAmber,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.Black.copy(alpha = 0.68f))
                        .padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }

        // Subtle dark highlight tint when selected in multi-select mode
        if (isSelected) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(ShutterAmber.copy(alpha = 0.20f))
            )
        }

        // Persistent Marked (Starred) badge in Top-Left corner
        if (isMarked) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(6.dp)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.72f))
                    .border(1.dp, ShutterAmber, CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Star,
                    contentDescription = "Ditandai",
                    tint = ShutterAmber,
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        // Selection checkmark circle in Top-Right corner when in multi-select mode
        if (isSelectionMode) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(if (isSelected) ShutterAmber else Color.Black.copy(alpha = 0.55f))
                    .border(1.5.dp, if (isSelected) ShutterAmber else Color.White, CircleShape)
            ) {
                if (isSelected) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Dipilih",
                        tint = ObsidianBlack,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaDetailViewer(
    items: List<CapturedMediaItem>,
    initialIndex: Int,
    markedMediaUris: Set<String>,
    onBackToGrid: () -> Unit,
    onToggleMark: (Uri) -> Unit,
    onEditPhoto: (CapturedMediaItem) -> Unit,
    onDeleteItem: (CapturedMediaItem) -> Unit
) {
    val context = LocalContext.current
    val pagerState = rememberPagerState(initialPage = initialIndex, pageCount = { items.size })
    val current = items.getOrNull(pagerState.currentPage) ?: return
    val isMarked = current.uri.toString() in markedMediaUris
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val shareMediaAction: () -> Unit = {
        shareMediaItems(context, listOf(current))
    }

    val openExternalAction: () -> Unit = {
        val viewIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(current.uri, if (current.isVideo) "video/*" else "image/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        runCatching { context.startActivity(viewIntent) }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(ObsidianBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .displayCutoutPadding()
    ) {
        val isLandscape = maxWidth > maxHeight

        if (isLandscape) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Main Media Cinema Area
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBackToGrid,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("viewer_back_to_grid_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Kembali ke grid galeri",
                                tint = OpticalIce
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = current.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = OpticalIce,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatDateSeconds(current.dateAddedSeconds) +
                                    " • ${pagerState.currentPage + 1}/${items.size}",
                                style = MaterialTheme.typography.labelSmall,
                                color = OpticalMuted
                            )
                        }
                    }

                    HorizontalPager(
                        state = pagerState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) { page ->
                        MediaPagerPage(
                            pageItem = items[page],
                            onPlayVideo = { item ->
                                val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                    setDataAndType(item.uri, "video/*")
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                runCatching { context.startActivity(viewIntent) }
                            }
                        )
                    }
                }

                // Right Cinema Action Rail (Tandai, Edit, Bagikan, Galeri, Hapus)
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                    modifier = Modifier
                        .width(128.dp)
                        .fillMaxHeight()
                        .background(CarbonSurface)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 10.dp, vertical = 12.dp)
                ) {
                    val markInteraction = remember { MutableInteractionSource() }
                    OutlinedButton(
                        onClick = { onToggleMark(current.uri) },
                        interactionSource = markInteraction,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .tactileButtonFeel(interactionSource = markInteraction)
                            .testTag("viewer_mark_button")
                    ) {
                        Icon(
                            imageVector = if (isMarked) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = "Tandai media",
                            tint = if (isMarked) ShutterAmber else OpticalIce,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = if (isMarked) "Ditandai" else "Tandai",
                            color = if (isMarked) ShutterAmber else OpticalIce,
                            fontSize = 11.5.sp,
                            maxLines = 1
                        )
                    }

                    if (!current.isVideo) {
                        val editInteraction = remember { MutableInteractionSource() }
                        Button(
                            onClick = { onEditPhoto(current) },
                            interactionSource = editInteraction,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ShutterAmber,
                                contentColor = ObsidianBlack
                            ),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .tactileButtonFeel(
                                    interactionSource = editInteraction,
                                    bevelColor = Color(0xFFB37400),
                                    bevelCornerRadius = 14.dp
                                )
                                .testTag("viewer_edit_button")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Edit", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1)
                        }
                    }

                    val shareInteraction = remember { MutableInteractionSource() }
                    OutlinedButton(
                        onClick = shareMediaAction,
                        interactionSource = shareInteraction,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .tactileButtonFeel(interactionSource = shareInteraction)
                            .testTag("viewer_share_button")
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = null, tint = OpticalIce, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Bagikan", color = OpticalIce, fontSize = 11.5.sp, maxLines = 1)
                    }

                    val openInteraction = remember { MutableInteractionSource() }
                    OutlinedButton(
                        onClick = openExternalAction,
                        interactionSource = openInteraction,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .tactileButtonFeel(interactionSource = openInteraction)
                            .testTag("viewer_open_external_button")
                    ) {
                        Icon(Icons.Rounded.OpenInNew, contentDescription = null, tint = OpticalIce, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Galeri", color = OpticalIce, fontSize = 11.5.sp, maxLines = 1)
                    }

                    val deleteInteraction = remember { MutableInteractionSource() }
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        interactionSource = deleteInteraction,
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp)
                            .tactileButtonFeel(interactionSource = deleteInteraction)
                            .testTag("viewer_delete_button")
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = "Hapus media", tint = CinemaCrimson, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text("Hapus", color = CinemaCrimson, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                    }
                }
            }
        } else {
            Column(modifier = Modifier.fillMaxSize()) {
                // Viewer Top Bar (Back, Title, Mark Star, Open External)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBackToGrid,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("viewer_back_to_grid_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = "Kembali ke grid galeri",
                                tint = OpticalIce
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = current.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = OpticalIce,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = formatDateSeconds(current.dateAddedSeconds) +
                                    " • ${pagerState.currentPage + 1}/${items.size}",
                                style = MaterialTheme.typography.labelMedium,
                                color = OpticalMuted
                            )
                        }
                    }

                    IconButton(
                        onClick = { onToggleMark(current.uri) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("viewer_mark_button")
                    ) {
                        Icon(
                            imageVector = if (isMarked) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            contentDescription = if (isMarked) "Hapus tanda media" else "Tandai media",
                            tint = if (isMarked) ShutterAmber else OpticalIce
                        )
                    }

                    IconButton(
                        onClick = openExternalAction,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("viewer_open_external_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = "Buka di aplikasi galeri",
                            tint = OpticalIce
                        )
                    }
                }

                // Swipeable Full-Screen Pager
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { page ->
                    MediaPagerPage(
                        pageItem = items[page],
                        onPlayVideo = { item ->
                            val viewIntent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(item.uri, "video/*")
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            runCatching { context.startActivity(viewIntent) }
                        }
                    )
                }

                // Bottom Action Bar (Tandai, Edit [for photos], Bagikan, Hapus)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CarbonSurface)
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    SelectionActionItem(
                        icon = if (isMarked) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                        label = if (isMarked) "Ditandai" else "Tandai",
                        tint = if (isMarked) ShutterAmber else OpticalIce,
                        enabled = true,
                        onClick = { onToggleMark(current.uri) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("viewer_bottom_mark_button")
                    )

                    if (!current.isVideo) {
                        SelectionActionItem(
                            icon = Icons.Rounded.Edit,
                            label = "Edit",
                            tint = ShutterAmber,
                            enabled = true,
                            onClick = { onEditPhoto(current) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("viewer_edit_button")
                        )
                    }

                    SelectionActionItem(
                        icon = Icons.Rounded.Share,
                        label = "Bagikan",
                        tint = OpticalIce,
                        enabled = true,
                        onClick = shareMediaAction,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("viewer_share_button")
                    )

                    SelectionActionItem(
                        icon = Icons.Rounded.DeleteOutline,
                        label = "Hapus",
                        tint = CinemaCrimson,
                        enabled = true,
                        onClick = { showDeleteConfirm = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("viewer_delete_button")
                    )
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = CarbonSurface,
            titleContentColor = OpticalIce,
            textContentColor = OpticalMuted,
            title = { Text(if (current.isVideo) "Hapus Video?" else "Hapus Foto?") },
            text = { Text("File \"${current.displayName}\" akan dihapus permanen dari Galeri perangkat Anda.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteItem(current)
                    }
                ) {
                    Text("Hapus", color = CinemaCrimson, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Batal", color = OpticalIce)
                }
            }
        )
    }
}

private fun shareMediaItems(context: android.content.Context, items: List<CapturedMediaItem>) {
    if (items.isEmpty()) return
    val intent = if (items.size == 1) {
        val single = items.first()
        Intent(Intent.ACTION_SEND).apply {
            type = if (single.isVideo) "video/*" else "image/*"
            putExtra(Intent.EXTRA_STREAM, single.uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    } else {
        val allPhotos = items.all { !it.isVideo }
        val allVideos = items.all { it.isVideo }
        Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = when {
                allPhotos -> "image/*"
                allVideos -> "video/*"
                else -> "*/*"
            }
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(items.map { it.uri }))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
    runCatching {
        context.startActivity(Intent.createChooser(intent, "Bagikan hasil CapLensa"))
    }
}

@Composable
private fun MediaPagerPage(
    pageItem: CapturedMediaItem,
    onPlayVideo: (CapturedMediaItem) -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        if (pageItem.isVideo) {
            VideoThumbnailImage(
                uri = pageItem.uri,
                contentDescription = pageItem.displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
            )
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(72.dp)
                    .tactileSurfaceClickable(
                        shape = CircleShape,
                        backgroundColor = Color.Black.copy(alpha = 0.72f),
                        borderColor = ShutterAmber,
                        borderWidth = 1.5.dp,
                        pressScale = 0.82f,
                        pressTranslateY = 4.dp,
                        restElevation = 6.dp,
                        onClick = { onPlayVideo(pageItem) }
                    )
                    .testTag("viewer_play_video_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayCircle,
                    contentDescription = "Putar video",
                    tint = ShutterAmber,
                    modifier = Modifier.size(48.dp)
                )
            }
        } else {
            AsyncImage(
                model = pageItem.uri,
                contentDescription = pageItem.displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(16.dp))
            )
        }
    }
}

@Composable
private fun VideoThumbnailImage(
    uri: Uri,
    contentDescription: String,
    contentScale: ContentScale,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, key1 = uri) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    context.contentResolver.loadThumbnail(uri, Size(420, 420), null)
                } else {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(context, uri)
                        retriever.getFrameAtTime(0)
                    } finally {
                        runCatching { retriever.release() }
                    }
                }
            }.getOrNull()
        }
    }

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier.background(GunmetalElevated)
        ) {
            Icon(
                imageVector = Icons.Rounded.Videocam,
                contentDescription = contentDescription,
                tint = OpticalMuted,
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

private fun formatDurationMs(durationMs: Long): String {
    if (durationMs <= 0L) return "VID"
    val totalSec = durationMs / 1000L
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

private fun formatDateSeconds(epochSeconds: Long): String {
    if (epochSeconds <= 0L) return ""
    return SimpleDateFormat("dd MMM yyyy • HH:mm", Locale("id", "ID")).format(Date(epochSeconds * 1000L))
}
