package com.tentak.fotoclean.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import com.tentak.fotoclean.model.PhotoItem
import com.tentak.fotoclean.model.ReviewCardItem
import com.tentak.fotoclean.model.ReviewMode
import com.tentak.fotoclean.model.SimilarityLevel
import com.tentak.fotoclean.model.SwipeDecision
import com.tentak.fotoclean.model.formatBytes
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val BgDark = Color(0xFF0B101B)
private val CardDark = Color(0xFF131C2E)
private val AccentCyan = Color(0xFF00E5FF)
private val AccentMagenta = Color(0xFFD946EF)
private val KeepGreen = Color(0xFF22C55E)
private val TrashRed = Color(0xFFEF4444)
private val MutedText = Color(0xFF94A3B8)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TentakFotoCleanApp(
    state: PhotoCleanerUiState,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    onStartScan: () -> Unit,
    onSetReviewMode: (ReviewMode) -> Unit,
    onSetSimilarityLevel: (SimilarityLevel) -> Unit,
    onDecide: (SwipeDecision) -> Unit,
    onUndo: () -> Unit,
    onOpenTrashManager: (Boolean) -> Unit,
    onRestorePhoto: (Long) -> Unit,
    onRestoreAll: () -> Unit,
    onResetReviews: () -> Unit,
    onConfirmPermanentDelete: (List<PhotoItem>) -> Unit,
    onClearMessage: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    var previewPhoto by remember { mutableStateOf<PhotoItem?>(null) }

    LaunchedEffect(state.statusMessage) {
        val msg = state.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            onClearMessage()
        }
    }

    Scaffold(
        containerColor = BgDark,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BgDark,
                    titleContentColor = Color.White
                ),
                navigationIcon = {
                    if (state.showingTrashManager) {
                        IconButton(onClick = { onOpenTrashManager(false) }) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Voltar",
                                tint = AccentCyan
                            )
                        }
                    }
                },
                title = {
                    if (state.showingTrashManager) {
                        Column {
                            Text(
                                "Lista de Exclusão",
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                            Text(
                                "${state.trashPhotos.size} foto(s) • ${formatBytes(state.trashTotalBytes)}",
                                color = AccentCyan,
                                fontSize = 12.sp
                            )
                        }
                    } else {
                        Column {
                            Text(
                                "Tentak FotoClean",
                                fontWeight = FontWeight.Bold,
                                fontSize = 19.sp
                            )
                            if (state.hasScannedOnce && !state.scanProgress.isScanning) {
                                Text(
                                    "${state.groups.size} grupo(s) similares • ${state.allPhotos.size} fotos",
                                    color = MutedText,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }
                },
                actions = {
                    if (hasPermission && !state.showingTrashManager) {
                        IconButton(onClick = onStartScan, enabled = !state.scanProgress.isScanning) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reescanear", tint = Color.White)
                        }
                        IconButton(onClick = { onOpenTrashManager(true) }) {
                            BadgedBox(
                                badge = {
                                    if (state.trashPhotos.isNotEmpty()) {
                                        Badge(containerColor = TrashRed, contentColor = Color.White) {
                                            Text(state.trashPhotos.size.toString())
                                        }
                                    }
                                }
                            ) {
                                Icon(
                                    Icons.Default.DeleteOutline,
                                    contentDescription = "Lista de exclusão",
                                    tint = if (state.trashPhotos.isNotEmpty()) TrashRed else AccentCyan
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when {
                !hasPermission -> PermissionView(onRequestPermission)
                state.scanProgress.isScanning -> ScanningView(
                    scanned = state.scanProgress.scanned,
                    total = state.scanProgress.total
                )
                state.showingTrashManager -> TrashManagerScreen(
                    trashPhotos = state.trashPhotos,
                    totalBytes = state.trashTotalBytes,
                    onRestorePhoto = onRestorePhoto,
                    onRestoreAll = onRestoreAll,
                    onPreviewPhoto = { previewPhoto = it },
                    onConfirmPermanentDelete = { onConfirmPermanentDelete(state.trashPhotos) }
                )
                else -> ReviewScreen(
                    state = state,
                    onSetReviewMode = onSetReviewMode,
                    onSetSimilarityLevel = onSetSimilarityLevel,
                    onDecide = onDecide,
                    onUndo = onUndo,
                    onOpenTrash = { onOpenTrashManager(true) },
                    onResetReviews = onResetReviews,
                    onPreviewPhoto = { previewPhoto = it }
                )
            }
        }
    }

    if (previewPhoto != null) {
        PhotoFullPreviewDialog(
            photo = previewPhoto!!,
            onDismiss = { previewPhoto = null }
        )
    }
}

@Composable
private fun PermissionView(onRequestPermission: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.PhotoLibrary,
            contentDescription = null,
            tint = AccentCyan,
            modifier = Modifier.size(72.dp)
        )
        Spacer(Modifier.height(16.dp))
        Text(
            "Acesso às fotos do celular",
            color = Color.White,
            fontSize = 21.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(10.dp))
        Text(
            "O Tentak FotoClean analisa suas imagens 100% localmente para encontrar duplicadas e parecidas. Nenhuma foto é apagada sem sua confirmação final.",
            color = MutedText,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onRequestPermission,
            colors = ButtonDefaults.buttonColors(
                containerColor = AccentCyan,
                contentColor = BgDark
            ),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Permitir acesso à galeria", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ScanningView(scanned: Int, total: Int) {
    val progress = if (total > 0) scanned.toFloat() / total.toFloat() else 0f
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            "Analisando galeria...",
            color = Color.White,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (total > 0) "$scanned de $total fotos comparadas" else "Carregando lista de fotos...",
            color = AccentCyan,
            fontSize = 14.sp
        )
        Spacer(Modifier.height(18.dp))
        if (total > 0) {
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = AccentCyan,
                trackColor = CardDark
            )
        } else {
            LinearProgressIndicator(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = AccentCyan,
                trackColor = CardDark
            )
        }
    }
}

@Composable
private fun ReviewScreen(
    state: PhotoCleanerUiState,
    onSetReviewMode: (ReviewMode) -> Unit,
    onSetSimilarityLevel: (SimilarityLevel) -> Unit,
    onDecide: (SwipeDecision) -> Unit,
    onUndo: () -> Unit,
    onOpenTrash: () -> Unit,
    onResetReviews: () -> Unit,
    onPreviewPhoto: (PhotoItem) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp)
    ) {
        // Mode selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReviewMode.entries.forEach { mode ->
                FilterChip(
                    selected = state.reviewMode == mode,
                    onClick = { onSetReviewMode(mode) },
                    label = { Text(mode.label, fontSize = 12.sp) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AccentCyan.copy(alpha = 0.2f),
                        selectedLabelColor = AccentCyan,
                        labelColor = MutedText
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = state.reviewMode == mode,
                        borderColor = CardDark,
                        selectedBorderColor = AccentCyan
                    )
                )
            }
        }

        // Sensitivity selector (only in SIMILAR mode)
        if (state.reviewMode == ReviewMode.SIMILAR) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Similaridade:", color = MutedText, fontSize = 12.sp)
                SimilarityLevel.entries.forEach { level ->
                    FilterChip(
                        selected = state.similarityLevel == level,
                        onClick = { onSetSimilarityLevel(level) },
                        label = { Text(level.label, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = AccentMagenta.copy(alpha = 0.22f),
                            selectedLabelColor = Color.White,
                            labelColor = MutedText
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = state.similarityLevel == level,
                            borderColor = CardDark,
                            selectedBorderColor = AccentMagenta
                        )
                    )
                }
            }
        }

        Spacer(Modifier.height(6.dp))

        val card = state.currentCard
        if (card == null) {
            EmptyQueueView(
                mode = state.reviewMode,
                trashCount = state.trashPhotos.size,
                trashBytes = state.trashTotalBytes,
                onOpenTrash = onOpenTrash,
                onSwitchToAll = { onSetReviewMode(ReviewMode.ALL_PHOTOS) },
                onResetReviews = onResetReviews
            )
            return
        }

        // Group info header
        if (card.groupIndex != null && card.totalGroups != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val badgeText = if (card.isExactDuplicate) {
                    "Duplicada exata • 100%"
                } else {
                    "Similares • ${card.similarityPercent ?: 0}%"
                }
                Text(
                    "Grupo ${card.groupIndex}/${card.totalGroups} (${card.groupPeers.size} fotos)",
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
                Surface(
                    color = if (card.isExactDuplicate) TrashRed.copy(alpha = 0.2f) else AccentCyan.copy(alpha = 0.18f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        badgeText,
                        color = if (card.isExactDuplicate) TrashRed else AccentCyan,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }
            }
        } else {
            Text(
                "Restam ${state.reviewQueue.size} fotos • Direita: manter | Esquerda: excluir",
                color = MutedText,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 6.dp)
            )
        }

        // Main swipeable card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentAlignment = Alignment.Center
        ) {
            key(card.photo.id) {
                SwipeablePhotoCard(
                    card = card,
                    onSwipeRight = { onDecide(SwipeDecision.KEEP) },
                    onSwipeLeft = { onDecide(SwipeDecision.TRASH) },
                    onTapPhoto = { onPreviewPhoto(card.photo) }
                )
            }
        }

        // Comparative strip of peers in the same similar/duplicate group
        if (card.groupPeers.size > 1) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Comparar no grupo (toque para ampliar):",
                color = MutedText,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(4.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(66.dp)
            ) {
                items(card.groupPeers, key = { it.id }) { peer ->
                    val isCurrent = peer.id == card.photo.id
                    val isTrashed = peer.id in state.trashIds
                    val isKept = peer.id in state.keptIds
                    val borderColor = when {
                        isCurrent -> AccentCyan
                        isTrashed -> TrashRed
                        isKept -> KeepGreen
                        else -> Color.White.copy(alpha = 0.15f)
                    }
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .border(2.dp, borderColor, RoundedCornerShape(10.dp))
                            .clickable { onPreviewPhoto(peer) }
                    ) {
                        AsyncImage(
                            model = peer.uriString,
                            contentDescription = peer.displayName,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        if (isTrashed || isKept) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.45f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isTrashed) Icons.Default.Close else Icons.Default.Check,
                                    contentDescription = null,
                                    tint = if (isTrashed) TrashRed else KeepGreen,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // Action buttons row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 14.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Left = Trash
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    onClick = { onDecide(SwipeDecision.TRASH) },
                    shape = CircleShape,
                    color = TrashRed.copy(alpha = 0.18f),
                    border = BorderStroke(1.5.dp, TrashRed),
                    modifier = Modifier.size(60.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Close, contentDescription = "Excluir", tint = TrashRed, modifier = Modifier.size(30.dp))
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text("Excluir", color = TrashRed, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }

            // Center = Undo
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val canUndo = state.history.isNotEmpty()
                Surface(
                    onClick = { if (canUndo) onUndo() },
                    shape = CircleShape,
                    color = CardDark,
                    border = BorderStroke(1.dp, if (canUndo) AccentCyan else MutedText.copy(alpha = 0.3f)),
                    modifier = Modifier.size(48.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.AutoMirrored.Filled.Undo,
                            contentDescription = "Desfazer",
                            tint = if (canUndo) AccentCyan else MutedText.copy(alpha = 0.4f),
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text("Desfazer", color = MutedText, fontSize = 11.sp)
            }

            // Right = Keep
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    onClick = { onDecide(SwipeDecision.KEEP) },
                    shape = CircleShape,
                    color = KeepGreen.copy(alpha = 0.18f),
                    border = BorderStroke(1.5.dp, KeepGreen),
                    modifier = Modifier.size(60.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Check, contentDescription = "Manter", tint = KeepGreen, modifier = Modifier.size(30.dp))
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text("Manter", color = KeepGreen, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun SwipeablePhotoCard(
    card: ReviewCardItem,
    onSwipeRight: () -> Unit,
    onSwipeLeft: () -> Unit,
    onTapPhoto: () -> Unit
) {
    val offsetX = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val swipeThreshold = 220f

    val progress = (offsetX.value / swipeThreshold).coerceIn(-1f, 1f)
    val borderColor = when {
        progress > 0.15f -> KeepGreen.copy(alpha = abs(progress))
        progress < -0.15f -> TrashRed.copy(alpha = abs(progress))
        else -> Color.White.copy(alpha = 0.12f)
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = CardDark),
        border = BorderStroke(2.5.dp, borderColor),
        modifier = Modifier
            .fillMaxSize()
            .offset { IntOffset(offsetX.value.roundToInt(), 0) }
            .rotate(offsetX.value / 32f)
            .pointerInput(card.photo.id) {
                detectDragGestures(
                    onDragEnd = {
                        scope.launch {
                            when {
                                offsetX.value > swipeThreshold -> {
                                    offsetX.animateTo(1200f, spring(stiffness = Spring.StiffnessMedium))
                                    onSwipeRight()
                                }
                                offsetX.value < -swipeThreshold -> {
                                    offsetX.animateTo(-1200f, spring(stiffness = Spring.StiffnessMedium))
                                    onSwipeLeft()
                                }
                                else -> {
                                    offsetX.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                                }
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch { offsetX.animateTo(0f) }
                    },
                    onDrag = { change, dragAmount ->
                        change.consume()
                        scope.launch {
                            offsetX.snapTo(offsetX.value + dragAmount.x)
                        }
                    }
                )
            }
            .clickable { onTapPhoto() }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = card.photo.uriString,
                contentDescription = card.photo.displayName,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            )

            // Best quality badge
            if (card.isBestInGroup) {
                Surface(
                    color = AccentCyan.copy(alpha = 0.92f),
                    shape = RoundedCornerShape(999.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            Icons.Default.Star,
                            contentDescription = null,
                            tint = BgDark,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "MELHOR QUALIDADE",
                            color = BgDark,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        )
                    }
                }
            }

            // Swipe stamp overlays
            if (progress > 0.2f) {
                Surface(
                    color = KeepGreen.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(18.dp)
                        .rotate(-12f)
                ) {
                    Text(
                        "MANTER ✓",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            } else if (progress < -0.2f) {
                Surface(
                    color = TrashRed.copy(alpha = 0.9f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(18.dp)
                        .rotate(12f)
                ) {
                    Text(
                        "EXCLUIR ✕",
                        color = Color.White,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 20.sp,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }
            }

            // Bottom gradient metadata
            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.88f))
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Text(
                    card.photo.displayName,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                val dateStr = remember(card.photo.dateAddedSec) {
                    SimpleDateFormat("dd/MM/yyyy HH:mm", Locale("pt", "BR"))
                        .format(Date(card.photo.dateAddedSec * 1000L))
                }
                val resText = if (card.photo.width > 0 && card.photo.height > 0) {
                    "${card.photo.width}×${card.photo.height}"
                } else {
                    "Resolução n/d"
                }
                Text(
                    "$resText • ${formatBytes(card.photo.sizeBytes)} • $dateStr • ${card.photo.bucketName}",
                    color = MutedText,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun EmptyQueueView(
    mode: ReviewMode,
    trashCount: Int,
    trashBytes: Long,
    onOpenTrash: () -> Unit,
    onSwitchToAll: () -> Unit,
    onResetReviews: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.Check,
            contentDescription = null,
            tint = KeepGreen,
            modifier = Modifier.size(64.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            if (mode == ReviewMode.SIMILAR) "Nenhuma duplicada ou similar pendente!" else "Todas as fotos foram revisadas!",
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (trashCount > 0) {
                "Você tem $trashCount foto(s) na lista de exclusão (${formatBytes(trashBytes)} para liberar)."
            } else {
                "Você pode mudar o filtro de similaridade ou revisar todas as fotos da galeria."
            },
            color = MutedText,
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(20.dp))
        if (trashCount > 0) {
            Button(
                onClick = onOpenTrash,
                colors = ButtonDefaults.buttonColors(containerColor = TrashRed, contentColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Delete, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Gerenciar lista de exclusão ($trashCount)", fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(10.dp))
        }
        if (mode == ReviewMode.SIMILAR) {
            OutlinedButton(
                onClick = onSwitchToAll,
                border = BorderStroke(1.dp, AccentCyan),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Revisar todas as fotos da galeria", color = AccentCyan)
            }
            Spacer(Modifier.height(8.dp))
        }
        OutlinedButton(
            onClick = onResetReviews,
            border = BorderStroke(1.dp, MutedText.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Revisar novamente as mantidas", color = Color.White)
        }
    }
}

@Composable
private fun TrashManagerScreen(
    trashPhotos: List<PhotoItem>,
    totalBytes: Long,
    onRestorePhoto: (Long) -> Unit,
    onRestoreAll: () -> Unit,
    onPreviewPhoto: (PhotoItem) -> Unit,
    onConfirmPermanentDelete: () -> Unit
) {
    if (trashPhotos.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(Icons.Default.DeleteOutline, contentDescription = null, tint = MutedText, modifier = Modifier.size(64.dp))
            Spacer(Modifier.height(12.dp))
            Text("Lista de exclusão vazia", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(
                "Arraste fotos para a esquerda para colocá-las aqui antes de confirmar a exclusão.",
                color = MutedText,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            items(trashPhotos, key = { it.id }) { photo ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = CardDark),
                    border = BorderStroke(1.dp, TrashRed.copy(alpha = 0.45f))
                ) {
                    Column {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clickable { onPreviewPhoto(photo) }
                        ) {
                            AsyncImage(
                                model = photo.uriString,
                                contentDescription = photo.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Surface(
                                color = Color.Black.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(6.dp),
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(6.dp)
                            ) {
                                Text(
                                    formatBytes(photo.sizeBytes),
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Column(modifier = Modifier.padding(8.dp)) {
                            Text(
                                photo.displayName,
                                color = Color.White,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            OutlinedButton(
                                onClick = { onRestorePhoto(photo.id) },
                                border = BorderStroke(1.dp, KeepGreen),
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(34.dp)
                            ) {
                                Icon(
                                    Icons.Default.Restore,
                                    contentDescription = null,
                                    tint = KeepGreen,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Recuperar", color = KeepGreen, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Fixed footer with Recover All & Permanent Delete
        Surface(
            color = CardDark,
            tonalElevation = 8.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    "Espaço a liberar: ${formatBytes(totalBytes)} (${trashPhotos.size} foto(s))",
                    color = AccentCyan,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onRestoreAll,
                        border = BorderStroke(1.dp, KeepGreen),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Recuperar todas", color = KeepGreen, fontSize = 12.sp)
                    }
                    Button(
                        onClick = onConfirmPermanentDelete,
                        colors = ButtonDefaults.buttonColors(containerColor = TrashRed, contentColor = Color.White),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1.3f)
                    ) {
                        Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Excluir (${trashPhotos.size})", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoFullPreviewDialog(
    photo: PhotoItem,
    onDismiss: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = CardDark),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column {
                AsyncImage(
                    model = photo.uriString,
                    contentDescription = photo.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(420.dp)
                        .background(Color.Black)
                )
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        photo.displayName,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "${photo.width}×${photo.height} • ${formatBytes(photo.sizeBytes)} • ${photo.bucketName}",
                        color = MutedText,
                        fontSize = 12.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = AccentCyan, contentColor = BgDark),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Fechar", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
