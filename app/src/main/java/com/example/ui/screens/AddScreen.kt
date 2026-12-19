package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.logic.NutritionCalculator
import com.example.domain.model.AIChatMessage
import com.example.domain.model.ChatSender
import com.example.domain.model.FoodFilterMode
import com.example.domain.model.FoodProduct
import com.example.domain.model.MealType
import com.example.domain.model.ParsedFoodItem
import com.example.domain.util.GermanNumberUtil
import com.example.ui.components.GabelwurfCard
import com.example.ui.components.LocalReducedMotion
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.Tactile3DButtonStyle
import com.example.ui.modals.PortionQuickChips
import com.example.ui.state.AddSubTab
import com.example.ui.state.GabelwurfUiState
import com.example.ui.theme.CalorieWarning
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

@Composable
fun AddScreen(
    state: GabelwurfUiState,
    onSelectSubTab: (AddSubTab) -> Unit,
    onSelectMeal: (MealType) -> Unit,
    onLogProduct: (FoodProduct, Int, MealType) -> Unit,
    onToggleFavorite: (FoodProduct) -> Unit,
    onEditCustomProduct: (FoodProduct) -> Unit,
    onSearchOnline: (String) -> Unit,
    onClearOnlineResults: () -> Unit,
    onSendChatMessage: (String) -> Unit,
    onImportChatItem: (AIChatMessage, ParsedFoodItem, MealType) -> Unit,
    onGoToSettings: () -> Unit,
    onOpenBarcodeScanner: () -> Unit,
    onLookupBarcodeManual: (String, (FoodProduct?) -> Unit) -> Unit,
    onCreateNewWithBarcode: (String) -> Unit,
    onLogQuickAdd: (String, MealType, Int, Double, Double, Double, Double) -> Unit,
    onCreateCustomProduct: (FoodProduct, MealType?) -> Unit,
    onAnalyzeOcrImage: (ByteArray, String) -> Unit,
    onClearPendingOcr: () -> Unit,
    onClearPendingBarcode: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalReducedMotion.current

    Column(modifier = modifier.fillMaxSize()) {
        // Meal Target Selector
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MealType.entries.forEach { meal ->
                FilterChip(
                    selected = state.preferredMealForAdd == meal,
                    onClick = { onSelectMeal(meal) },
                    label = { Text(meal.labelDe) }
                )
            }
        }

        // Clean iOS-style Sub-Tab Pill Bar (never clips labels)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AddSubTab.entries.forEach { tab ->
                val selected = state.activeAddSubTab == tab
                Surface(
                    onClick = { onSelectSubTab(tab) },
                    shape = RoundedCornerShape(50),
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                    modifier = Modifier.testTag("add_subtab_${tab.name.lowercase()}")
                ) {
                    Text(
                        text = tab.labelDe,
                        style = MaterialTheme.typography.labelLarge,
                        color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp)
                    )
                }
            }
        }

        AnimatedContent(
            targetState = state.activeAddSubTab,
            transitionSpec = {
                if (reducedMotion) fadeIn(snap()) togetherWith fadeOut(snap())
                else fadeIn(tween(180)) togetherWith fadeOut(tween(120))
            },
            modifier = Modifier.weight(1f),
            label = "AddSubTabTransition"
        ) { subTab ->
            when (subTab) {
                AddSubTab.SEARCH -> SearchFoodSubTab(
                    state = state,
                    onLogProduct = onLogProduct,
                    onToggleFavorite = onToggleFavorite,
                    onEditCustomProduct = onEditCustomProduct,
                    onSearchOnline = onSearchOnline,
                    onClearOnlineResults = onClearOnlineResults
                )
                AddSubTab.CHAT -> AiChatSubTab(
                    state = state,
                    onSendMessage = onSendChatMessage,
                    onImportItem = onImportChatItem,
                    onGoToSettings = onGoToSettings
                )
                AddSubTab.SCANNER -> ScannerSubTab(
                    selectedMeal = state.preferredMealForAdd,
                    reducedMotion = reducedMotion,
                    onOpenCameraScanner = onOpenBarcodeScanner,
                    onLookupBarcodeManual = onLookupBarcodeManual,
                    onLogProduct = onLogProduct,
                    onCreateNewWithBarcode = onCreateNewWithBarcode
                )
                AddSubTab.QUICK_ADD -> QuickAddSubTab(
                    selectedMeal = state.preferredMealForAdd,
                    onLogQuickAdd = onLogQuickAdd
                )
                AddSubTab.CUSTOM -> CustomFoodSubTab(
                    state = state,
                    onCreateCustomProduct = onCreateCustomProduct,
                    onAnalyzeOcrImage = onAnalyzeOcrImage,
                    onClearPendingOcr = onClearPendingOcr,
                    onClearPendingBarcode = onClearPendingBarcode,
                    onGoToSettings = onGoToSettings,
                    onShowToast = onShowToast
                )
            }
        }
    }
}

