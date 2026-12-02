package com.tentak.fotoclean

import com.tentak.fotoclean.engine.ImageSimilarityEngine
import com.tentak.fotoclean.model.PhotoItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImageSimilarityEngineTest {

    private fun makeGradientPixels(offset: Int = 0): IntArray {
        val pixels = IntArray(72)
        for (y in 0 until 8) {
            for (x in 0 until 9) {
                pixels[y * 9 + x] = ((x * 25 + y * 5 + offset).coerceIn(0, 255))
            }
        }
        return pixels
    }

    private fun makePhoto(
        id: Long,
        dHash: Long,
        width: Int = 1000,
        height: Int = 1000,
        size: Long = 500_000L,
        quickHash: String = ""
    ): PhotoItem = PhotoItem(
        id = id,
        uriString = "content://media/external/images/media/$id",
        displayName = "IMG_$id.jpg",
        sizeBytes = size,
        width = width,
        height = height,
        dateAddedSec = 1_700_000_000L + id,
        bucketName = "Camera",
        dHash = dHash,
        quickHash = quickHash
    )

    @Test
    fun identicalGrayscaleProducesZeroHammingDistance() {
        val h1 = ImageSimilarityEngine.computeDHashFromGrayscale(makeGradientPixels(0))
        val h2 = ImageSimilarityEngine.computeDHashFromGrayscale(makeGradientPixels(10))
        assertEquals(0, ImageSimilarityEngine.hammingDistance(h1, h2))
        assertEquals(100, ImageSimilarityEngine.similarityPercent(0))
    }

    @Test
    fun groupsSimilarAndExactDuplicatesAndPicksBestResolution() {
        val baseHash = 0b1010101010101010L
        val nearHash = baseHash xor 0b111L // distance = 3
        val differentHash = baseHash.inv() // distance = 64

        val photos = listOf(
            makePhoto(id = 1, dHash = baseHash, width = 1080, height = 1920, size = 400_000),
            makePhoto(id = 2, dHash = nearHash, width = 3000, height = 4000, size = 2_400_000),
            makePhoto(id = 3, dHash = differentHash, width = 1080, height = 1920, size = 500_000),
            makePhoto(id = 4, dHash = 0x1111222233334444L, width = 2000, height = 2000, size = 900_000, quickHash = "abc123"),
            makePhoto(id = 5, dHash = 0x1111222233334444L, width = 2000, height = 2000, size = 900_000, quickHash = "abc123")
        )

        val groups = ImageSimilarityEngine.groupSimilarPhotos(photos, maxHammingDistance = 10)
        assertEquals(2, groups.size)

        val exactGroup = groups.first { it.isExactDuplicate }
        assertEquals(2, exactGroup.photos.size)
        assertEquals(100, exactGroup.similarityPercent)

        val similarGroup = groups.first { !it.isExactDuplicate }
        assertEquals(2, similarGroup.photos.size)
        assertEquals(2L, similarGroup.bestPhotoId) // Highest resolution (3000x4000)
        assertTrue(similarGroup.similarityPercent >= 95)
        assertFalse(similarGroup.photos.any { it.id == 3L })
    }
}
