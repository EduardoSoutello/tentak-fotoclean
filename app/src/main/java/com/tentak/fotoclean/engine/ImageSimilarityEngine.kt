package com.tentak.fotoclean.engine

import com.tentak.fotoclean.model.PhotoGroup
import com.tentak.fotoclean.model.PhotoItem
import kotlin.math.abs

object ImageSimilarityEngine {

    /**
     * Computes a 64-bit difference hash (dHash) from a 9x8 grayscale pixel array (72 values, 0..255).
     */
    fun computeDHashFromGrayscale(pixels9x8: IntArray): Long {
        require(pixels9x8.size == 72) { "Expected 9x8 = 72 grayscale pixels" }
        var hash = 0L
        var bitIndex = 0
        for (y in 0 until 8) {
            val rowStart = y * 9
            for (x in 0 until 8) {
                if (pixels9x8[rowStart + x] > pixels9x8[rowStart + x + 1]) {
                    hash = hash or (1L shl bitIndex)
                }
                bitIndex++
            }
        }
        return hash
    }

    fun hammingDistance(hashA: Long, hashB: Long): Int {
        return java.lang.Long.bitCount(hashA xor hashB)
    }

    fun similarityPercent(hammingDist: Int): Int {
        val clamped = hammingDist.coerceIn(0, 64)
        return ((64 - clamped) * 100) / 64
    }

    /**
     * Groups exact duplicates and visually similar photos using Union-Find.
     * Returns only groups with 2 or more photos, sorted with largest groups first.
     */
    fun groupSimilarPhotos(
        photos: List<PhotoItem>,
        maxHammingDistance: Int
    ): List<PhotoGroup> {
        val n = photos.size
        if (n < 2) return emptyList()

        val parent = IntArray(n) { it }
        fun find(x: Int): Int {
            var cur = x
            while (parent[cur] != cur) {
                parent[cur] = parent[parent[cur]]
                cur = parent[cur]
            }
            return cur
        }
        fun union(a: Int, b: Int) {
            val ra = find(a)
            val rb = find(b)
            if (ra != rb) parent[rb] = ra
        }

        // 1. Exact duplicates by (sizeBytes, quickHash)
        val exactBuckets = HashMap<String, MutableList<Int>>()
        for (i in 0 until n) {
            val p = photos[i]
            if (p.quickHash.isNotEmpty() && p.sizeBytes > 0L) {
                val key = "${p.sizeBytes}:${p.quickHash}"
                exactBuckets.getOrPut(key) { mutableListOf() }.add(i)
            }
        }
        for (indices in exactBuckets.values) {
            if (indices.size >= 2) {
                val first = indices[0]
                for (k in 1 until indices.size) {
                    union(first, indices[k])
                }
            }
        }

        // 2. Perceptual similarity via dHash + popcount pre-filter
        val hashes = LongArray(n) { photos[it].dHash }
        val bitCounts = IntArray(n) { java.lang.Long.bitCount(hashes[it]) }

        for (i in 0 until n) {
            val h1 = hashes[i]
            if (h1 == 0L) continue
            val bc1 = bitCounts[i]
            for (j in i + 1 until n) {
                val h2 = hashes[j]
                if (h2 == 0L) continue
                if (abs(bc1 - bitCounts[j]) > maxHammingDistance) continue
                val dist = hammingDistance(h1, h2)
                if (dist <= maxHammingDistance) {
                    union(i, j)
                }
            }
        }

        // 3. Collect components of size >= 2
        val components = HashMap<Int, MutableList<PhotoItem>>()
        for (i in 0 until n) {
            val root = find(i)
            components.getOrPut(root) { mutableListOf() }.add(photos[i])
        }

        val groups = mutableListOf<PhotoGroup>()
        var nextId = 1
        for (rawMembers in components.values) {
            if (rawMembers.size < 2) continue

            // Sort best quality first: highest resolution, then largest file size, then newest
            val sorted = rawMembers.sortedWith(
                compareByDescending<PhotoItem> { it.resolutionPixels }
                    .thenByDescending { it.sizeBytes }
                    .thenByDescending { it.dateAddedSec }
            )
            val best = sorted.first()

            val allExact = sorted.all {
                it.quickHash.isNotEmpty() &&
                    it.quickHash == best.quickHash &&
                    it.sizeBytes == best.sizeBytes
            }

            val simPct = if (allExact) {
                100
            } else {
                var minDist = 64
                for (a in sorted.indices) {
                    for (b in a + 1 until sorted.size) {
                        val d = hammingDistance(sorted[a].dHash, sorted[b].dHash)
                        if (d < minDist) minDist = d
                    }
                }
                similarityPercent(minDist)
            }

            groups.add(
                PhotoGroup(
                    groupId = nextId++,
                    photos = sorted,
                    isExactDuplicate = allExact,
                    similarityPercent = simPct,
                    bestPhotoId = best.id
                )
            )
        }

        return groups.sortedWith(
            compareByDescending<PhotoGroup> { it.isExactDuplicate }
                .thenByDescending { it.photos.size }
                .thenByDescending { it.similarityPercent }
        )
    }
}
