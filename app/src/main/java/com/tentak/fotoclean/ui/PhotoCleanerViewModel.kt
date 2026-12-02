package com.tentak.fotoclean.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.tentak.fotoclean.data.MediaStoreScanner
import com.tentak.fotoclean.engine.ImageSimilarityEngine
import com.tentak.fotoclean.model.HistoryAction
import com.tentak.fotoclean.model.PhotoGroup
import com.tentak.fotoclean.model.PhotoItem
import com.tentak.fotoclean.model.ReviewCardItem
import com.tentak.fotoclean.model.ReviewMode
import com.tentak.fotoclean.model.ScanProgress
import com.tentak.fotoclean.model.SimilarityLevel
import com.tentak.fotoclean.model.SwipeDecision
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class PhotoCleanerUiState(
    val allPhotos: List<PhotoItem> = emptyList(),
    val groups: List<PhotoGroup> = emptyList(),
    val reviewQueue: List<ReviewCardItem> = emptyList(),
    val keptIds: Set<Long> = emptySet(),
    val trashIds: Set<Long> = emptySet(),
    val history: List<HistoryAction> = emptyList(),
    val reviewMode: ReviewMode = ReviewMode.SIMILAR,
    val similarityLevel: SimilarityLevel = SimilarityLevel.BALANCED,
    val scanProgress: ScanProgress = ScanProgress(),
    val hasScannedOnce: Boolean = false,
    val showingTrashManager: Boolean = false,
    val statusMessage: String? = null
) {
    val trashPhotos: List<PhotoItem>
        get() = allPhotos.filter { it.id in trashIds }

    val trashTotalBytes: Long
        get() = trashPhotos.sumOf { it.sizeBytes }

    val currentCard: ReviewCardItem?
        get() = reviewQueue.firstOrNull()
}

class PhotoCleanerViewModel(application: Application) : AndroidViewModel(application) {

    private val scanner = MediaStoreScanner(application.applicationContext)
    private val _uiState = MutableStateFlow(
        PhotoCleanerUiState(trashIds = scanner.loadSavedTrashIds())
    )
    val uiState: StateFlow<PhotoCleanerUiState> = _uiState.asStateFlow()

