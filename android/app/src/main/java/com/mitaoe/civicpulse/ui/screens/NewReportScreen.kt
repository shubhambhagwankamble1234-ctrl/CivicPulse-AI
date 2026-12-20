package com.mitaoe.civicpulse.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.google.android.gms.location.LocationServices
import com.mitaoe.civicpulse.data.model.ReportDto
import com.mitaoe.civicpulse.ui.theme.AccentBlue
import com.mitaoe.civicpulse.ui.theme.BackgroundSlate
import com.mitaoe.civicpulse.ui.theme.BorderSubtle
import com.mitaoe.civicpulse.ui.theme.ErrorRed
import com.mitaoe.civicpulse.ui.theme.PrimaryBlue
import com.mitaoe.civicpulse.ui.theme.SuccessGreen
import com.mitaoe.civicpulse.ui.theme.SurfaceWhite
import com.mitaoe.civicpulse.ui.viewmodel.ReportUiState
import java.io.File
import java.util.Locale

@Composable
fun NewReportScreen(
    initialCategory: String?,
    uiState: ReportUiState,
    onAnalyzeImage: (Uri) -> Unit,
    onClearAnalysis: () -> Unit,
    onSubmitReport: (
        uri: Uri,
        category: String,
        aiSuggestedCategory: String?,
        description: String,
        location: String,
        latitude: Double?,
        longitude: Double?,
        onSuccess: (ReportDto) -> Unit
    ) -> Unit,
    onReportCreated: (ReportDto) -> Unit
) {
    val context = LocalContext.current
    val categories = listOf("Pothole", "Road Damage", "Garbage")

    var selectedCategory by remember { mutableStateOf(initialCategory ?: "Pothole") }
    var description by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var latitudeText by remember { mutableStateOf("") }
    var longitudeText by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var pendingCameraUri by remember { mutableStateOf<Uri?>(null) }
    var localValidationError by remember { mutableStateOf<String?>(null) }
    var permissionRationale by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState.analysisResult) {
        val suggested = uiState.analysisResult?.suggestedCategory
        if (suggested != null && suggested in categories) {
            selectedCategory = suggested
        }
    }

    fun validateAndAnalyze(uri: Uri) {
        val error = validateImageUri(context, uri)
        if (error != null) {
            localValidationError = error
            return
        }
        localValidationError = null
        selectedImageUri = uri
        onAnalyzeImage(uri)
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) validateAndAnalyze(uri)
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && pendingCameraUri != null) {
            validateAndAnalyze(pendingCameraUri!!)
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val photoUri = createTempImageUri(context)
            pendingCameraUri = photoUri
            cameraLauncher.launch(photoUri)
        } else {
            localValidationError = "Camera permission is required to capture civic issue photos."
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            fetchCurrentLocation(context) { lat, lng ->
                latitudeText = String.format(Locale.US, "%.6f", lat)
                longitudeText = String.format(Locale.US, "%.6f", lng)
            }
        } else {
            localValidationError = "Location permission denied. You can enter coordinates manually."
        }
    }

    if (permissionRationale != null) {
        AlertDialog(
            onDismissRequest = { permissionRationale = null },
            title = { Text("Permission Needed") },
            text = { Text(permissionRationale!!) },
            confirmButton = {
                TextButton(onClick = {
                    val reason = permissionRationale
                    permissionRationale = null
                    if (reason?.contains("Camera") == true) {
                        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                    } else {
                        locationPermissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    }
                }) { Text("Continue") }
            },
            dismissButton = {
                TextButton(onClick = { permissionRationale = null }) { Text("Cancel") }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BackgroundSlate)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Report a Civic Issue", style = MaterialTheme.typography.headlineSmall)

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    permissionRationale = "Camera access lets you capture live photos of potholes, road damage, or garbage."
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.CameraAlt, contentDescription = null)
                Spacer(modifier = Modifier.padding(4.dp))
                Text("Camera")
            }
            OutlinedButton(
                onClick = { galleryLauncher.launch("image/*") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                Spacer(modifier = Modifier.padding(4.dp))
                Text("Gallery")
            }
        }

        if (selectedImageUri != null) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = SurfaceWhite),
                border = androidx.compose.foundation.BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(4f / 3f)
                            .clip(RoundedCornerShape(12.dp))
                    ) {
                        AsyncImage(
                            model = selectedImageUri,
                            contentDescription = "Selected civic issue image",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        val detections = uiState.analysisResult?.detections.orEmpty()
                        if (detections.isNotEmpty()) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                detections.forEach { box ->
                                    val coords = box.bbox
                                    if (coords != null && coords.size == 4) {
                                        val left = coords[0].coerceIn(0f, 1f) * size.width
                                        val top = coords[1].coerceIn(0f, 1f) * size.height
                                        val right = coords[2].coerceIn(0f, 1f) * size.width
                                        val bottom = coords[3].coerceIn(0f, 1f) * size.height
                                        drawRect(
                                            color = AccentBlue,
                                            topLeft = Offset(left, top),
                                            size = Size((right - left).coerceAtLeast(8f), (bottom - top).coerceAtLeast(8f)),
                                            style = Stroke(width = 5f)
                                        )
                                    }
                                }
                            }
                        }
                        IconButton(
                            onClick = {
                                selectedImageUri = null
                                onClearAnalysis()
                            },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(50))
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove image", tint = Color.White)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    if (uiState.isAnalyzing) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.height(18.dp))
                            Spacer(modifier = Modifier.padding(6.dp))
                            Text("Analyzing image with YOLO11n backend...")
                        }
                    } else if (uiState.analysisResult != null) {
                        val res = uiState.analysisResult
                        Text(
                            text = "AI Analysis Completed",
                            color = SuccessGreen,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Suggested Category: ${res.suggestedCategory} · Detections: ${res.detectionCount}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        res.detections.orEmpty().forEach { det ->
                            val confText = det.confidence?.let { " (${(it * 100).toInt()}%)" } ?: ""
                            Text(
                                text = "• ${det.label}$confText",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }

        Text("Confirm Issue Category", style = MaterialTheme.typography.titleMedium)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            categories.orEmpty().forEach { cat ->
                FilterChip(
                    selected = selectedCategory == cat,
                    onClick = { selectedCategory = cat },
                    label = { Text(cat) }
                )
            }
        }

        OutlinedTextField(
            value = description,
            onValueChange = { description = it },
            label = { Text("Description") },
            minLines = 3,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        OutlinedTextField(
            value = location,
            onValueChange = { location = it },
            label = { Text("Location / Street Landmark") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = latitudeText,
                onValueChange = { latitudeText = it },
                label = { Text("Latitude") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )
            OutlinedTextField(
                value = longitudeText,
                onValueChange = { longitudeText = it },
                label = { Text("Longitude") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )
        }

        OutlinedButton(
            onClick = {
                permissionRationale = "Location access tags exact GPS coordinates so municipal teams can locate the issue."
            },
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Rounded.MyLocation, contentDescription = null)
            Spacer(modifier = Modifier.padding(4.dp))
            Text("Use Current GPS Location")
        }

        val activeError = localValidationError ?: uiState.error
        if (activeError != null) {
            Text(activeError, color = ErrorRed, style = MaterialTheme.typography.bodyMedium)
        }

        Button(
            onClick = {
                val uri = selectedImageUri
                if (uri == null) {
                    localValidationError = "Please capture or select a photo (JPG, PNG, WEBP under 5 MB)."
                    return@Button
                }
                onSubmitReport(
                    uri,
                    selectedCategory,
                    uiState.analysisResult?.suggestedCategory,
                    description,
                    location,
                    latitudeText.toDoubleOrNull(),
                    longitudeText.toDoubleOrNull(),
                    onReportCreated
                )
            },
            enabled = !uiState.isSubmitting && !uiState.isAnalyzing,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
        ) {
            if (uiState.isSubmitting) {
                CircularProgressIndicator(color = SurfaceWhite, strokeWidth = 2.dp)
            } else {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null)
                Spacer(modifier = Modifier.padding(4.dp))
                Text("Submit Report", fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

private fun validateImageUri(context: Context, uri: Uri): String? {
    val mime = context.contentResolver.getType(uri)?.lowercase() ?: "image/jpeg"
    val allowed = setOf("image/jpeg", "image/jpg", "image/png", "image/webp")
    if (mime !in allowed) {
        return "Unsupported file format. Please choose JPG, JPEG, PNG, or WEBP."
    }
    context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
        val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
        if (cursor.moveToFirst() && sizeIndex >= 0) {
            val size = cursor.getLong(sizeIndex)
            if (size > 5L * 1024L * 1024L) {
                return "Image is larger than 5 MB. Please select a smaller image."
            }
        }
    }
    return null
}

private fun createTempImageUri(context: Context): Uri {
    val dir = File(context.cacheDir, "images").apply { mkdirs() }
    val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

@SuppressLint("MissingPermission")
private fun fetchCurrentLocation(context: Context, onResult: (Double, Double) -> Unit) {
    val fused = LocationServices.getFusedLocationProviderClient(context)
    fused.lastLocation.addOnSuccessListener { loc ->
        if (loc != null) {
            onResult(loc.latitude, loc.longitude)
        }
    }
}
