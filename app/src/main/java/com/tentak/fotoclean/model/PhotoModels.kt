package com.tentak.fotoclean.model

data class PhotoItem(
    val id: Long,
    val uriString: String,
    val displayName: String,
    val sizeBytes: Long,
    val width: Int,
    val height: Int,
    val dateAddedSec: Long,
    val bucketName: String,
    val dHash: Long = 0L,
    val quickHash: String = ""
) {
    val resolutionPixels: Long
        get() = width.toLong() * height.toLong()
}

data class PhotoGroup(
    val groupId: Int,
    val photos: List<PhotoItem>,
    val isExactDuplicate: Boolean,
    val similarityPercent: Int,
    val bestPhotoId: Long
)

enum class SimilarityLevel(val label: String, val maxHamming: Int) {
    STRICT("Rigoroso", 6),
    BALANCED("Equilibrado", 10),
    BROAD("Amplo", 14)
}

enum class ReviewMode(val label: String) {
    SIMILAR("Duplicadas e Similares"),
    ALL_PHOTOS("Todas as Fotos")
}

enum class SwipeDecision {
    KEEP,
    TRASH
}

data class ReviewCardItem(
    val photo: PhotoItem,
    val groupId: Int?,
    val groupIndex: Int?,
    val totalGroups: Int?,
    val groupPeers: List<PhotoItem>,
    val isExactDuplicate: Boolean,
    val similarityPercent: Int?,
    val isBestInGroup: Boolean
)

data class ScanProgress(
    val scanned: Int = 0,
    val total: Int = 0,
    val isScanning: Boolean = false
)

data class HistoryAction(
    val photoId: Long,
    val decision: SwipeDecision
)

fun formatBytes(bytes: Long): String {
    if (bytes <= 0L) return "0 KB"
    val kb = bytes / 1024.0
    if (kb < 1024.0) return String.format("%.0f KB", kb)
    val mb = kb / 1024.0
    if (mb < 1024.0) return String.format("%.1f MB", mb)
    val gb = mb / 1024.0
    return String.format("%.2f GB", gb)
}