    fun startScan() {
        if (_uiState.value.scanProgress.isScanning) return
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    scanProgress = ScanProgress(0, 0, isScanning = true),
                    statusMessage = null
                )
            }
            val photos = scanner.scanGallery { scanned, total ->
                _uiState.update {
                    it.copy(scanProgress = ScanProgress(scanned, total, isScanning = true))
                }
            }
            val existingIds = photos.map { it.id }.toSet()
            val cleanedTrash = _uiState.value.trashIds.intersect(existingIds)
            scanner.saveTrashIds(cleanedTrash)

            val level = _uiState.value.similarityLevel
            val groups = withContext(Dispatchers.Default) {
                ImageSimilarityEngine.groupSimilarPhotos(photos, level.maxHamming)
            }

            _uiState.update { state ->
                val updated = state.copy(
                    allPhotos = photos,
                    groups = groups,
                    trashIds = cleanedTrash,
                    scanProgress = ScanProgress(photos.size, photos.size, isScanning = false),
                    hasScannedOnce = true
                )
                updated.copy(reviewQueue = buildReviewQueue(updated))
            }
        }
    }

    fun setReviewMode(mode: ReviewMode) {
        _uiState.update { state ->
            val updated = state.copy(reviewMode = mode)
            updated.copy(reviewQueue = buildReviewQueue(updated))
        }
    }

    fun setSimilarityLevel(level: SimilarityLevel) {
        if (_uiState.value.similarityLevel == level) return
        viewModelScope.launch {
            val photos = _uiState.value.allPhotos
            val groups = withContext(Dispatchers.Default) {
                ImageSimilarityEngine.groupSimilarPhotos(photos, level.maxHamming)
            }
            _uiState.update { state ->
                val updated = state.copy(
                    similarityLevel = level,
                    groups = groups
                )
                updated.copy(reviewQueue = buildReviewQueue(updated))
            }
        }
    }

    fun decideCurrent(decision: SwipeDecision) {
        val current = _uiState.value.currentCard ?: return
        val id = current.photo.id
        _uiState.update { state ->
            val newKept = if (decision == SwipeDecision.KEEP) state.keptIds + id else state.keptIds - id
            val newTrash = if (decision == SwipeDecision.TRASH) state.trashIds + id else state.trashIds - id
            scanner.saveTrashIds(newTrash)
            val updated = state.copy(
                keptIds = newKept,
                trashIds = newTrash,
                history = state.history + HistoryAction(id, decision)
            )
            updated.copy(reviewQueue = buildReviewQueue(updated))
        }
    }

    fun undoLastDecision() {
        val last = _uiState.value.history.lastOrNull() ?: return
        _uiState.update { state ->
            val newKept = state.keptIds - last.photoId
            val newTrash = state.trashIds - last.photoId
            scanner.saveTrashIds(newTrash)
            val updated = state.copy(
                keptIds = newKept,
                trashIds = newTrash,
                history = state.history.dropLast(1)
            )
            updated.copy(reviewQueue = buildReviewQueue(updated))
        }
    }

    fun openTrashManager(open: Boolean) {
        _uiState.update { it.copy(showingTrashManager = open) }
    }

    fun restoreFromTrash(photoId: Long) {
        _uiState.update { state ->
            val newTrash = state.trashIds - photoId
            val newKept = state.keptIds + photoId
            scanner.saveTrashIds(newTrash)
            val updated = state.copy(
                trashIds = newTrash,
                keptIds = newKept,
                statusMessage = "Foto recuperada da lista de exclusão."
            )
            updated.copy(reviewQueue = buildReviewQueue(updated))
        }
    }

    fun restoreAllFromTrash() {
        _uiState.update { state ->
            val restored = state.trashIds
            scanner.saveTrashIds(emptySet())
            val updated = state.copy(
                trashIds = emptySet(),
                keptIds = state.keptIds + restored,
                statusMessage = "Todas as fotos foram recuperadas."
            )
            updated.copy(reviewQueue = buildReviewQueue(updated))
        }
    }

    fun resetKeptReviews() {
        _uiState.update { state ->
            val updated = state.copy(
                keptIds = emptySet(),
                history = emptyList(),
                statusMessage = "Revisão reiniciada."
            )
            updated.copy(reviewQueue = buildReviewQueue(updated))
        }
    }

    fun onSystemDeleteCompleted(deletedIds: Set<Long>) {
        _uiState.update { state ->
            val remainingPhotos = state.allPhotos.filterNot { it.id in deletedIds }
            val remainingTrash = state.trashIds - deletedIds
            val remainingKept = state.keptIds - deletedIds
            scanner.saveTrashIds(remainingTrash)
            val groups = ImageSimilarityEngine.groupSimilarPhotos(
                remainingPhotos,
                state.similarityLevel.maxHamming
            )
            val updated = state.copy(
                allPhotos = remainingPhotos,
                groups = groups,
                trashIds = remainingTrash,
                keptIds = remainingKept,
                showingTrashManager = remainingTrash.isNotEmpty(),
                statusMessage = "${deletedIds.size} foto(s) excluída(s) definitivamente."
            )
            updated.copy(reviewQueue = buildReviewQueue(updated))
        }
    }

    fun clearStatusMessage() {
        _uiState.update { it.copy(statusMessage = null) }
    }

    private fun buildReviewQueue(state: PhotoCleanerUiState): List<ReviewCardItem> {
        val decided = state.keptIds + state.trashIds
        return when (state.reviewMode) {
            ReviewMode.SIMILAR -> {
                val activeGroups = state.groups.filter { group ->
                    group.photos.any { it.id !in decided }
                }
                val totalGroups = activeGroups.size
                val cards = mutableListOf<ReviewCardItem>()
                activeGroups.forEachIndexed { gIdx, group ->
                    for (photo in group.photos) {
                        if (photo.id !in decided) {
                            cards.add(
                                ReviewCardItem(
                                    photo = photo,
                                    groupId = group.groupId,
                                    groupIndex = gIdx + 1,
                                    totalGroups = totalGroups,
                                    groupPeers = group.photos,
                                    isExactDuplicate = group.isExactDuplicate,
                                    similarityPercent = group.similarityPercent,
                                    isBestInGroup = photo.id == group.bestPhotoId
                                )
                            )
                        }
                    }
                }
                cards
            }
            ReviewMode.ALL_PHOTOS -> {
                state.allPhotos
                    .filter { it.id !in decided }
                    .map { photo ->
                        ReviewCardItem(
                            photo = photo,
                            groupId = null,
                            groupIndex = null,
                            totalGroups = null,
                            groupPeers = emptyList(),
                            isExactDuplicate = false,
                            similarityPercent = null,
                            isBestInGroup = false
                        )
                    }
            }
        }
    }
}
