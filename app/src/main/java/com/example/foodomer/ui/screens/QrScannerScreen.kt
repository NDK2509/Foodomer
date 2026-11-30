package com.example.foodomer.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.ImageFormat
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.Icon
import androidx.compose.material.MaterialTheme
import androidx.compose.material.SnackbarHost
import androidx.compose.material.SnackbarHostState
import androidx.compose.material.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import com.example.foodomer.R
import com.example.foodomer.share.FoodSharePayloadCodec
import com.example.foodomer.ui.components.core.CommonButton
import com.example.foodomer.ui.components.core.HeaderBar
import com.example.foodomer.ui.theme.DEFAULT_PADDING
import com.example.foodomer.ui.theme.FoodomerThemeTokens
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.NotFoundException
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import com.google.zxing.qrcode.QRCodeReader
import kotlinx.coroutines.launch
import java.util.concurrent.Executors

private const val INVALID_QR_THROTTLE_MS = 2500L

@Composable
fun QrScannerScreen(
    navController: NavController? = null,
    isImportDialogOpen: Boolean = false,
    onValidUriScanned: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val extendedColors = FoodomerThemeTokens.colors
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var permissionDeniedOnce by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
        if (!granted) {
            permissionDeniedOnce = true
        }
    }

    // Refresh permission state when returning from system App Settings.
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasCameraPermission = ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var lastErrorNoticeMs by remember { mutableLongStateOf(0L) }
    val latestDialogOpen by rememberUpdatedState(isImportDialogOpen)
    val latestOnValidUri by rememberUpdatedState(onValidUriScanned)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colors.background)
    ) {
        if (hasCameraPermission) {
            CameraQrPreview(
                isPaused = latestDialogOpen,
                onQrText = { rawText ->
                    if (latestDialogOpen) return@CameraQrPreview
                    if (FoodSharePayloadCodec.isFoodomerShareUri(rawText)) {
                        latestOnValidUri(rawText)
                    } else {
                        val now = System.currentTimeMillis()
                        if (now - lastErrorNoticeMs >= INVALID_QR_THROTTLE_MS) {
                            lastErrorNoticeMs = now
                            scope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar("Not a valid Foodomer QR code.")
                            }
                        }
                    }
                },
                onCameraError = { message ->
                    scope.launch {
                        snackbarHostState.currentSnackbarData?.dismiss()
                        snackbarHostState.showSnackbar(message)
                    }
                }
            )

            // Viewfinder framing overlay
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(240.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .border(3.dp, MaterialTheme.colors.primary, RoundedCornerShape(24.dp))
                            .background(Color.Transparent)
                    )
                    Spacer(Modifier.height(18.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.Black.copy(alpha = 0.6f))
                            .padding(horizontal = 14.dp, vertical = 8.dp)
                    ) {
                        Text(
                            text = "Point camera at a Foodomer QR code",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = DEFAULT_PADDING),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    painter = painterResource(R.drawable.icon_qr_code_scanner),
                    contentDescription = null,
                    tint = MaterialTheme.colors.primary,
                    modifier = Modifier.size(56.dp)
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Camera Permission Needed",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colors.onBackground,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Allow camera access to scan shared Foodomer QR codes.",
                    fontSize = 14.sp,
                    color = extendedColors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(22.dp))
                CommonButton(
                    label = "Grant Camera Permission",
                    onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }
                )
                if (permissionDeniedOnce) {
                    Spacer(Modifier.height(12.dp))
                    CommonButton(
                        label = "Open App Settings",
                        reversedColor = true,
                        onClick = {
                            val intent = Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            )
                            context.startActivity(intent)
                        }
                    )
                }
            }
        }

        HeaderBar(
            navController = navController,
            showBackButton = true,
            iconColor = MaterialTheme.colors.onSurface,
            iconContainerColor = MaterialTheme.colors.surface.copy(alpha = 0.88f),
            iconBorderColor = extendedColors.cardBorder,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = DEFAULT_PADDING, vertical = 8.dp),
            title = {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colors.surface.copy(alpha = 0.88f))
                        .border(1.dp, extendedColors.cardBorder, RoundedCornerShape(20.dp))
                        .padding(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "Scan Dish QR",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colors.onSurface
                    )
                }
            }
        )

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = DEFAULT_PADDING, vertical = 20.dp)
        )
    }
}

