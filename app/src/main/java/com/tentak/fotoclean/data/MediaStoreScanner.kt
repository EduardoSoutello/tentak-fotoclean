package com.tentak.fotoclean.data

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Size
import com.tentak.fotoclean.engine.ImageSimilarityEngine
import com.tentak.fotoclean.model.PhotoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

class MediaStoreScanner(private val context: Context) {

    private val prefs = context.getSharedPreferences("tentak_fotoclean_prefs", Context.MODE_PRIVATE)

    fun loadSavedTrashIds(): Set<Long> {
        val raw = prefs.getStringSet("trash_ids", emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toLongOrNull() }.toSet()
    }

    fun saveTrashIds(ids: Set<Long>) {
        prefs.edit().putStringSet("trash_ids", ids.map { it.toString() }.toSet()).apply()
    }

    suspend fun scanGallery(
        onProgress: (scanned: Int, total: Int) -> Unit
    ): List<PhotoItem> = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val collection = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.BUCKET_DISPLAY_NAME
        )

        val rawItems = mutableListOf<PhotoItem>()
        resolver.query(
            collection,
            projection,
            "${MediaStore.Images.Media.SIZE} > 0",
            null,
            "${MediaStore.Images.Media.DATE_ADDED} DESC"
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
            val widthCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
            val heightCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            val bucketCol = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.BUCKET_DISPLAY_NAME)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val uri = ContentUris.withAppendedId(collection, id)
                val name = cursor.getString(nameCol) ?: "foto_$id.jpg"
                val size = cursor.getLong(sizeCol)
                val width = cursor.getInt(widthCol)
                val height = cursor.getInt(heightCol)
                val dateAdded = cursor.getLong(dateCol)
                val bucket = cursor.getString(bucketCol) ?: "Galeria"

                rawItems.add(
                    PhotoItem(
                        id = id,
                        uriString = uri.toString(),
                        displayName = name,
                        sizeBytes = size,
                        width = width,
                        height = height,
                        dateAddedSec = dateAdded,
                        bucketName = bucket
                    )
                )
            }
        }

        val total = rawItems.size
        onProgress(0, total)

        // Pre-count file sizes so we only compute quickHash when >= 2 photos share the exact size
        val sizeCounts = HashMap<Long, Int>()
        for (item in rawItems) {
            sizeCounts[item.sizeBytes] = (sizeCounts[item.sizeBytes] ?: 0) + 1
        }

        val result = ArrayList<PhotoItem>(total)
        for ((idx, item) in rawItems.withIndex()) {
            coroutineContext.ensureActive()
            val itemUri = Uri.parse(item.uriString)
            val dHash = computeDHashForUri(itemUri)
            val quickHash = if ((sizeCounts[item.sizeBytes] ?: 0) >= 2) {
                computeQuickSha256(itemUri)
            } else {
                ""
            }
            result.add(item.copy(dHash = dHash, quickHash = quickHash))
            if (idx % 12 == 0 || idx == total - 1) {
                onProgress(idx + 1, total)
            }
        }

        result
    }

    private fun computeDHashForUri(uri: Uri): Long {
        var bmp: Bitmap? = null
        var scaled: Bitmap? = null
        return try {
            bmp = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                try {
                    context.contentResolver.loadThumbnail(uri, Size(96, 96), null)
                } catch (_: Exception) {
                    decodeSampledBitmap(uri)
                }
            } else {
                decodeSampledBitmap(uri)
            }
            if (bmp == null) return 0L

            scaled = Bitmap.createScaledBitmap(bmp, 9, 8, true)
            val gray = IntArray(72)
            var idx = 0
            for (y in 0 until 8) {
                for (x in 0 until 9) {
                    val c = scaled.getPixel(x, y)
                    val r = (c shr 16) and 0xFF
                    val g = (c shr 8) and 0xFF
                    val b = c and 0xFF
                    // Standard luminance approximation
                    gray[idx++] = (r * 299 + g * 587 + b * 114) / 1000
                }
            }
            ImageSimilarityEngine.computeDHashFromGrayscale(gray)
        } catch (_: Exception) {
            0L
        } finally {
            if (scaled != null && scaled !== bmp) scaled.recycle()
            bmp?.recycle()
        }
    }

    private fun decodeSampledBitmap(uri: Uri): Bitmap? {
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            var sample = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            while (maxDim / sample > 160) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun computeQuickSha256(uri: Uri): String {
        return try {
            val digest = MessageDigest.getInstance("SHA-256")
            val buffer = ByteArray(16 * 1024)
            context.contentResolver.openInputStream(uri)?.use { input ->
                val readFirst = input.read(buffer)
                if (readFirst > 0) {
                    digest.update(buffer, 0, readFirst)
                }
            }
            digest.digest().joinToString("") { "%02x".format(it) }
        } catch (_: Exception) {
            ""
        }
    }
}
