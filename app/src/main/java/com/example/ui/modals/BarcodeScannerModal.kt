package com.example.ui.modals

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.util.Size
import android.view.HapticFeedbackConstants
import android.view.MotionEvent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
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
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.logic.NutritionCalculator
import com.example.domain.model.FoodProduct
import com.example.domain.model.MealType
import com.example.domain.util.GermanNumberUtil
import com.example.ui.components.GabelwurfCard
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.Tactile3DButtonStyle
import com.example.ui.theme.AquaGradients
import com.example.ui.theme.AquaOnAccent
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.Result
import com.google.zxing.common.GlobalHistogramBinarizer
import com.google.zxing.common.HybridBinarizer
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

private val ALL_SUPPORTED_BARCODE_FORMATS = listOf(
    BarcodeFormat.EAN_13,
    BarcodeFormat.EAN_8,
    BarcodeFormat.UPC_A,
    BarcodeFormat.UPC_E,
    BarcodeFormat.CODE_128,
    BarcodeFormat.CODE_39,
    BarcodeFormat.CODE_93,
    BarcodeFormat.ITF,
    BarcodeFormat.CODABAR,
    BarcodeFormat.QR_CODE,
    BarcodeFormat.DATA_MATRIX,
    BarcodeFormat.AZTEC,
    BarcodeFormat.PDF_417,
    BarcodeFormat.RSS_14,
    BarcodeFormat.RSS_EXPANDED
)

