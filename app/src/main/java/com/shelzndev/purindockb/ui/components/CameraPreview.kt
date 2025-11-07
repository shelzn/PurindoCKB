package com.shelzndev.purindockb.ui.components

import android.Manifest
import android.util.Log
import android.view.OrientationEventListener
import android.view.Surface
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Collections
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import android.graphics.BitmapFactory
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color
import android.graphics.Typeface
import androidx.annotation.RequiresPermission
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.concurrent.ExecutorService

@Composable
fun CameraPreview(cameraExecutor: ExecutorService) {
    val context = LocalContext.current
    val lifecycleOwner = context as ComponentActivity
    val scope = rememberCoroutineScope()
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var showGallery by remember { mutableStateOf(false) }
    var flashVisible by remember { mutableStateOf(false) }

    BackHandler(enabled = showGallery) {
        showGallery = false
    }

    if (showGallery) {
        GalleryScreen(onBack = { showGallery = false })
    } else {
        Box(modifier = Modifier.fillMaxSize()) {
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                    val orientationListener = object : OrientationEventListener(ctx) {
                        override fun onOrientationChanged(orientation: Int) {
                            val rotation = when (orientation) {
                                in 45..134 -> Surface.ROTATION_270
                                in 135..224 -> Surface.ROTATION_180
                                in 225..314 -> Surface.ROTATION_90
                                else -> Surface.ROTATION_0
                            }
                            imageCapture?.targetRotation = rotation
                        }
                    }

                    orientationListener.enable()

                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()

                        val preview = Preview.Builder().build()
                        val capture = ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                            .setJpegQuality(100)
                            .setTargetRotation(previewView.display.rotation)
                            .build()

                        imageCapture = capture
                        preview.surfaceProvider = previewView.surfaceProvider

                        try {
                            cameraProvider.unbindAll()
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                capture
                            )
                        } catch (e: Exception) {
                            Log.e("CameraPreview", "Use case binding failed", e)
                        }
                    }, ContextCompat.getMainExecutor(ctx))

                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )

            AnimatedVisibility(
                visible = flashVisible,
                enter = fadeIn(animationSpec = androidx.compose.animation.core.tween(80)),
                exit = fadeOut(animationSpec = androidx.compose.animation.core.tween(180)),
                modifier = Modifier
                    .fillMaxSize()
                    .background(androidx.compose.ui.graphics.Color.White.copy(alpha = 0.3f))
            ) {}

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 40.dp),
                horizontalArrangement = Arrangement.spacedBy(40.dp)
            ) {
                IconButton(
                    onClick = { showGallery = true },
                    modifier = Modifier
                        .size(70.dp)
                        .background(
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.8f),
                            shape = CircleShape
                        )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Collections,
                        contentDescription = "Galeri",
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(40.dp)
                    )
                }

                IconButton(
                    onClick = {
                        val now = System.currentTimeMillis()
                        val dateFormat = SimpleDateFormat("yyyyMMdd-HHmmss", Locale("id", "ID"))
                        val formattedDate = dateFormat.format(now)

                        val photoFile = File(
                            context.externalMediaDirs.first(),
                            "CKB_${formattedDate}.jpg"
                        )

                        val output = ImageCapture.OutputFileOptions.Builder(photoFile).build()

                        imageCapture?.takePicture(
                            output,
                            ContextCompat.getMainExecutor(context),
                            object : ImageCapture.OnImageSavedCallback {
                                override fun onError(exc: ImageCaptureException) {
                                    Toast.makeText(context, "Gagal: ${exc.message}", Toast.LENGTH_SHORT).show()
                                }

                                @RequiresPermission(allOf = [Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION])
                                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                                    scope.launch {
                                        flashVisible = true
                                        delay(150)
                                        flashVisible = false
                                    }

                                    val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

                                    fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                                        val now = System.currentTimeMillis()
                                        val jam = SimpleDateFormat("HH:mm", Locale("id", "ID")).format(now)
                                        val tanggal = SimpleDateFormat("dd/MM/yyyy", Locale("id", "ID")).format(now)
                                        val hari = SimpleDateFormat("EEEE", Locale("id", "ID")).format(now)

                                        val lokasiText = if (location != null) {
                                            "Lat: %.5f, Lon: %.5f".format(location.latitude, location.longitude)
                                        } else {
                                            "Lokasi tidak tersedia"
                                        }

                                        val bitmap = BitmapFactory.decodeFile(photoFile.absolutePath)
                                        val mutableBitmap = bitmap.copy(Bitmap.Config.ARGB_8888, true)
                                        val canvas = Canvas(mutableBitmap)

                                        val scale = mutableBitmap.height / 1080f

                                        val paintJam = Paint().apply {
                                            color = Color.WHITE
                                            textSize = 72f * scale
                                            isAntiAlias = true
                                            setShadowLayer(4f * scale, 2f, 2f, Color.BLACK)
                                            typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
                                        }

                                        val paintTanggal = Paint().apply {
                                            color = Color.WHITE
                                            textSize = 36f * scale
                                            isAntiAlias = true
                                            setShadowLayer(3f * scale, 2f, 2f, Color.BLACK)
                                        }

                                        val paintLine = Paint().apply {
                                            color = Color.rgb(255, 191, 0)
                                            strokeWidth = 4f * scale
                                            isAntiAlias = true
                                        }

                                        val paintLokasi = Paint().apply {
                                            color = Color.LTGRAY
                                            textSize = 32f * scale
                                            isAntiAlias = true
                                            setShadowLayer(3f * scale, 2f, 2f, Color.BLACK)
                                        }

                                        val marginBottom = 140f * scale
                                        val marginLeft = 60f * scale
                                        val lineHeight = paintTanggal.fontSpacing

                                        val yJam = mutableBitmap.height - marginBottom
                                        val xJam = marginLeft

                                        val jamWidth = paintJam.measureText(jam)
                                        val lineX = xJam + jamWidth + (12f * scale)

                                        val lineHeightShort = paintJam.textSize * 0.75f
                                        val lineCenterY = yJam - (paintJam.textSize / 3f)
                                        val lineTop = lineCenterY - (lineHeightShort / 2)
                                        val lineBottom = lineCenterY + (lineHeightShort / 2)

                                        val xTanggal = lineX + (14f * scale)
                                        val yTanggal = yJam - (paintJam.textSize / 3f)

                                        canvas.drawText(jam, xJam, yJam, paintJam)
                                        canvas.drawLine(lineX, lineTop, lineX, lineBottom, paintLine)
                                        canvas.drawText(tanggal, xTanggal, yTanggal, paintTanggal)
                                        canvas.drawText(hari, xTanggal, yTanggal + lineHeight, paintTanggal)
                                        canvas.drawText(lokasiText, xTanggal, yTanggal + (lineHeight * 2.2f), paintLokasi)

                                        File(photoFile.absolutePath).outputStream().use { out ->
                                            mutableBitmap.compress(Bitmap.CompressFormat.JPEG, 100, out)
                                        }

                                        Toast.makeText(
                                            context,
                                            "Foto disimpan dengan lokasi dan timestamp di ${photoFile.absolutePath}",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }.addOnFailureListener {
                                        Toast.makeText(context, "Gagal mengambil lokasi", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            }
                        )
                    },
                    modifier = Modifier
                        .size(90.dp)
                        .background(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f),
                            shape = CircleShape
                        )
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CameraAlt,
                        contentDescription = "Ambil Foto",
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(48.dp)
                    )
                }
            }
        }
    }
}
