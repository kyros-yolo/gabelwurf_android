package com.example.ui.modals

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Surface
import com.example.domain.logic.NutritionCalculator
import com.example.domain.model.ActivityCategory
import com.example.domain.model.ActivityEntry
import com.example.domain.model.BodyMeasurement
import com.example.domain.model.DailyGoals
import com.example.domain.model.DiaryEntry
import com.example.domain.model.FoodFilterMode
import com.example.domain.model.FoodProduct
import com.example.domain.model.MealType
import com.example.domain.model.SharedMealBundle
import com.example.domain.util.DateUtil
import com.example.domain.util.GermanNumberUtil
import com.example.ui.components.ClearFocusOnScrollEffect
import com.example.ui.components.GabelwurfCard
import com.example.ui.components.Tactile3DButton
import com.example.ui.components.Tactile3DButtonStyle
import com.example.ui.theme.CalorieWarning

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FoodSelectModal(
    initialMeal: MealType,
    products: List<FoodProduct>,
    recentUsage: Map<String, Long>,
    onlineResults: List<FoodProduct>,
    isSearchingOnline: Boolean,
    onSearchOnline: (String) -> Unit,
    onClearOnlineResults: () -> Unit,
    onDismiss: () -> Unit,
    onToggleFavorite: (FoodProduct) -> Unit,
    onEditCustomProduct: (FoodProduct) -> Unit,
    onOpenScanner: (MealType) -> Unit,
    onSaveEntry: (FoodProduct, Int, MealType) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusManager = LocalFocusManager.current
    val listState = rememberLazyListState()
    var searchQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf(FoodFilterMode.ALLE) }
    var selectedProduct by remember { mutableStateOf<FoodProduct?>(null) }
    var gramsText by remember { mutableStateOf("100") }
    var meal by remember { mutableStateOf(initialMeal) }
    var mealDropdownExpanded by remember { mutableStateOf(false) }

    ClearFocusOnScrollEffect(listState)

    val ranked = remember(products, recentUsage, searchQuery, filterMode) {
        NutritionCalculator.rankProducts(products, recentUsage, searchQuery, filterMode)
    }

    ModalBottomSheet(
        onDismissRequest = {
            onClearOnlineResults()
            onDismiss()
        },
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Lebensmittel auswählen", style = MaterialTheme.typography.titleLarge)
                IconButton(onClick = {
                    onClearOnlineResults()
                    onDismiss()
                    onOpenScanner(meal)
                }) {
                    Icon(Icons.Filled.QrCodeScanner, contentDescription = "Barcode scannen")
                }
            }

            if (selectedProduct == null) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        if (onlineResults.isNotEmpty()) onClearOnlineResults()
                    },
                    label = { Text("Suchen (Name, Marke, Barcode)") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = if (searchQuery.isNotEmpty()) {
                        {
                            IconButton(onClick = {
                                searchQuery = ""
                                onClearOnlineResults()
                            }) {
                                Icon(Icons.Filled.Close, contentDescription = "Suche leeren")
                            }
                        }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
                    modifier = Modifier.fillMaxWidth()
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

                if (searchQuery.trim().length >= 2) {
                    Tactile3DButton(
                        onClick = { onSearchOnline(searchQuery) },
                        enabled = !isSearchingOnline,
                        style = Tactile3DButtonStyle.SECONDARY_DARK,
                        lipDepth = 3.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isSearchingOnline) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        Spacer(Modifier.size(8.dp))
                        Text("Online suchen (Open Food Facts)", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    if (onlineResults.isNotEmpty()) {
                        item(key = "modal_online_header", contentType = "modal_online_header") {
                            Text(
                                text = "Online-Treffer",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(vertical = 4.dp)
                            )
                        }
                        items(onlineResults, key = { "modal_off_${it.id}" }, contentType = { "modal_food_row" }) { product ->
                            ModalFoodRow(
                                product = product,
                                onSelect = {
                                    selectedProduct = product
                                    gramsText = product.defaultServingG.toString()
                                },
                                onToggleFavorite = null,
                                onEdit = null
                            )
                        }
                    }

                    if (ranked.isEmpty() && onlineResults.isEmpty()) {
                        item(key = "modal_empty", contentType = "modal_empty") {
                            Text(
                                text = "Keine passenden Lebensmittel gefunden.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 20.dp)
                            )
                        }
                    } else {
                        items(ranked, key = { it.id }, contentType = { "modal_food_row" }) { product ->
                            ModalFoodRow(
                                product = product,
                                onSelect = {
                                    selectedProduct = product
                                    gramsText = product.defaultServingG.toString()
                                },
                                onToggleFavorite = { onToggleFavorite(product) },
                                onEdit = if (product.isCustom) {
                                    { onEditCustomProduct(product) }
                                } else null
                            )
                        }
                    }
                }
            } else {
                val product = selectedProduct!!
                val grams = gramsText.toIntOrNull()?.takeIf { it > 0 } ?: 0
                val isValidGrams = grams > 0
                val previewGrams = if (isValidGrams) grams else product.defaultServingG
                val macros = remember(product, previewGrams) {
                    NutritionCalculator.computeMacros(product, previewGrams)
                }

                GabelwurfCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(product.name, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${macros.kcal} kcal · P ${GermanNumberUtil.formatOneDecimal(macros.protein)}g · KH ${GermanNumberUtil.formatOneDecimal(macros.carbs)}g · F ${GermanNumberUtil.formatOneDecimal(macros.fat)}g",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                // Quick portion chips using everyday unit labels if available
                PortionQuickChips(
                    product = product,
                    selectedGrams = grams,
                    onSelectGrams = { gramsText = it.toString() }
                )

                GramsStepperField(
                    gramsText = gramsText,
                    onGramsTextChange = { gramsText = it },
                    stepGrams = if (product.defaultServingG <= 25) 5 else 10,
                    isError = !isValidGrams,
                    supportingText = if (!isValidGrams) "Bitte mindestens 1 g eingeben." else null
                )

                ExposedDropdownMenuBox(
                    expanded = mealDropdownExpanded,
                    onExpandedChange = { mealDropdownExpanded = !mealDropdownExpanded }
                ) {
                    OutlinedTextField(
                        value = meal.labelDe,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Mahlzeit") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = mealDropdownExpanded) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(
                        expanded = mealDropdownExpanded,
                        onDismissRequest = { mealDropdownExpanded = false }
                    ) {
                        MealType.entries.forEach { option ->
                            DropdownMenuItem(
                                text = { Text(option.labelDe) },
                                onClick = {
                                    meal = option
                                    mealDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Tactile3DButton(
                        onClick = { selectedProduct = null },
                        style = Tactile3DButtonStyle.SECONDARY_DARK,
                        modifier = Modifier.weight(1f)
                    ) { Text("Zurück", maxLines = 1) }
                    Tactile3DButton(
                        onClick = {
                            if (isValidGrams) {
                                onSaveEntry(product, grams, meal)
                                onClearOnlineResults()
                                onDismiss()
                            }
                        },
                        enabled = isValidGrams,
                        modifier = Modifier.weight(1f)
                    ) { Text("Speichern", maxLines = 1) }
                }
            }
        }
    }
}

@Composable
private fun ModalFoodRow(
    product: FoodProduct,
    onSelect: () -> Unit,
    onToggleFavorite: (() -> Unit)?,
    onEdit: (() -> Unit)?
) {
    val subtitle = remember(product.brand, product.kcalPer100g, product.servingUnitLabel, product.defaultServingG) {
        buildString {
            if (!product.brand.isNullOrBlank()) append("${product.brand} · ")
            append("${GermanNumberUtil.formatOneDecimal(product.kcalPer100g)} kcal/100g")
            if (!product.servingUnitLabel.isNullOrBlank()) {
                append(" · 1 ${product.servingUnitLabel} = ${product.defaultServingG} g")
            }
        }
    }
    val dividerColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val stroke = 0.5.dp.toPx()
                val y = size.height - stroke / 2f
                drawLine(
                    color = dividerColor,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = stroke
                )
            }
            .clickable(onClick = onSelect)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                product.name,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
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
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        if (onToggleFavorite != null) {
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (product.isFavorite) Icons.Filled.Star else Icons.Outlined.StarOutline,
                    contentDescription = "Favorit",
                    tint = if (product.isFavorite) CalorieWarning else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun PortionQuickChips(
    product: FoodProduct,
    selectedGrams: Int,
    onSelectGrams: (Int) -> Unit
) {
    val serving = product.defaultServingG.coerceAtLeast(1)
    val unit = product.servingUnitLabel?.takeIf { it.isNotBlank() }
    val options = remember(serving, unit) {
        buildList {
            if (unit != null) {
                add("1 $unit ($serving g)" to serving)
                add("2 $unit (${serving * 2} g)" to serving * 2)
                if (serving >= 20) {
                    add("½ $unit (${serving / 2} g)" to serving / 2)
                }
            } else {
                add("Portion ($serving g)" to serving)
            }
            if (serving != 100) add("100 g" to 100)
            if (serving != 150 && serving * 2 != 150) add("150 g" to 150)
        }.distinctBy { it.second }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { (label, grams) ->
            FilterChip(
                selected = selectedGrams == grams,
                onClick = { onSelectGrams(grams) },
                label = { Text(label, maxLines = 1) }
            )
        }
    }
}

@Composable
fun GramsStepperField(
    gramsText: String,
    onGramsTextChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    stepGrams: Int = 10,
    isError: Boolean = false,
    supportingText: String? = null
) {
    val haptic = LocalHapticFeedback.current
    val focusManager = LocalFocusManager.current
    val currentVal = gramsText.toIntOrNull() ?: 0

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = {
                    val next = (currentVal - stepGrams).coerceAtLeast(1)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onGramsTextChange(next.toString())
                },
                enabled = currentVal > 1,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("grams_stepper_minus")
            ) {
                Icon(
                    imageVector = Icons.Filled.Remove,
                    contentDescription = "Menge verringern",
                    tint = if (currentVal > 1) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                    modifier = Modifier.padding(12.dp)
                )
            }

            OutlinedTextField(
                value = gramsText,
                onValueChange = { onGramsTextChange(it.filter { ch -> ch.isDigit() }) },
                suffix = {
                    Text(
                        text = "Gramm",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                isError = isError,
                textStyle = MaterialTheme.typography.titleLarge.copy(
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold
                ),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )

            Surface(
                onClick = {
                    val next = (currentVal + stepGrams).coerceAtMost(9999)
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onGramsTextChange(next.toString())
                },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                modifier = Modifier
                    .size(48.dp)
                    .testTag("grams_stepper_plus")
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = "Menge erhöhen",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }
        if (!supportingText.isNullOrBlank()) {
            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodySmall,
                color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 58.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditEntryModal(
    entry: DiaryEntry,
    linkedProduct: FoodProduct?,
    onDismiss: () -> Unit,
    onSave: (Int, MealType, String?, Int?, Double?, Double?, Double?, Double?) -> Unit,
    onDuplicateToday: () -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var gramsText by remember { mutableStateOf(entry.grams.toString()) }
    var quickNameText by remember { mutableStateOf(entry.name) }
    var quickKcalText by remember { mutableStateOf(entry.kcal.toString()) }
    var quickProteinText by remember { mutableStateOf(GermanNumberUtil.formatOneDecimal(entry.protein)) }
    var quickCarbsText by remember { mutableStateOf(GermanNumberUtil.formatOneDecimal(entry.carbs)) }
    var quickFatText by remember { mutableStateOf(GermanNumberUtil.formatOneDecimal(entry.fat)) }
    var quickFiberText by remember { mutableStateOf(GermanNumberUtil.formatOneDecimal(entry.fiber)) }
    var meal by remember { mutableStateOf(MealType.fromId(entry.meal)) }
    var dropdownExpanded by remember { mutableStateOf(false) }

    val parsedGrams = gramsText.toIntOrNull()?.takeIf { it > 0 }
    val parsedQuickKcal = quickKcalText.toIntOrNull()?.takeIf { it >= 0 }
    val isValid = if (entry.isQuickAdd) {
        quickNameText.isNotBlank() && parsedQuickKcal != null
    } else {
        parsedGrams != null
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
            Text(
                text = if (entry.isQuickAdd) "Schnell-Eintrag bearbeiten" else entry.name,
                style = MaterialTheme.typography.titleLarge
            )

            if (entry.isQuickAdd) {
                OutlinedTextField(
                    value = quickNameText,
                    onValueChange = { quickNameText = it },
                    label = { Text("Bezeichnung *") },
                    isError = quickNameText.isBlank(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = quickKcalText,
                    onValueChange = { quickKcalText = it.filter { c -> c.isDigit() } },
                    label = { Text("Kalorien (kcal) *") },
                    isError = parsedQuickKcal == null,
                    supportingText = if (parsedQuickKcal == null) {
                        { Text("Bitte gültige Kalorienzahl eingeben.") }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = quickProteinText,
                        onValueChange = { quickProteinText = it },
                        label = { Text("Protein (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = quickCarbsText,
                        onValueChange = { quickCarbsText = it },
                        label = { Text("Kohlenh. (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = quickFatText,
                        onValueChange = { quickFatText = it },
                        label = { Text("Fett (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = quickFiberText,
                        onValueChange = { quickFiberText = it },
                        label = { Text("Ballastst. (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            } else {
                val preview = remember(entry, linkedProduct, parsedGrams, meal) {
                    NutritionCalculator.recalculateEntry(
                        original = entry,
                        linkedProduct = linkedProduct,
                        newGrams = parsedGrams ?: entry.grams,
                        newMeal = meal
                    )
                }
                GabelwurfCard {
                    Text(
                        text = "${preview.kcal} kcal · P ${GermanNumberUtil.formatOneDecimal(preview.protein)}g · KH ${GermanNumberUtil.formatOneDecimal(preview.carbs)}g · F ${GermanNumberUtil.formatOneDecimal(preview.fat)}g",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                if (linkedProduct != null) {
                    PortionQuickChips(
                        product = linkedProduct,
                        selectedGrams = parsedGrams ?: 0,
                        onSelectGrams = { gramsText = it.toString() }
                    )
                }
                GramsStepperField(
                    gramsText = gramsText,
                    onGramsTextChange = { gramsText = it },
                    stepGrams = if ((linkedProduct?.defaultServingG ?: 100) <= 25) 5 else 10,
                    isError = parsedGrams == null,
                    supportingText = if (parsedGrams == null) "Bitte mindestens 1 g eingeben." else null
                )
            }

            ExposedDropdownMenuBox(
                expanded = dropdownExpanded,
                onExpandedChange = { dropdownExpanded = !dropdownExpanded }
            ) {
                OutlinedTextField(
                    value = meal.labelDe,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Mahlzeit") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = dropdownExpanded,
                    onDismissRequest = { dropdownExpanded = false }
                ) {
                    MealType.entries.forEach { option ->
                        DropdownMenuItem(
                            text = { Text(option.labelDe) },
                            onClick = {
                                meal = option
                                dropdownExpanded = false
                            }
                        )
                    }
                }
            }

            Tactile3DButton(
                onClick = {
                    if (!isValid) return@Tactile3DButton
                    if (entry.isQuickAdd) {
                        onSave(
                            entry.grams,
                            meal,
                            quickNameText,
                            parsedQuickKcal,
                            GermanNumberUtil.parseDecimal(quickProteinText) ?: 0.0,
                            GermanNumberUtil.parseDecimal(quickCarbsText) ?: 0.0,
                            GermanNumberUtil.parseDecimal(quickFatText) ?: 0.0,
                            GermanNumberUtil.parseDecimal(quickFiberText) ?: 0.0
                        )
                    } else {
                        onSave(parsedGrams!!, meal, null, null, null, null, null, null)
                    }
                    onDismiss()
                },
                enabled = isValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("edit_entry_save_button")
            ) {
                Text("Änderungen speichern", maxLines = 1, overflow = TextOverflow.Ellipsis)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Tactile3DButton(
                    onClick = {
                        onDuplicateToday()
                        onDismiss()
                    },
                    style = Tactile3DButtonStyle.SECONDARY_DARK,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Nach heute", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Tactile3DButton(
                    onClick = {
                        onDelete()
                        onDismiss()
                    },
                    style = Tactile3DButtonStyle.DESTRUCTIVE_DARK,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Löschen", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

@Composable
fun EditCustomProductDialog(
    product: FoodProduct,
    onDismiss: () -> Unit,
    onSave: (FoodProduct) -> Unit,
    onDelete: (FoodProduct) -> Unit
) {
    var name by remember { mutableStateOf(product.name) }
    var brand by remember { mutableStateOf(product.brand.orEmpty()) }
    var barcode by remember { mutableStateOf(product.barcode.orEmpty()) }
    var kcal by remember { mutableStateOf(GermanNumberUtil.formatOneDecimal(product.kcalPer100g)) }
    var protein by remember { mutableStateOf(GermanNumberUtil.formatOneDecimal(product.proteinPer100g)) }
    var carbs by remember { mutableStateOf(GermanNumberUtil.formatOneDecimal(product.carbsPer100g)) }
    var fat by remember { mutableStateOf(GermanNumberUtil.formatOneDecimal(product.fatPer100g)) }
    var fiber by remember { mutableStateOf(GermanNumberUtil.formatOneDecimal(product.fiberPer100g)) }
    var servingG by remember { mutableStateOf(product.defaultServingG.toString()) }
    var servingUnit by remember { mutableStateOf(product.servingUnitLabel.orEmpty()) }
    var confirmDelete by remember { mutableStateOf(false) }

    val kcalVal = GermanNumberUtil.parseDecimal(kcal)
    val isValid = name.isNotBlank() && kcalVal != null && kcalVal >= 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Eigenes Lebensmittel") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name *") },
                    isError = name.isBlank(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = kcal,
                        onValueChange = { kcal = it },
                        label = { Text("kcal/100g *") },
                        isError = kcalVal == null || kcalVal < 0.0,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = servingG,
                        onValueChange = { servingG = it.filter { c -> c.isDigit() } },
                        label = { Text("Portion (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = servingUnit,
                    onValueChange = { servingUnit = it },
                    label = { Text("Einheit (z. B. Scheibe, Becher, EL)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = protein,
                        onValueChange = { protein = it },
                        label = { Text("Protein") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = carbs,
                        onValueChange = { carbs = it },
                        label = { Text("KH") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fat,
                        onValueChange = { fat = it },
                        label = { Text("Fett") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fiber,
                        onValueChange = { fiber = it },
                        label = { Text("Ballastst.") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(4.dp))
                Tactile3DButton(
                    onClick = { confirmDelete = true },
                    style = Tactile3DButtonStyle.DESTRUCTIVE_DARK,
                    lipDepth = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(6.dp))
                    Text("Produkt löschen", maxLines = 1)
                }
            }
        },
        confirmButton = {
            Tactile3DButton(
                onClick = {
                    if (isValid) {
                        onSave(
                            product.copy(
                                name = name.trim(),
                                brand = brand.trim().takeIf { it.isNotBlank() },
                                barcode = barcode.trim().takeIf { it.isNotBlank() },
                                kcalPer100g = kcalVal!!.coerceAtLeast(0.0),
                                proteinPer100g = (GermanNumberUtil.parseDecimal(protein) ?: 0.0).coerceAtLeast(0.0),
                                carbsPer100g = (GermanNumberUtil.parseDecimal(carbs) ?: 0.0).coerceAtLeast(0.0),
                                fatPer100g = (GermanNumberUtil.parseDecimal(fat) ?: 0.0).coerceAtLeast(0.0),
                                fiberPer100g = (GermanNumberUtil.parseDecimal(fiber) ?: 0.0).coerceAtLeast(0.0),
                                defaultServingG = servingG.toIntOrNull()?.coerceAtLeast(1) ?: 100,
                                servingUnitLabel = servingUnit.trim().takeIf { it.isNotBlank() }
                            )
                        )
                        onDismiss()
                    }
                },
                enabled = isValid
            ) { Text("Speichern") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Abbrechen") }
        }
    )

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Produkt löschen?") },
            text = { Text("„${product.name}“ wird aus der Lebensmittel-Datenbank entfernt. Bereits geloggte Tagebucheinträge bleiben erhalten.") },
            confirmButton = {
                Tactile3DButton(
                    onClick = {
                        confirmDelete = false
                        onDelete(product)
                        onDismiss()
                    },
                    style = Tactile3DButtonStyle.DESTRUCTIVE_DARK
                ) { Text("Löschen") }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) { Text("Abbrechen") }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AddActivityDialog(
    targetDateKey: String,
    existing: ActivityEntry? = null,
    onDismiss: () -> Unit,
    onSave: (String, ActivityCategory, Int, Int) -> Unit
) {
    var name by remember { mutableStateOf(existing?.name.orEmpty()) }
    var category by remember {
        mutableStateOf(existing?.let { ActivityCategory.fromId(it.category) } ?: ActivityCategory.KRAFTTRAINING)
    }
    var durationText by remember { mutableStateOf(existing?.durationMin?.toString() ?: "45") }
    var kcalText by remember { mutableStateOf(existing?.kcalBurned?.toString() ?: "280") }

    val durationVal = durationText.toIntOrNull()?.takeIf { it in 1..1440 }
    val kcalVal = kcalText.toIntOrNull()?.takeIf { it in 0..15000 }
    val isValid = durationVal != null && kcalVal != null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(if (existing == null) "Aktivität hinzufügen" else "Aktivität bearbeiten")
                Text(
                    text = DateUtil.formatDisplayLabelDe(existing?.dateKey ?: targetDateKey),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name (z. B. Laufen 5 km)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    ActivityCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.labelDe) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter { c -> c.isDigit() } },
                        label = { Text("Dauer (Min.) *") },
                        isError = durationVal == null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = kcalText,
                        onValueChange = { kcalText = it.filter { c -> c.isDigit() } },
                        label = { Text("kcal *") },
                        isError = kcalVal == null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (!isValid) {
                    Text(
                        text = "Bitte eine Dauer (1–1440 Min.) und gültige Kalorien angeben.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        },
        confirmButton = {
            Tactile3DButton(
                onClick = {
                    if (isValid) {
                        onSave(name, category, durationVal!!, kcalVal!!)
                        onDismiss()
                    }
                },
                enabled = isValid
            ) { Text("Speichern") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Abbrechen") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddBodyMeasurementDialog(
    initialHeightCm: Double?,
    existing: BodyMeasurement? = null,
    onDismiss: () -> Unit,
    onSave: (String, Double, Double?, String?) -> Unit
) {
    var dateKey by remember { mutableStateOf(existing?.dateKey ?: DateUtil.todayKey()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var weightText by remember {
        mutableStateOf(existing?.weightKg?.let { GermanNumberUtil.formatOneDecimal(it) }.orEmpty())
    }
    var heightText by remember {
        mutableStateOf((existing?.heightCm ?: initialHeightCm)?.let { GermanNumberUtil.formatOneDecimal(it) }.orEmpty())
    }
    var note by remember { mutableStateOf(existing?.note.orEmpty()) }

    val weight = GermanNumberUtil.parseDecimal(weightText)
    val isWeightValid = weight != null && weight in 20.0..400.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) "Körperdaten eintragen" else "Körperdaten bearbeiten") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Tactile3DButton(
                    onClick = { showDatePicker = true },
                    style = Tactile3DButtonStyle.SECONDARY_DARK,
                    lipDepth = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(
                        "${DateUtil.formatDisplayLabelDe(dateKey)} (${DateUtil.formatShortDe(dateKey)})",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text("Körpergewicht (kg) *") },
                    isError = weightText.isNotEmpty() && !isWeightValid,
                    supportingText = if (weightText.isNotEmpty() && !isWeightValid) {
                        { Text("Bitte einen Wert zwischen 20 und 400 kg eingeben.") }
                    } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = heightText,
                    onValueChange = { heightText = it },
                    label = { Text("Körpergröße (cm)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Notiz (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Tactile3DButton(
                onClick = {
                    if (isWeightValid) {
                        onSave(dateKey, weight!!, GermanNumberUtil.parseDecimal(heightText), note)
                        onDismiss()
                    }
                },
                enabled = isWeightValid
            ) { Text("Speichern") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Abbrechen") }
        }
    )

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = DateUtil.dateKeyToEpochMillis(dateKey)
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    pickerState.selectedDateMillis?.let { millis ->
                        dateKey = DateUtil.epochMillisToDateKey(millis)
                    }
                    showDatePicker = false
                }) { Text("Auswählen") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Abbrechen") }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EditGoalsDialog(
    currentGoals: DailyGoals,
    onDismiss: () -> Unit,
    onSave: (DailyGoals) -> Unit
) {
    var kcalText by remember { mutableStateOf(currentGoals.kcalTarget.toString()) }
    var proteinText by remember { mutableStateOf(currentGoals.proteinTarget.toString()) }
    var carbText by remember { mutableStateOf(currentGoals.carbTarget.toString()) }
    var fatText by remember { mutableStateOf(currentGoals.fatTarget.toString()) }
    var fiberText by remember { mutableStateOf(currentGoals.fiberTarget.toString()) }
    var heightText by remember {
        mutableStateOf(currentGoals.heightCm?.let { GermanNumberUtil.formatOneDecimal(it) }.orEmpty())
    }
    var targetWeightText by remember {
        mutableStateOf(currentGoals.targetWeightKg?.let { GermanNumberUtil.formatOneDecimal(it) }.orEmpty())
    }
    var ageText by remember { mutableStateOf((currentGoals.ageYears ?: 30).toString()) }
    var activityFactor by remember { mutableStateOf(currentGoals.activityLevel ?: 1.35) }
    var bmrOffset by remember { mutableStateOf(currentGoals.bmrSexOffset ?: -78.0) }

    val activityOptions = listOf(
        1.2 to "Wenig (1,2)",
        1.35 to "Leicht (1,35)",
        1.55 to "Mittel (1,55)",
        1.75 to "Hoch (1,75)"
    )
    val bmrProfileOptions = listOf(
        -78.0 to "Neutral",
        5.0 to "Typ M",
        -161.0 to "Typ W"
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Richtwerte & Bedarf") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = kcalText,
                        onValueChange = { kcalText = it.filter { c -> c.isDigit() } },
                        label = { Text("Energie (kcal)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = proteinText,
                        onValueChange = { proteinText = it.filter { c -> c.isDigit() } },
                        label = { Text("Protein (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = carbText,
                        onValueChange = { carbText = it.filter { c -> c.isDigit() } },
                        label = { Text("KH (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fatText,
                        onValueChange = { fatText = it.filter { c -> c.isDigit() } },
                        label = { Text("Fett (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = fiberText,
                        onValueChange = { fiberText = it.filter { c -> c.isDigit() } },
                        label = { Text("Ballastst. (g)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = ageText,
                        onValueChange = { ageText = it.filter { c -> c.isDigit() } },
                        label = { Text("Alter (J.)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = heightText,
                        onValueChange = { heightText = it },
                        label = { Text("Größe (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = targetWeightText,
                        onValueChange = { targetWeightText = it },
                        label = { Text("Richtgewicht") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Text("Aktivitätsfaktor (TDEE-Basis)", style = MaterialTheme.typography.labelMedium)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    activityOptions.forEach { (factor, label) ->
                        FilterChip(
                            selected = kotlin.math.abs(activityFactor - factor) < 0.02,
                            onClick = { activityFactor = factor },
                            label = { Text(label) }
                        )
                    }
                }
                Text("Grundumsatz-Profil (Mifflin-St Jeor)", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    bmrProfileOptions.forEach { (offset, label) ->
                        FilterChip(
                            selected = kotlin.math.abs(bmrOffset - offset) < 1.0,
                            onClick = { bmrOffset = offset },
                            label = { Text(label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            Tactile3DButton(
                onClick = {
                    onSave(
                        DailyGoals(
                            kcalTarget = (kcalText.toIntOrNull() ?: currentGoals.kcalTarget).coerceIn(500, 12_000),
                            proteinTarget = (proteinText.toIntOrNull() ?: currentGoals.proteinTarget).coerceIn(10, 600),
                            carbTarget = (carbText.toIntOrNull() ?: currentGoals.carbTarget).coerceIn(0, 1500),
                            fatTarget = (fatText.toIntOrNull() ?: currentGoals.fatTarget).coerceIn(10, 500),
                            fiberTarget = (fiberText.toIntOrNull() ?: currentGoals.fiberTarget).coerceIn(5, 200),
                            heightCm = GermanNumberUtil.parseDecimal(heightText)?.coerceIn(80.0, 250.0),
                            targetWeightKg = GermanNumberUtil.parseDecimal(targetWeightText)?.coerceIn(25.0, 350.0),
                            ageYears = (ageText.toIntOrNull() ?: currentGoals.ageYears ?: 30).coerceIn(14, 100),
                            activityLevel = activityFactor,
                            bmrSexOffset = bmrOffset
                        )
                    )
                    onDismiss()
                }
            ) { Text("Speichern") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Abbrechen") }
        }
    )
}

@Composable
fun SharedMealImportDialog(
    bundle: SharedMealBundle,
    onDismiss: () -> Unit,
    onConfirmImport: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Geteilte Mahlzeit importieren") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "${bundle.title} von ${bundle.authorName}",
                    style = MaterialTheme.typography.titleSmall
                )
                Text(
                    text = "Gesamt: ${bundle.totalKcal} kcal (${MealType.fromId(bundle.meal).labelDe})",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(4.dp))
                bundle.items.take(8).forEach { item ->
                    Text(
                        text = "• ${item.name} (${item.grams} g, ${item.kcal} kcal)",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                if (bundle.items.size > 8) {
                    Text(
                        text = "… und ${bundle.items.size - 8} weitere",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            Tactile3DButton(onClick = onConfirmImport) {
                Text("Für heute importieren")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Abbrechen") }
        }
    )
}