@SuppressLint("ClickableViewAccessibility")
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
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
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
    var detectedFormat by remember { mutableStateOf<String?>(null) }
    var isResolving by remember { mutableStateOf(false) }
    var resolvedProduct by remember { mutableStateOf<FoodProduct?>(null) }
    var notFoundBarcode by remember { mutableStateOf<String?>(null) }
    var gramsText by remember { mutableStateOf("100") }
    var torchEnabled by remember { mutableStateOf(false) }
    var activeCamera by remember { mutableStateOf<Camera?>(null) }
    var boundCameraProvider by remember { mutableStateOf<ProcessCameraProvider?>(null) }
    var cameraError by remember { mutableStateOf<String?>(null) }
    val isActive = remember { AtomicBoolean(true) }

    fun handleBarcode(code: String, formatName: String) {
        val clean = code.trim()
        if (!isActive.get() || clean.isEmpty() || isResolving || detectedBarcode == clean) return
        view.performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY)
        detectedBarcode = clean
        detectedFormat = formatName
        isResolving = true
        resolvedProduct = null
        notFoundBarcode = null
        scope.launch {
            val found = onResolveBarcode(clean)
            if (!isActive.get()) return@launch
            isResolving = false
            if (found != null) {
                view.performHapticFeedback(HapticFeedbackConstants.CONFIRM)
                resolvedProduct = found
                gramsText = found.defaultServingG.toString()
            } else {
                notFoundBarcode = clean
            }
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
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
                    Text("Code-Scanner", style = MaterialTheme.typography.titleLarge)
                    Text(
                        text = "Ziel: ${selectedMeal.labelDe} · Rückkamera · Alle Codes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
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
                            "Für das Scannen von Produkt- und QR-Codes benötigt Gabelwurf Zugriff auf die Rückkamera.",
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
                        .height(250.dp)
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
                            val previewView = PreviewView(ctx).apply {
                                scaleType = PreviewView.ScaleType.FILL_CENTER
                                implementationMode = PreviewView.ImplementationMode.PERFORMANCE
                            }
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                            cameraProviderFuture.addListener({
                                if (!isActive.get()) return@addListener
                                runCatching {
                                    val cameraProvider = cameraProviderFuture.get()
                                    boundCameraProvider = cameraProvider
                                    if (!cameraProvider.hasCamera(CameraSelector.DEFAULT_BACK_CAMERA)) {
                                        cameraError = "Keine Rückkamera auf diesem Gerät gefunden."
                                        return@addListener
                                    }

                                    val resolutionSelector = ResolutionSelector.Builder()
                                        .setResolutionStrategy(
                                            ResolutionStrategy(
                                                Size(1280, 720),
                                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                            )
                                        )
                                        .build()

                                    val preview = Preview.Builder()
                                        .setResolutionSelector(resolutionSelector)
                                        .build()
                                        .apply {
                                            surfaceProvider = previewView.surfaceProvider
                                        }

                                    val analyzer = ImageAnalysis.Builder()
                                        .setResolutionSelector(resolutionSelector)
                                        .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_YUV_420_888)
                                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                                        .build()
                                        .apply {
                                            setAnalyzer(
                                                executor,
                                                ZxingBarcodeAnalyzer(isActive) { code, format ->
                                                    if (isActive.get()) {
                                                        previewView.post { handleBarcode(code, format) }
                                                    }
                                                }
                                            )
                                        }

                                    cameraProvider.unbindAll()
                                    val camera = cameraProvider.bindToLifecycle(
                                        lifecycleOwner,
                                        CameraSelector.DEFAULT_BACK_CAMERA,
                                        preview,
                                        analyzer
                                    )
                                    activeCamera = camera
                                    cameraError = null

                                    // Initial center auto-focus so barcodes lock razor-sharp immediately
                                    previewView.post {
                                        val point = previewView.meteringPointFactory.createPoint(
                                            previewView.width / 2f,
                                            previewView.height / 2f
                                        )
                                        val action = FocusMeteringAction.Builder(point)
                                            .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                            .build()
                                        runCatching { camera.cameraControl.startFocusAndMetering(action) }
                                    }

                                    // Tap-to-focus anywhere on the preview
                                    previewView.setOnTouchListener { v, event ->
                                        if (event.action == MotionEvent.ACTION_UP) {
                                            val point = previewView.meteringPointFactory.createPoint(event.x, event.y)
                                            val action = FocusMeteringAction.Builder(point)
                                                .setAutoCancelDuration(3, TimeUnit.SECONDS)
                                                .build()
                                            runCatching { camera.cameraControl.startFocusAndMetering(action) }
                                            v.performClick()
                                        }
                                        true
                                    }
                                }.onFailure {
                                    cameraError = "Rückkamera konnte nicht gestartet werden."
                                }
                            }, ContextCompat.getMainExecutor(ctx))
                            previewView
                        },
                        modifier = Modifier.matchParentSize()
                    )

                    Surface(
                        modifier = Modifier.size(width = 236.dp, height = 136.dp),
                        color = Color.Transparent,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            width = if (resolvedProduct != null) 3.dp else 2.dp,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    ) {}

                    Text(
                        text = cameraError ?: "Tippen zum Fokussieren · EAN, QR, Code 128, DataMatrix …",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                            .background(Color.Black.copy(alpha = 0.58f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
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
                    Text(
                        "Suche ${detectedFormat ?: "Code"} $detectedBarcode…",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            resolvedProduct?.let { product ->
                val activeGrams = gramsText.toIntOrNull()?.takeIf { it > 0 } ?: product.defaultServingG
                val preview = remember(product, activeGrams) {
                    NutritionCalculator.computeMacros(product, activeGrams)
                }
                val portionText = remember(product.servingUnitLabel, product.defaultServingG) {
                    val label = product.servingUnitLabel?.takeIf { it.isNotBlank() }
                    when {
                        label != null && label.contains("${product.defaultServingG}") -> "Portion: $label"
                        label != null -> "Portion: $label (${product.defaultServingG} g)"
                        else -> "Portion: ${product.defaultServingG} g"
                    }
                }
                val macroSummary = remember(preview) {
                    "${preview.kcal} kcal · P ${GermanNumberUtil.formatOneDecimal(preview.protein)}g · KH ${GermanNumberUtil.formatOneDecimal(preview.carbs)}g · F ${GermanNumberUtil.formatOneDecimal(preview.fat)}g"
                }

                GabelwurfCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    product.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    buildString {
                                        if (!product.brand.isNullOrBlank()) append("${product.brand} · ")
                                        append("${GermanNumberUtil.formatOneDecimal(product.kcalPer100g)} kcal/100g")
                                        if (!product.barcode.isNullOrBlank()) append(" · ${product.barcode}")
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (!detectedFormat.isNullOrBlank()) {
                                Box(
                                    modifier = Modifier
                                        .padding(start = 8.dp)
                                        .background(AquaGradients.HorizontalAccent, RoundedCornerShape(6.dp))
                                ) {
                                    Text(
                                        text = detectedFormat!!,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = AquaOnAccent,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }

                        // Highlighted serving size & instant live macro preview
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = portionText,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = macroSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        PortionQuickChips(
                            product = product,
                            selectedGrams = gramsText.toIntOrNull() ?: -1,
                            onSelectGrams = { gramsText = it.toString() }
                        )
                        GramsStepperField(
                            gramsText = gramsText,
                            onGramsTextChange = { gramsText = it },
                            stepGrams = if (product.defaultServingG <= 25) 5 else 10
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
                                Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(
                                    "Loggen · $activeGrams g",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Tactile3DButton(
                                onClick = {
                                    detectedBarcode = null
                                    detectedFormat = null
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
                        Text(
                            "${detectedFormat ?: "Code"} erkannt: $code",
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Kein passendes Produkt gefunden – du kannst es direkt mit diesem Code anlegen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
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
                                    detectedFormat = null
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
    private val onBarcodeDetected: (String, String) -> Unit
) : ImageAnalysis.Analyzer {
    private var reusableBuffer = ByteArray(0)
    private var rotatedBuffer = ByteArray(0)
    private var frameCounter = 0

    private val reader = MultiFormatReader().apply {
        setHints(
            mapOf(
                DecodeHintType.POSSIBLE_FORMATS to ALL_SUPPORTED_BARCODE_FORMATS,
                DecodeHintType.TRY_HARDER to true,
                DecodeHintType.ALSO_INVERTED to true
            )
        )
    }

    override fun analyze(image: ImageProxy) {
        try {
            if (!isActive.get()) return
            val plane = image.planes.firstOrNull() ?: return
            val width = image.width
            val height = image.height
            val rowStride = plane.rowStride
            val pixelStride = plane.pixelStride
            val buffer = plane.buffer
            val needed = width * height

            if (reusableBuffer.size < needed) {
                reusableBuffer = ByteArray(needed)
            }
            if (pixelStride == 1 && rowStride == width) {
                buffer.get(reusableBuffer, 0, needed)
            } else {
                var dstOffset = 0
                for (row in 0 until height) {
                    val rowStart = row * rowStride
                    if (pixelStride == 1) {
                        buffer.position(rowStart)
                        buffer.get(reusableBuffer, dstOffset, width)
                        dstOffset += width
                    } else {
                        for (col in 0 until width) {
                            reusableBuffer[dstOffset++] = buffer.get(rowStart + col * pixelStride)
                        }
                    }
                }
            }

            // Pass 1: Fast normal 0-degree HybridBinarizer
            val normalSource = PlanarYUVLuminanceSource(
                reusableBuffer,
                width,
                height,
                0,
                0,
                width,
                height,
                false
            )
            decodeSafe(BinaryBitmap(HybridBinarizer(normalSource)))?.let { res ->
                emit(res)
                return
            }

            // Pass 2: GlobalHistogramBinarizer (handles glossy / low-contrast packaging fast)
            decodeSafe(BinaryBitmap(GlobalHistogramBinarizer(normalSource)))?.let { res ->
                emit(res)
                return
            }

            // Pass 3: Alternate frames try 90° rotated Y-plane for vertical/sideways barcodes
            // (keeps peak frame rate super high while still reading ANY orientation!)
            frameCounter++
            if (frameCounter % 2 == 0) {
                if (rotatedBuffer.size < needed) {
                    rotatedBuffer = ByteArray(needed)
                }
                for (y in 0 until height) {
                    val rowOffset = y * width
                    for (x in 0 until width) {
                        rotatedBuffer[x * height + (height - y - 1)] = reusableBuffer[rowOffset + x]
                    }
                }
                val rotatedSource = PlanarYUVLuminanceSource(
                    rotatedBuffer,
                    height,
                    width,
                    0,
                    0,
                    height,
                    width,
                    false
                )
                decodeSafe(BinaryBitmap(HybridBinarizer(rotatedSource)))?.let { res ->
                    emit(res)
                    return
                }
                decodeSafe(BinaryBitmap(GlobalHistogramBinarizer(rotatedSource)))?.let { res ->
                    emit(res)
                    return
                }
            }
        } catch (_: Exception) {
            // Skip unreadable frame gracefully
        } finally {
            reader.reset()
            image.close()
        }
    }

    private fun decodeSafe(bitmap: BinaryBitmap): Result? = try {
        reader.decodeWithState(bitmap)
    } catch (_: Exception) {
        null
    } finally {
        reader.reset()
    }

    private fun emit(result: Result) {
        val text = result.text
        if (!text.isNullOrBlank() && isActive.get()) {
            onBarcodeDetected(text, result.barcodeFormat.name)
        }
    }
}
