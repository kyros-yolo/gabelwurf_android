package com.example.ui.modals

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.model.FoodProduct
import com.example.domain.model.MealType
import com.example.domain.util.GermanNumberUtil
import com.example.ui.components.GabelwurfCard
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.Tactile3DButtonStyle
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BarcodeScannerModal(
    selectedMeal: MealType,
    onDismiss: () -> Unit,
    onResolveBarcode: suspend (String) -> FoodProduct?,
    onLogProduct: (FoodProduct, Int, MealType) -> Unit,
    onCreateNewWithBarcode: (String) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val reducedMotion = LocalReducedMotion.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted
    }

    LaunchedEffect(Unit) {
        if (!hasPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    var detectedBarcode by remember { mutableStateOf<String?>(null) }
    var isResolving by remember { mutableStateOf(false) }
    var resolvedProduct by remember { mutableStateOf<FoodProduct?>(null) }
    var notFoundBarcode by remember { mutableStateOf<String?>(null) }
    var gramsText by remember { mutableStateOf("100") }
    var torchEnabled by remember { mutableStateOf(false) }
    var activeCamera by remember { mutableStateOf<Camera?>(null) }
    var boundCameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    val isActive = remember { AtomicBoolean(true) }

    fun handleBarcode(code: String) {
        if (!isActive.get() || isResolving || detectedBarcode == code) return
        detectedBarcode = code
        isResolving = true
        resolvedProduct = null
        notFoundBarcode = null
        scope.launch {
            val found = onResolveBarcode(code)
            if (!isActive.get()) return@launch
            isResolving = false
            if (found != null) {
                resolvedProduct = found
                gramsText = found.defaultServingG.toString()
            } else {
                notFoundBarcode = code
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (reducedMotion) Modifier
                    else Modifier.animateContentSize(animationSpec = spring(dampingRatio = 0.8f, stiffness = 360f))
                )
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Barcode-Scanner", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Ziel: ${selectedMeal.labelDe}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    if (hasPermission && activeCamera?.cameraInfo?.hasFlashUnit() == true) {
                        IconButton(onClick = {
                            torchEnabled = !torchEnabled
                            activeCamera?.cameraControl?.enableTorch(torchEnabled)
                        }) {
                            Icon(
                                imageVector = if (torchEnabled) Icons.Filled.FlashlightOn else Icons.Filled.FlashlightOff,
                                contentDescription = "Blitzlicht"
                            )
                        }
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Schließen")
                    }
                }
            }

            if (!hasPermission) {
                GabelwurfCard {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            Icons.Filled.QrCodeScanner,
                            contentDescription = null,
                            modifier = Modifier.size(40.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text("Kamera-Berechtigung benötigt", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Für das Scannen von Produktbarcodes benötigt Gabelwurf Zugriff auf deine Kamera.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Tactile3DButton(
                                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Berechtigung", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Tactile3DButton(
                                onClick = {
                                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                                        data = Uri.fromParts("package", context.packageName, null)
                                    }
                                    runCatching { context.startActivity(intent) }
                                },
                                style = Tactile3DButtonStyle.SECONDARY_DARK,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Einstellungen", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(230.dp)
                        .clip(RoundedCornerShape(18.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    val executor = remember { Executors.newSingleThreadExecutor() }
                    DisposableEffect(Unit) {
                        onDispose {
                            isActive.set(false)
                            runCatching { activeCamera?.cameraControl?.enableTorch(false) }
                            runCatching { boundCameraProvider?.unbindAll() }
                            executor.shutdownNow()
                        }
                    }

                    AndroidView(
                        factory = { ctx ->
                            val previewView = PreviewView(ctx)
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                            cameraProviderFuture.addListener({
                                if (!isActive.get()) return@addListener
                                runCatching {
                                    val cameraProvider = cameraProviderFuture.get()
                                    boundCameraProvider = cameraProvider
                                    val preview = Preview.Builder().build().apply {
                                        surfaceProvider = previewView.surfaceProvider
                                    }
                                    val analyzer = ImageAnalysis.Builder()
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .build()
                                        .apply {
                                            setAnalyzer(executor, ZxingBarcodeAnalyzer(isActive) { code ->
                                                if (isActive.get()) {
                                                    previewView.post { handleBarcode(code) }
                                                }
                                            })
                                        }
                                    cameraProvider.unbindAll()
                                    activeCamera = cameraProvider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                        preview,
                                        analyzer
                                    )
                                }
                            }, ContextCompat.getMainExecutor(ctx))
                            previewView
                        },
                        modifier = Modifier.matchParentSize()
                    )

                    Surface(
                        modifier = Modifier.size(width = 220.dp, height = 110.dp),
                        color = Color.Transparent,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.secondary)
                    ) {}
                }
            }

            if (isResolving) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.size(10.dp))
                    Text("Suche Barcode $detectedBarcode…", style = MaterialTheme.typography.bodyMedium)
                }
            }

            resolvedProduct?.let { product ->
                GabelwurfCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(product.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${GermanNumberUtil.formatOneDecimal(product.kcalPer100g)} kcal/100g · Barcode ${product.barcode.orEmpty()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = gramsText,
                            onValueChange = { gramsText = it.filter { ch -> ch.isDigit() } },
                            label = { Text("Menge (g)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Tactile3DButton(
                                onClick = {
                                    val g = gramsText.toIntOrNull()?.takeIf { it > 0 } ?: product.defaultServingG
                                    onLogProduct(product, g, selectedMeal)
                                    onDismiss()
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Zu ${selectedMeal.labelDe}", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Tactile3DButton(
                                onClick = {
                                    detectedBarcode = null
                                    resolvedProduct = null
                                },
                                style = Tactile3DButtonStyle.SECONDARY_DARK
                            ) {
                                Text("Neu", maxLines = 1)
                            }
                        }
                    }
                }
            }

            notFoundBarcode?.let { code ->
                GabelwurfCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Barcode $code nicht gefunden", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Tactile3DButton(
                                onClick = {
                                    onDismiss()
                                    onCreateNewWithBarcode(code)
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Produkt anlegen", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Tactile3DButton(
                                onClick = {
                                    detectedBarcode = null
                                    notFoundBarcode = null
                                },
                                style = Tactile3DButtonStyle.SECONDARY_DARK
                            ) {
                                Text("Nochmal", maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

private class ZxingBarcodeAnalyzer(
    private val isActive: AtomicBoolean,
    private val onBarcodeDetected: (String) -> Unit
) : ImageAnalysis.Analyzer {
    private var reusableBuffer = ByteArray(0)
    private val reader = MultiFormatReader().apply {
        setHints(
            mapOf(
                DecodeHintType.POSSIBLE_FORMATS to listOf(
                    BarcodeFormat.EAN_13,
                    BarcodeFormat.EAN_8,
                    BarcodeFormat.UPC_A,
                    BarcodeFormat.UPC_E,
                    BarcodeFormat.CODE_128
                ),
                DecodeHintType.TRY_HARDER to true
            )
        )
    }

    override fun analyze(image: ImageProxy) {
        try {
            if (!isActive.get()) return
            val plane = image.planes.firstOrNull() ?: return
            val buffer = plane.buffer
            val needed = buffer.remaining()
            if (reusableBuffer.size < needed) {
                reusableBuffer = ByteArray(needed)
            }
            buffer.get(reusableBuffer, 0, needed)
            val source = PlanarYUVLuminanceSource(
                reusableBuffer,
                plane.rowStride,
                image.height,
                0,
                0,
                image.width.coerceAtMost(plane.rowStride),
                image.height,
                false
            )
            val bitmap = BinaryBitmap(HybridBinarizer(source))
            val result = reader.decodeWithState(bitmap)
            if (result.text.isNotBlank() && isActive.get()) {
                onBarcodeDetected(result.text)
            }
        } catch (_: Exception) {
            // No barcode found in current frame
        } finally {
            reader.reset()
            image.close()
        }
    }
}
