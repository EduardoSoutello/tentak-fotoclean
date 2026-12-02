package com.tentak.fotoclean

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.MediaStore
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.core.content.ContextCompat
import com.tentak.fotoclean.model.PhotoItem
import com.tentak.fotoclean.ui.PhotoCleanerViewModel
import com.tentak.fotoclean.ui.TentakFotoCleanApp

class MainActivity : ComponentActivity() {

    private val viewModel: PhotoCleanerViewModel by viewModels()
    private var hasMediaPermission by mutableStateOf(false)
    private var pendingDeleteIds: Set<Long> = emptySet()

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        hasMediaPermission = results.values.any { it } || checkMediaPermission()
        if (hasMediaPermission) {
            viewModel.startScan()
        }
    }

    private val deleteRequestLauncher = registerForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK && pendingDeleteIds.isNotEmpty()) {
            viewModel.onSystemDeleteCompleted(pendingDeleteIds)
        }
        pendingDeleteIds = emptySet()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        hasMediaPermission = checkMediaPermission()
        if (hasMediaPermission) {
            viewModel.startScan()
        }

        val darkScheme = darkColorScheme(
            primary = Color(0xFF00E5FF),
            secondary = Color(0xFFD946EF),
            background = Color(0xFF0B101B),
            surface = Color(0xFF131C2E),
            onPrimary = Color(0xFF0B101B),
            onBackground = Color.White,
            onSurface = Color.White
        )

        setContent {
            MaterialTheme(colorScheme = darkScheme) {
                val state by viewModel.uiState.collectAsState()
                TentakFotoCleanApp(
                    state = state,
                    hasPermission = hasMediaPermission,
                    onRequestPermission = { requestMediaPermissions() },
                    onStartScan = { viewModel.startScan() },
                    onSetReviewMode = { viewModel.setReviewMode(it) },
                    onSetSimilarityLevel = { viewModel.setSimilarityLevel(it) },
                    onDecide = { viewModel.decideCurrent(it) },
                    onUndo = { viewModel.undoLastDecision() },
                    onOpenTrashManager = { viewModel.openTrashManager(it) },
                    onRestorePhoto = { viewModel.restoreFromTrash(it) },
                    onRestoreAll = { viewModel.restoreAllFromTrash() },
                    onResetReviews = { viewModel.resetKeptReviews() },
                    onConfirmPermanentDelete = { photos -> requestDeletePhotos(photos) },
                    onClearMessage = { viewModel.clearStatusMessage() }
                )
            }
        }
    }

    private fun checkMediaPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_MEDIA_IMAGES
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    private fun requestMediaPermissions() {
        val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            arrayOf(Manifest.permission.READ_MEDIA_IMAGES)
        } else if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
            arrayOf(
                Manifest.permission.READ_EXTERNAL_STORAGE,
                Manifest.permission.WRITE_EXTERNAL_STORAGE
            )
        } else {
            arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        permissionLauncher.launch(perms)
    }

    private fun requestDeletePhotos(photos: List<PhotoItem>) {
        if (photos.isEmpty()) return
        val uris = photos.map { Uri.parse(it.uriString) }
        val ids = photos.map { it.id }.toSet()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            pendingDeleteIds = ids
            val pendingIntent = MediaStore.createDeleteRequest(contentResolver, uris)
            val request = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
            deleteRequestLauncher.launch(request)
        } else {
            val deleted = mutableSetOf<Long>()
            for (photo in photos) {
                try {
                    val rows = contentResolver.delete(Uri.parse(photo.uriString), null, null)
                    if (rows > 0) deleted.add(photo.id)
                } catch (_: Exception) {
                }
            }
            if (deleted.isNotEmpty()) {
                viewModel.onSystemDeleteCompleted(deleted)
            }
        }
    }
}