@Composable
private fun CameraQrPreview(
    isPaused: Boolean,
    onQrText: (String) -> Unit,
    onCameraError: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val mainExecutor = remember(context) { ContextCompat.getMainExecutor(context) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val previewView = remember(context) {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
        }
    }
    val latestIsPaused by rememberUpdatedState(isPaused)
    val latestOnQrText by rememberUpdatedState(onQrText)
    val latestOnCameraError by rememberUpdatedState(onCameraError)

    DisposableEffect(lifecycleOwner, previewView) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        var boundProvider: ProcessCameraProvider? = null
        var isDisposed = false

        val listener = Runnable {
            if (isDisposed) return@Runnable
            try {
                val cameraProvider = cameraProviderFuture.get()
                if (isDisposed) return@Runnable
                boundProvider = cameraProvider

                val preview = Preview.Builder().build().apply {
                    surfaceProvider = previewView.surfaceProvider
                }

                val qrReader = QRCodeReader()
                val decodeHints = mapOf(
                    DecodeHintType.POSSIBLE_FORMATS to listOf(BarcodeFormat.QR_CODE)
                )

                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .apply {
                        setAnalyzer(analysisExecutor) { imageProxy ->
                            analyzeImageProxy(
                                imageProxy = imageProxy,
                                isPaused = latestIsPaused,
                                qrReader = qrReader,
                                decodeHints = decodeHints,
                                onDecoded = { text ->
                                    mainExecutor.execute { latestOnQrText(text) }
                                }
                            )
                        }
                    }

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis
                )
            } catch (_: Exception) {
                if (!isDisposed) {
                    latestOnCameraError("Could not start camera preview.")
                }
            }
        }

        cameraProviderFuture.addListener(listener, mainExecutor)

        onDispose {
            isDisposed = true
            boundProvider?.unbindAll()
            analysisExecutor.shutdown()
        }
    }

    AndroidView(
        factory = { previewView },
        modifier = Modifier.fillMaxSize()
    )
}

private fun analyzeImageProxy(
    imageProxy: ImageProxy,
    isPaused: Boolean,
    qrReader: QRCodeReader,
    decodeHints: Map<DecodeHintType, Any>,
    onDecoded: (String) -> Unit
) {
    try {
        if (isPaused) return
        if (imageProxy.format != ImageFormat.YUV_420_888 || imageProxy.planes.isEmpty()) return

        val width = imageProxy.width
        val height = imageProxy.height
        val yPlane = imageProxy.planes[0]
        val yBuffer = yPlane.buffer
        val rowStride = yPlane.rowStride
        val pixelStride = yPlane.pixelStride

        val yBytes = ByteArray(width * height)
        yBuffer.rewind()
        if (pixelStride == 1 && rowStride == width) {
            yBuffer.get(yBytes, 0, yBytes.size)
        } else {
            val rowBuffer = ByteArray(rowStride)
            for (row in 0 until height) {
                val remaining = yBuffer.remaining()
                val toRead = minOf(rowStride, remaining)
                if (toRead <= 0) break
                yBuffer.get(rowBuffer, 0, toRead)
                val destOffset = row * width
                for (col in 0 until width) {
                    val srcIndex = col * pixelStride
                    if (srcIndex < toRead) {
                        yBytes[destOffset + col] = rowBuffer[srcIndex]
                    }
                }
            }
        }

        val source = PlanarYUVLuminanceSource(
            yBytes,
            width,
            height,
            0,
            0,
            width,
            height,
            false
        )
        val bitmap = BinaryBitmap(HybridBinarizer(source))
        val result = qrReader.decode(bitmap, decodeHints)
        val text = result.text
        if (!text.isNullOrBlank()) {
            onDecoded(text)
        }
    } catch (_: NotFoundException) {
        // Frame contained no QR code; expected during live scanning.
    } catch (_: Exception) {
        // Ignore transient decode errors on partial/blurred frames.
    } finally {
        qrReader.reset()
        imageProxy.close()
    }
}
