package com.example.bab9_camerax

import android.Manifest
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.view.Surface
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import coil.compose.rememberAsyncImagePainter
import com.example.bab9_camerax.ui.theme.BAB9_CAMERAXTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BAB9_CAMERAXTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    CameraScreen()
                }
            }
        }
    }
}

@Composable
fun CameraScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var hasCameraPermission by remember { mutableStateOf(false) }
    var previewView by remember { mutableStateOf<PreviewView?>(null) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var lastCapturedImageUri by remember { mutableStateOf<Uri?>(null) }
    var isTorchOn by remember { mutableStateOf(false) }
    var isBackCamera by remember { mutableStateOf(true) }
    var showMessage by remember { mutableStateOf<String?>(null) }
    var isCapturing by remember { mutableStateOf(false) }

    // Permission launcher
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            showMessage = "Izin kamera diperlukan untuk menggunakan aplikasi ini"
        }
    }

    // Request permission on first launch
    LaunchedEffect(Unit) {
        val permission = Manifest.permission.CAMERA
        hasCameraPermission = ContextCompat.checkSelfPermission(
            context,
            permission
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED

        if (!hasCameraPermission) {
            permissionLauncher.launch(permission)
        }
    }

    // Setup camera when permission granted
    LaunchedEffect(hasCameraPermission, previewView, isBackCamera) {
        if (hasCameraPermission && previewView != null) {
            try {
                Log.d("CameraScreen", "Setting up camera...")
                val provider = getCameraProvider(context)

                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView!!.surfaceProvider)
                }

                val cameraSelector = if (isBackCamera) {
                    CameraSelector.DEFAULT_BACK_CAMERA
                } else {
                    CameraSelector.DEFAULT_FRONT_CAMERA
                }

                val imageCaptureBuilder = ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .setTargetRotation(previewView!!.display?.rotation ?: Surface.ROTATION_0)

                val newImageCapture = imageCaptureBuilder.build()
                imageCapture = newImageCapture

                provider.unbindAll()
                camera = provider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview,
                    newImageCapture
                )

                Log.d("CameraScreen", "Camera setup complete! ImageCapture ready: ${imageCapture != null}")

                // Reset torch state when switching cameras
                isTorchOn = false
            } catch (e: Exception) {
                Log.e("CameraScreen", "Error setting up camera", e)
                showMessage = "Error: ${e.localizedMessage}"
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (hasCameraPermission) {
            // Camera Preview
            AndroidView(
                factory = { ctx ->
                    PreviewView(ctx).apply {
                        scaleType = PreviewView.ScaleType.FILL_CENTER
                        previewView = this
                    }
                },
                modifier = Modifier.fillMaxSize()
            )

            // Controls overlay
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    // Flash toggle
                    IconButton(
                        onClick = {
                            camera?.let {
                                isTorchOn = !isTorchOn
                                it.cameraControl.enableTorch(isTorchOn)
                            }
                        },
                        modifier = Modifier
                            .background(
                                Color.Black.copy(alpha = 0.5f),
                                CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = if (isTorchOn) Icons.Default.FlashOn else Icons.Default.FlashOff,
                            contentDescription = if (isTorchOn) "Flash On" else "Flash Off",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    // Camera switch
                    IconButton(
                        onClick = {
                            isBackCamera = !isBackCamera
                        },
                        modifier = Modifier
                            .background(
                                Color.Black.copy(alpha = 0.5f),
                                CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Cameraswitch,
                            contentDescription = "Switch Camera",
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                // Bottom controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Last captured image thumbnail
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Gray.copy(alpha = 0.3f))
                            .border(2.dp, Color.White, RoundedCornerShape(8.dp))
                    ) {
                        lastCapturedImageUri?.let { uri ->
                            Image(
                                painter = rememberAsyncImagePainter(uri),
                                contentDescription = "Last Photo",
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }

                    // Capture button
                    IconButton(
                        onClick = {
                            Log.d("CameraScreen", "Button clicked!")
                            Log.d("CameraScreen", "isCapturing: $isCapturing")
                            Log.d("CameraScreen", "imageCapture null?: ${imageCapture == null}")

                            val currentImageCapture = imageCapture
                            if (!isCapturing && currentImageCapture != null) {
                                Log.d("CameraScreen", "Starting photo capture...")
                                isCapturing = true
                                takePhoto(
                                    context = context,
                                    imageCapture = currentImageCapture,
                                    onPhotoSaved = { uri: Uri ->
                                        Log.d("CameraScreen", "Photo saved: $uri")
                                        lastCapturedImageUri = uri
                                        showMessage = "Foto tersimpan di Pictures/KameraKu"
                                        isCapturing = false
                                    },
                                    onError = { exception: ImageCaptureException ->
                                        Log.e("CameraScreen", "Photo capture error", exception)
                                        showMessage = "Error: ${exception.message}"
                                        isCapturing = false
                                    }
                                )
                            } else if (currentImageCapture == null) {
                                Log.w("CameraScreen", "ImageCapture is null!")
                                showMessage = "Kamera belum siap, tunggu sebentar..."
                            } else {
                                Log.w("CameraScreen", "Already capturing!")
                            }
                        },
                        enabled = !isCapturing && imageCapture != null,
                        modifier = Modifier
                            .size(80.dp)
                            .background(
                                if (isCapturing) Color.Gray else Color.White,
                                CircleShape
                            )
                            .border(
                                4.dp,
                                if (isCapturing) Color.DarkGray else Color.Gray,
                                CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.CameraAlt,
                            contentDescription = "Take Photo",
                            tint = if (isCapturing) Color.White else Color.Black,
                            modifier = Modifier.size(40.dp)
                        )
                    }

                    // Placeholder for symmetry
                    Spacer(modifier = Modifier.size(60.dp))
                }
            }
        } else {
            // Permission denied UI
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = Icons.Default.CameraAlt,
                    contentDescription = null,
                    modifier = Modifier.size(100.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Izin Kamera Diperlukan",
                    style = MaterialTheme.typography.headlineSmall
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Aplikasi ini memerlukan akses kamera untuk mengambil foto",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        permissionLauncher.launch(Manifest.permission.CAMERA)
                    }
                ) {
                    Text("Berikan Izin Kamera")
                }
            }
        }

        // Toast messages
        showMessage?.let { message ->
            LaunchedEffect(message) {
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
                showMessage = null
            }
        }
    }
}