@Composable
private fun SearchFoodSubTab(
    state: GabelwurfUiState,
    onLogProduct: (FoodProduct, Int, MealType) -> Unit,
    onToggleFavorite: (FoodProduct) -> Unit,
    onEditCustomProduct: (FoodProduct) -> Unit,
    onSearchOnline: (String) -> Unit,
    onClearOnlineResults: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(FoodFilterMode.ALLE) }
    var selectedProduct by remember { mutableStateOf<FoodProduct?>(null) }
    var gramsInput by remember { mutableStateOf("100") }
    val reducedMotion = LocalReducedMotion.current

    val localResults = remember(state.products, state.entries, query, filterMode) {
        NutritionCalculator.rankProducts(state.products, state.entries, query, filterMode)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                if (state.onlineSearchResults.isNotEmpty()) onClearOnlineResults()
            },
            label = { Text("Lebensmittel, Marke oder Barcode suchen") },
            leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
            trailingIcon = if (query.isNotEmpty()) {
                {
                    IconButton(onClick = {
                        query = ""
                        onClearOnlineResults()
                    }) {
                        Icon(Icons.Filled.Close, contentDescription = "Suche leeren")
                    }
                }
            } else null,
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("add_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FoodFilterMode.entries.forEach { mode ->
                FilterChip(
                    selected = filterMode == mode,
                    onClick = { filterMode = mode },
                    label = { Text(mode.labelDe) }
                )
            }
        }

        AnimatedVisibility(
            visible = selectedProduct != null,
            enter = if (reducedMotion) fadeIn(snap()) else (expandVertically(spring(stiffness = 380f)) + fadeIn()),
            exit = if (reducedMotion) fadeOut(snap()) else (shrinkVertically() + fadeOut())
        ) {
            selectedProduct?.let { product ->
                val parsedGrams = gramsInput.toIntOrNull()?.takeIf { it > 0 }
                val preview = NutritionCalculator.computeMacros(product, parsedGrams ?: 0)
                GabelwurfCard {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = product.name,
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        PortionQuickChips(
                            product = product,
                            selectedGrams = parsedGrams ?: -1,
                            onSelectGrams = { gramsInput = it.toString() }
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = gramsInput,
                                onValueChange = { gramsInput = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Menge (g)") },
                                isError = gramsInput.isNotEmpty() && parsedGrams == null,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${preview.kcal} kcal",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "P ${GermanNumberUtil.formatOneDecimal(preview.protein)}g · KH ${GermanNumberUtil.formatOneDecimal(preview.carbs)}g · F ${GermanNumberUtil.formatOneDecimal(preview.fat)}g",
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        if (parsedGrams == null) {
                            Text(
                                text = "Bitte eine Menge größer als 0 g eingeben.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Tactile3DButton(
                                onClick = {
                                    if (parsedGrams != null) {
                                        onLogProduct(product, parsedGrams, state.preferredMealForAdd)
                                        selectedProduct = null
                                    }
                                },
                                enabled = parsedGrams != null,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("search_confirm_log_button")
                            ) {
                                Text(
                                    "Zu ${state.preferredMealForAdd.labelDe}",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Tactile3DButton(
                                onClick = { selectedProduct = null },
                                style = Tactile3DButtonStyle.SECONDARY_DARK
                            ) {
                                Text("Abbrechen", maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }
        }

        if (query.trim().length >= 2) {
            Tactile3DButton(
                onClick = { onSearchOnline(query) },
                enabled = !state.isSearchingOnline,
                style = Tactile3DButtonStyle.SECONDARY_DARK,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("online_search_button")
            ) {
                if (state.isSearchingOnline) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.size(8.dp))
                Text(
                    "Online in Open Food Facts suchen",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (state.onlineSearchResults.isNotEmpty()) {
                item(key = "online_header") {
                    Text(
                        text = "Online-Treffer (Open Food Facts)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                items(state.onlineSearchResults, key = { "online_${it.id}" }) { product ->
                    FoodListRow(
                        product = product,
                        reducedMotion = reducedMotion,
                        onSelect = {
                            selectedProduct = product
                            gramsInput = product.defaultServingG.toString()
                        },
                        onToggleFavorite = { onToggleFavorite(product) },
                        onEdit = null
                    )
                }
            }

            item(key = "local_header") {
                Text(
                    text = "Lokale Datenbank (${localResults.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (localResults.isEmpty()) {
                item(key = "local_empty") {
                    GabelwurfCard {
                        Text(
                            text = when (filterMode) {
                                FoodFilterMode.FAVORITEN -> "Noch keine Favoriten markiert."
                                FoodFilterMode.ZULETZT -> "Noch keine kürzlich geloggten Lebensmittel."
                                FoodFilterMode.EIGENE -> "Noch keine eigenen Lebensmittel angelegt."
                                FoodFilterMode.ALLE -> "Keine Treffer in der lokalen Datenbank."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(localResults, key = { it.id }) { product ->
                    FoodListRow(
                        product = product,
                        reducedMotion = reducedMotion,
                        onSelect = {
                            selectedProduct = product
                            gramsInput = product.defaultServingG.toString()
                        },
                        onToggleFavorite = { onToggleFavorite(product) },
                        onEdit = if (product.isCustom) {
                            { onEditCustomProduct(product) }
                        } else null
                    )
                }
            }
        }
    }
}

@Composable
private fun FoodListRow(
    product: FoodProduct,
    reducedMotion: Boolean,
    onSelect: () -> Unit,
    onToggleFavorite: () -> Unit,
    onEdit: (() -> Unit)?
) {
    val starScale by animateFloatAsState(
        targetValue = if (product.isFavorite) 1.2f else 1.0f,
        animationSpec = if (reducedMotion) snap() else spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = 650f
        ),
        label = "FavStarScale"
    )

    GabelwurfCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onSelect)
                .padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = buildString {
                        if (!product.brand.isNullOrBlank()) append("${product.brand} · ")
                        append("${GermanNumberUtil.formatOneDecimal(product.kcalPer100g)} kcal/100g · P ${GermanNumberUtil.formatOneDecimal(product.proteinPer100g)}g")
                        if (!product.servingUnitLabel.isNullOrBlank()) append(" · ${product.servingUnitLabel}")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onEdit != null) {
                IconButton(onClick = onEdit) {
                    Icon(
                        imageVector = Icons.Filled.Edit,
                        contentDescription = "Eigenes Lebensmittel bearbeiten",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (product.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = "Favorit umschalten",
                    tint = if (product.isFavorite) CalorieWarning else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.graphicsLayer {
                        scaleX = starScale
                        scaleY = starScale
                    }
                )
            }
        }
    }
}

@Composable
fun AiChatSubTab(
    state: GabelwurfUiState,
    onSendMessage: (String) -> Unit,
    onImportItem: (AIChatMessage, ParsedFoodItem, MealType) -> Unit,
    onGoToSettings: () -> Unit
) {
    var inputText by remember { mutableStateOf("") }

    if (state.geminiApiKey.isNullOrBlank()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text("KI-Essens-Chat ist optional", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Für den datensparsamen Offline-Betrieb bleibt die KI deaktiviert, bis du deinen eigenen Gemini API-Key in den Einstellungen hinterlegst.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            Tactile3DButton(
                onClick = onGoToSettings,
                modifier = Modifier.testTag("chat_open_settings_button")
            ) {
                Text(
                    "API-Key in Einstellungen eintragen",
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
    ) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (state.chatMessages.isEmpty()) {
                item(key = "chat_hint") {
                    GabelwurfCard {
                        Text(
                            text = "Beschreibe einfach, was du gegessen hast – z. B. „Heute Morgen 2 gekochte Eier, eine Scheibe Vollkornbrot mit Avocado und ein Cappuccino“.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            items(state.chatMessages, key = { it.id }) { msg ->
                val isUser = ChatSender.fromId(msg.sender) == ChatSender.USER
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp
                    ) {
                        Text(
                            text = msg.text,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                    msg.parsedItems?.forEach { item ->
                        Spacer(Modifier.height(6.dp))
                        GabelwurfCard {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                    Text("${item.name} (${item.grams} g)", style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        "${item.kcal} kcal · P ${GermanNumberUtil.formatOneDecimal(item.protein)}g · KH ${GermanNumberUtil.formatOneDecimal(item.carbs)}g · F ${GermanNumberUtil.formatOneDecimal(item.fat)}g",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Tactile3DButton(
                                    onClick = { onImportItem(msg, item, state.preferredMealForAdd) },
                                    enabled = !item.isImported,
                                    style = Tactile3DButtonStyle.SECONDARY_DARK,
                                    lipDepth = 3.dp,
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp)
                                ) {
                                    if (item.isImported) {
                                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(4.dp))
                                        Text("Übernommen", maxLines = 1, softWrap = false)
                                    } else {
                                        Text("Übernehmen", maxLines = 1, softWrap = false)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Was hast du gegessen?") },
                modifier = Modifier
                    .weight(1f)
                    .testTag("ai_chat_input"),
                maxLines = 3
            )
            IconButton(
                onClick = {
                    val toSend = inputText
                    inputText = ""
                    onSendMessage(toSend)
                },
                enabled = !state.isChatLoading && inputText.isNotBlank(),
                modifier = Modifier.testTag("ai_chat_send_button")
            ) {
                if (state.isChatLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Nachricht senden")
                }
            }
        }
    }
}

@Composable
private fun ScannerSubTab(
    selectedMeal: MealType,
    reducedMotion: Boolean,
    onOpenCameraScanner: () -> Unit,
    onLookupBarcodeManual: (String, (FoodProduct?) -> Unit) -> Unit,
    onLogProduct: (FoodProduct, Int, MealType) -> Unit,
    onCreateNewWithBarcode: (String) -> Unit
) {
    var manualBarcode by remember { mutableStateOf("") }
    var lookupLoading by remember { mutableStateOf(false) }
    var foundProduct by remember { mutableStateOf<FoodProduct?>(null) }
    var searchedNotFound by remember { mutableStateOf(false) }
    var grams by remember { mutableStateOf("100") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .then(if (reducedMotion) Modifier else Modifier.animateContentSize())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GabelwurfCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Kamera-Barcode-Scanner", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "Scanne EAN-13, EAN-8 oder UPC-Codes offline in deiner lokalen Datenbank oder schlage sie optional online nach.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Tactile3DButton(
                    onClick = onOpenCameraScanner,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("open_camera_scanner_button")
                ) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Kamera-Scanner öffnen", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }

        GabelwurfCard {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Manuelle Barcode-Suche", style = MaterialTheme.typography.titleMedium)
                OutlinedTextField(
                    value = manualBarcode,
                    onValueChange = { manualBarcode = it.filter { c -> c.isDigit() } },
                    label = { Text("EAN / Barcode-Nummer") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Tactile3DButton(
                    onClick = {
                        if (manualBarcode.isNotBlank()) {
                            lookupLoading = true
                            searchedNotFound = false
                            onLookupBarcodeManual(manualBarcode) { product ->
                                lookupLoading = false
                                foundProduct = product
                                searchedNotFound = product == null
                                if (product != null) grams = product.defaultServingG.toString()
                            }
                        }
                    },
                    enabled = manualBarcode.length >= 6 && !lookupLoading,
                    style = Tactile3DButtonStyle.SECONDARY_DARK,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (lookupLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    } else {
                        Text("Barcode suchen", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        foundProduct?.let { product ->
            val parsedGrams = grams.toIntOrNull()?.takeIf { it > 0 }
            GabelwurfCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(product.name, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${GermanNumberUtil.formatOneDecimal(product.kcalPer100g)} kcal/100g",
                        style = MaterialTheme.typography.bodySmall
                    )
                    PortionQuickChips(
                        product = product,
                        selectedGrams = parsedGrams ?: -1,
                        onSelectGrams = { grams = it.toString() }
                    )
                    OutlinedTextField(
                        value = grams,
                        onValueChange = { grams = it.filter { ch -> ch.isDigit() } },
                        label = { Text("Menge (g)") },
                        isError = grams.isNotEmpty() && parsedGrams == null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Tactile3DButton(
                        onClick = {
                            if (parsedGrams != null) {
                                onLogProduct(product, parsedGrams, selectedMeal)
                                foundProduct = null
                            }
                        },
                        enabled = parsedGrams != null,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Zu ${selectedMeal.labelDe} hinzufügen",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        if (searchedNotFound) {
            GabelwurfCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Produkt nicht gefunden", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Barcode $manualBarcode ist noch nicht gespeichert.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Tactile3DButton(
                        onClick = { onCreateNewWithBarcode(manualBarcode) },
                        style = Tactile3DButtonStyle.SECONDARY_DARK,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Als eigenes Lebensmittel anlegen",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickAddSubTab(
    selectedMeal: MealType,
    onLogQuickAdd: (String, MealType, Int, Double, Double, Double, Double) -> Unit
) {
    var label by remember { mutableStateOf("") }
    var kcalText by remember { mutableStateOf("") }
    var proteinText by remember { mutableStateOf("") }
    var carbsText by remember { mutableStateOf("") }
    var fatText by remember { mutableStateOf("") }
    var fiberText by remember { mutableStateOf("") }

    val kcalVal = kcalText.toIntOrNull()?.takeIf { it >= 0 }
    val pVal = GermanNumberUtil.parseDecimal(proteinText) ?: 0.0
    val cVal = GermanNumberUtil.parseDecimal(carbsText) ?: 0.0
    val fVal = GermanNumberUtil.parseDecimal(fatText) ?: 0.0
    val fiVal = GermanNumberUtil.parseDecimal(fiberText) ?: 0.0

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Schnell-Eintrag (${selectedMeal.labelDe})", style = MaterialTheme.typography.titleLarge)
        }
        item {
            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Bezeichnung (z. B. Kantine Salat)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_add_label_input")
            )
        }
        item {
            OutlinedTextField(
                value = kcalText,
                onValueChange = { kcalText = it.filter { ch -> ch.isDigit() } },
                label = { Text("Kalorien (kcal) *") },
                isError = kcalText.isNotEmpty() && kcalVal == null,
                supportingText = if (kcalText.isEmpty()) {
                    { Text("Pflichtfeld – z. B. 450") }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_add_kcal_input")
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = proteinText,
                    onValueChange = { proteinText = it },
                    label = { Text("Protein (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = carbsText,
                    onValueChange = { carbsText = it },
                    label = { Text("Kohlenh. (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = fatText,
                    onValueChange = { fatText = it },
                    label = { Text("Fett (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = fiberText,
                    onValueChange = { fiberText = it },
                    label = { Text("Ballastst. (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (kcalVal != null) {
            item {
                GabelwurfCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "Vorschau: ${label.trim().ifBlank { "Schnell-Eintrag" }}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "$kcalVal kcal · P ${GermanNumberUtil.formatOneDecimal(pVal)}g · KH ${GermanNumberUtil.formatOneDecimal(cVal)}g · F ${GermanNumberUtil.formatOneDecimal(fVal)}g · Ballastst. ${GermanNumberUtil.formatOneDecimal(fiVal)}g",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        item {
            Tactile3DButton(
                onClick = {
                    if (kcalVal != null) {
                        onLogQuickAdd(label, selectedMeal, kcalVal, pVal, cVal, fVal, fiVal)
                        label = ""
                        kcalText = ""
                        proteinText = ""
                        carbsText = ""
                        fatText = ""
                        fiberText = ""
                    }
                },
                enabled = kcalVal != null,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("quick_add_save_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.size(6.dp))
                Text("Schnell-Eintrag speichern", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

@Composable
private fun CustomFoodSubTab(
    state: GabelwurfUiState,
    onCreateCustomProduct: (FoodProduct, MealType?) -> Unit,
    onAnalyzeOcrImage: (ByteArray, String) -> Unit,
    onClearPendingOcr: () -> Unit,
    onClearPendingBarcode: () -> Unit,
    onGoToSettings: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var name by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var barcode by remember { mutableStateOf("") }
    var kcal by remember { mutableStateOf("") }
    var protein by remember { mutableStateOf("") }
    var carbs by remember { mutableStateOf("") }
    var fat by remember { mutableStateOf("") }
    var fiber by remember { mutableStateOf("") }
    var defaultServing by remember { mutableStateOf("100") }
    var servingUnit by remember { mutableStateOf("") }

    LaunchedEffect(state.pendingScannedBarcode) {
        state.pendingScannedBarcode?.let { code ->
            barcode = code
            onClearPendingBarcode()
        }
    }

    LaunchedEffect(state.pendingOcrResult) {
        state.pendingOcrResult?.let { ocr ->
            if (!ocr.name.isNullOrBlank()) name = ocr.name
            kcal = GermanNumberUtil.formatOneDecimal(ocr.kcalPer100g)
            protein = GermanNumberUtil.formatOneDecimal(ocr.proteinPer100g)
            carbs = GermanNumberUtil.formatOneDecimal(ocr.carbsPer100g)
            fat = GermanNumberUtil.formatOneDecimal(ocr.fatPer100g)
            fiber = GermanNumberUtil.formatOneDecimal(ocr.fiberPer100g)
            defaultServing = ocr.defaultServingG.toString()
            onClearPendingOcr()
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                val maxBytes = 8 * 1024 * 1024
                val outcome = withContext(Dispatchers.IO) {
                    runCatching {
                        val mime = context.contentResolver.getType(uri) ?: "image/jpeg"
                        val stream = context.contentResolver.openInputStream(uri)
                            ?: return@runCatching null to "read_error"
                        stream.use { input ->
                            val buffer = java.io.ByteArrayOutputStream()
                            val chunk = ByteArray(16 * 1024)
                            var total = 0
                            while (true) {
                                val read = input.read(chunk)
                                if (read <= 0) break
                                total += read
                                if (total > maxBytes) {
                                    return@runCatching null to "too_large"
                                }
                                buffer.write(chunk, 0, read)
                            }
                            (buffer.toByteArray() to mime) to null
                        }
                    }.getOrElse { null to "read_error" }
                }
                when (outcome.second) {
                    "too_large" -> onShowToast(context.getString(R.string.ocr_file_too_large))
                    "read_error" -> onShowToast(context.getString(R.string.ocr_file_read_error))
                    else -> {
                        val payload = outcome.first
                        if (payload != null && payload.first.isNotEmpty()) {
                            onAnalyzeOcrImage(payload.first, payload.second)
                        } else {
                            onShowToast(context.getString(R.string.ocr_file_read_error))
                        }
                    }
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Eigenes Lebensmittel (pro 100 g)", style = MaterialTheme.typography.titleLarge)
        }

        item {
            GabelwurfCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.CameraAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        Text("Nährwert-OCR (Optional)", style = MaterialTheme.typography.titleSmall)
                    }
                    if (state.geminiApiKey.isNullOrBlank()) {
                        Text(
                            "Mit einem eigenen Gemini API-Key kannst du ein Nährwert-Etikett per Foto automatisch auslesen lassen.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Tactile3DButton(
                            onClick = onGoToSettings,
                            style = Tactile3DButtonStyle.SECONDARY_DARK,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "Key in Einstellungen eintragen",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Tactile3DButton(
                            onClick = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            enabled = !state.isOcrLoading,
                            style = Tactile3DButtonStyle.SECONDARY_DARK,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (state.isOcrLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else {
                                Icon(Icons.Filled.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.size(8.dp))
                            Text(
                                "Etikett-Foto auslesen",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name *") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("custom_food_name_input")
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("Marke") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = barcode,
                    onValueChange = { barcode = it.filter { c -> c.isDigit() } },
                    label = { Text("Barcode") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = kcal,
                    onValueChange = { kcal = it },
                    label = { Text("kcal / 100g *") },
                    isError = kcal.isNotEmpty() && GermanNumberUtil.parseDecimal(kcal)?.let { it >= 0.0 } != true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_food_kcal_input")
                )
                OutlinedTextField(
                    value = defaultServing,
                    onValueChange = { defaultServing = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Portion (g)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            OutlinedTextField(
                value = servingUnit,
                onValueChange = { servingUnit = it },
                label = { Text("Einheit (z. B. Scheibe, Becher, EL)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = protein,
                    onValueChange = { protein = it },
                    label = { Text("Protein / 100g") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = carbs,
                    onValueChange = { carbs = it },
                    label = { Text("Kohlenh. / 100g") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = fat,
                    onValueChange = { fat = it },
                    label = { Text("Fett / 100g") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = fiber,
                    onValueChange = { fiber = it },
                    label = { Text("Ballastst. / 100g") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            val kcalVal = GermanNumberUtil.parseDecimal(kcal)
            val isValid = name.isNotBlank() && kcalVal != null && kcalVal >= 0.0
            if (!isValid && (name.isNotBlank() || kcal.isNotBlank())) {
                Text(
                    text = "Bitte einen Namen und gültige Kalorien (≥ 0) pro 100 g angeben.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(bottom = 6.dp)
                )
            }
            fun buildProduct() = FoodProduct(
                id = UUID.randomUUID().toString(),
                name = name.trim(),
                brand = brand.trim().takeIf { it.isNotBlank() },
                barcode = barcode.trim().takeIf { it.isNotBlank() },
                kcalPer100g = (kcalVal ?: 0.0).coerceAtLeast(0.0),
                proteinPer100g = (GermanNumberUtil.parseDecimal(protein) ?: 0.0).coerceAtLeast(0.0),
                carbsPer100g = (GermanNumberUtil.parseDecimal(carbs) ?: 0.0).coerceAtLeast(0.0),
                fatPer100g = (GermanNumberUtil.parseDecimal(fat) ?: 0.0).coerceAtLeast(0.0),
                fiberPer100g = (GermanNumberUtil.parseDecimal(fiber) ?: 0.0).coerceAtLeast(0.0),
                defaultServingG = defaultServing.toIntOrNull()?.coerceAtLeast(1) ?: 100,
                servingUnitLabel = servingUnit.trim().takeIf { it.isNotBlank() },
                isCustom = true,
                isFavorite = false
            )
            fun clearForm() {
                name = ""; brand = ""; barcode = ""; kcal = ""; protein = ""; carbs = ""; fat = ""; fiber = ""; defaultServing = "100"; servingUnit = ""
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Tactile3DButton(
                    onClick = {
                        onCreateCustomProduct(buildProduct(), null)
                        clearForm()
                    },
                    enabled = isValid,
                    style = Tactile3DButtonStyle.SECONDARY_DARK,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Nur speichern", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Tactile3DButton(
                    onClick = {
                        onCreateCustomProduct(buildProduct(), state.preferredMealForAdd)
                        clearForm()
                    },
                    enabled = isValid,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_food_save_log_button")
                ) {
                    Text("Speichern & loggen", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}
