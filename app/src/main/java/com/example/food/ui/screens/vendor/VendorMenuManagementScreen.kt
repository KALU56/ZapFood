package com.example.food.ui.screens.vendor

import com.example.food.ui.theme.AppSpacing
import com.example.food.ui.theme.AppTextSizes
import com.example.food.ui.theme.AppColors
import com.example.food.ui.theme.AppShapes
import com.example.food.ui.theme.AppResponsiveDimensions
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.food.core.util.MealImageEncoder
import com.example.food.core.util.Resource
import com.example.food.data.model.Meal
import com.example.food.data.model.MealFilters
import com.example.food.ui.components.MealImage
import com.example.food.ui.components.TopNavBar
import com.example.food.ui.viewmodel.MealViewModel
import com.example.food.ui.viewmodel.UserViewModel
import com.example.food.data.model.MealTime
import com.example.food.data.model.CuisineType
import com.example.food.data.model.EthiopianFoodCategory
import com.example.food.data.model.OilLevel
import com.example.food.data.model.SpiceLevel
import com.example.food.data.model.ProteinLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.food.ui.theme.AppResponsive

@Composable
fun VendorMenuManagementScreen(
    userViewModel: UserViewModel,
    mealViewModel: MealViewModel,
    onNavigateBack: () -> Unit
) {
    val user by userViewModel.user.collectAsState()
    val mealsState by mealViewModel.mealsState.collectAsState()
    
    var showAddDialog by remember { mutableStateOf(false) }
    var mealToEdit by remember { mutableStateOf<Meal?>(null) }
    var mealToDelete by remember { mutableStateOf<Meal?>(null) }
    
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    
    LaunchedEffect(user) {
        user?.let {
            mealViewModel.updateFilters(MealFilters(vendorId = it.userId))
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = AppColors.Background,
        topBar = {
            TopNavBar(
                title = "Menu Management",
                onBackClick = onNavigateBack
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddDialog = true },
                containerColor = AppColors.Primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Meal")
            }
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentAlignment = Alignment.TopCenter
        ) {
            val horizontalPadding = if (maxWidth < 360.dp) 12.dp else 16.dp
            when (val state = mealsState) {
                is Resource.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = AppColors.Primary)
                    }
                }
                is Resource.Error -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(text = state.message ?: "Error loading meals", color = AppColors.Error)
                    }
                }
                is Resource.Success -> {
                    val meals = state.data ?: emptyList()
                    if (meals.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(text = "You haven't added any meals yet", color = AppColors.TextMuted)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .widthIn(max = 720.dp)
                                .fillMaxWidth()
                                .fillMaxHeight(),
                            contentPadding = PaddingValues(
                                start = horizontalPadding,
                                top = AppSpacing.medium,
                                end = horizontalPadding,
                                bottom = 96.dp
                            ),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.medium)
                        ) {
                            items(meals) { meal ->
                                VendorMealItem(
                                    meal = meal,
                                    onToggleAvailability = { isAvailable, onComplete ->
                                        mealViewModel.updateMeal(meal.copy(isAvailable = isAvailable)) { result ->
                                            if (result is Resource.Error) {
                                                scope.launch {
                                                    snackbarHostState.showSnackbar(result.message ?: "Failed to update availability")
                                                }
                                                onComplete(false)
                                            } else if (result is Resource.Success) {
                                                onComplete(true)
                                            }
                                        }
                                    },
                                    onEdit = { mealToEdit = meal },
                                    onDelete = { mealToDelete = meal }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || mealToEdit != null) {
        MealFormDialog(
            initialMeal = mealToEdit,
            onDismiss = { 
                showAddDialog = false
                mealToEdit = null
            },
            onConfirm = { name, price, imageData, imageUrl, category, foodType, dietType, fasting, vegan, spice, protein, mealTime, tags, ingredients, mealRegion ->
                user?.let { vendor ->
                    if (mealToEdit != null) {
                        val updatedMeal = mealToEdit!!.copy(
                            name = name,
                            price = price,
                            imageData = imageData,
                            imageUrl = imageUrl,
                            category = category.name,
                            foodType = foodType,
                            dietType = dietType,
                            fastingFriendly = fasting,
                            veganFriendly = vegan,
                            spiceLevel = spice,
                            proteinLevel = protein,
                            mealTime = listOf(mealTime),
                            tags = tags.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                            ingredients = ingredients,
                            mealRegion = mealRegion
                        )
                        mealViewModel.updateMeal(updatedMeal) { result ->
                            if (result is Resource.Success) {
                                mealToEdit = null
                                scope.launch { snackbarHostState.showSnackbar("Meal updated successfully!") }
                            } else if (result is Resource.Error) {
                                scope.launch { snackbarHostState.showSnackbar(result.message ?: "Failed to update meal") }
                            }
                        }
                    } else {
                        val newMeal = Meal(
                            name = name,
                            price = price,
                            category = category.name,
                            vendorId = vendor.userId,
                            businessName = "", // Will be set by UseCase
                            imageData = imageData,
                            imageUrl = imageUrl,
                            foodType = foodType,
                            dietType = dietType,
                            fastingFriendly = fasting,
                            veganFriendly = vegan,
                            spiceLevel = spice,
                            proteinLevel = protein,
                            mealTime = listOf(mealTime),
                            tags = tags.split(",").map { it.trim() }.filter { it.isNotEmpty() },
                            ingredients = ingredients,
                            mealRegion = mealRegion
                        )
                        mealViewModel.createMeal(vendor, newMeal) { result ->
                            if (result is Resource.Success) {
                                showAddDialog = false
                                scope.launch { snackbarHostState.showSnackbar("Meal added successfully!") }
                            } else if (result is Resource.Error) {
                                scope.launch { snackbarHostState.showSnackbar(result.message ?: "Failed to add meal") }
                            }
                        }
                    }
                }
            }
        )
    }

    if (mealToDelete != null) {
        AlertDialog(
            onDismissRequest = { mealToDelete = null },
            containerColor = AppColors.BackgroundSecondary,
            title = { Text("Confirm Delete", color = AppColors.TextPrimary) },
            text = { Text("Are you sure you want to delete '${mealToDelete!!.name}'? This action cannot be undone.", color = AppColors.TextSecondary) },
            confirmButton = {
                TextButton(onClick = {
                    val id = mealToDelete!!.id
                    mealToDelete = null
                    mealViewModel.deleteMeal(id) { result ->
                        if (result is Resource.Success) {
                            scope.launch { snackbarHostState.showSnackbar("Meal deleted successfully") }
                        } else if (result is Resource.Error) {
                            scope.launch { snackbarHostState.showSnackbar(result.message ?: "Failed to delete meal") }
                        }
                    }
                }) {
                    Text("Delete", color = AppColors.Error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { mealToDelete = null }) {
                    Text("Cancel", color = AppColors.TextMuted)
                }
            }
        )
    }
}

@Composable
fun MealFormDialog(
    initialMeal: Meal?,
    onDismiss: () -> Unit,
    onConfirm: (String, Double, String, String, EthiopianFoodCategory, com.example.food.data.model.FoodType, com.example.food.data.model.DietType, Boolean, Boolean, SpiceLevel, ProteinLevel, MealTime, String, List<String>, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(initialMeal?.name ?: "") }
    var price by remember { mutableStateOf(initialMeal?.price?.toString() ?: "") }
    var imageData by remember { mutableStateOf(initialMeal?.imageData ?: "") }
    var imageUrl by remember { mutableStateOf(initialMeal?.imageUrl ?: "") }
    var isEncodingImage by remember { mutableStateOf(false) }
    var imageError by remember { mutableStateOf<String?>(null) }

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null) {
            isEncodingImage = true
            imageError = null
            scope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        MealImageEncoder.encodeFromUri(context.contentResolver, uri)
                    }
                }
                result.onSuccess { encoded ->
                    imageData = encoded
                }.onFailure { err ->
                    imageError = err.localizedMessage ?: "Failed to process image"
                }
                isEncodingImage = false
            }
        }
    }
    
    var category by remember { 
        mutableStateOf(
            try { 
                EthiopianFoodCategory.valueOf(initialMeal?.category ?: "GENERAL") 
            } catch (e: Exception) { EthiopianFoodCategory.GENERAL }
        ) 
    }
    
    var foodType by remember { mutableStateOf(initialMeal?.foodType ?: com.example.food.data.model.FoodType.NON_FASTING) }
    var dietType by remember { mutableStateOf(initialMeal?.dietType ?: com.example.food.data.model.DietType.MEAT) }
    var fastingFriendly by remember { mutableStateOf(initialMeal?.fastingFriendly ?: false) }
    var veganFriendly by remember { mutableStateOf(initialMeal?.veganFriendly ?: false) }
    var spiceLevel by remember { mutableStateOf(initialMeal?.spiceLevel ?: SpiceLevel.MEDIUM) }
    var proteinLevel by remember { mutableStateOf(initialMeal?.proteinLevel ?: ProteinLevel.MEDIUM) }
    var mealTime by remember { mutableStateOf(initialMeal?.mealTime?.firstOrNull() ?: MealTime.LUNCH) }
    var tags by remember { mutableStateOf(initialMeal?.tags?.joinToString(", ") ?: "") }
    var ingredients by remember { mutableStateOf<List<String>>(initialMeal?.ingredients ?: emptyList()) }
    var mealRegion by remember { mutableStateOf(initialMeal?.mealRegion ?: "Ethiopia") }
    
    var spiceExpanded by remember { mutableStateOf(false) }
    var proteinExpanded by remember { mutableStateOf(false) }
    var timeExpanded by remember { mutableStateOf(false) }
    var categoryExpanded by remember { mutableStateOf(false) }
    var foodTypeExpanded by remember { mutableStateOf(false) }
    var dietTypeExpanded by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initialMeal == null) "Add New Meal" else "Edit Meal", color = AppColors.TextPrimary) },
        containerColor = AppColors.BackgroundSecondary,
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(AppSpacing.small)) {
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { 
                            name = it 
                        },
                        label = { Text("Meal Name") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = AppColors.TextMuted,
                            focusedBorderColor = AppColors.Primary
                        )
                    )
                    OutlinedTextField(
                        value = price,
                        onValueChange = { price = it },
                        label = { Text("Price (in ETB)") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = AppColors.TextMuted,
                            focusedBorderColor = AppColors.Primary
                        )
                    )
                    Spacer(modifier = Modifier.height(AppSpacing.mediumSmall))
                    Text("Meal Photo", color = AppColors.TextSecondary, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(AppSpacing.small))
                    MealImage(
                        imageData = imageData,
                        imageUrl = imageUrl,
                        contentDescription = name.ifBlank { "Meal photo preview" },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(AppShapes.small)
                    )
                    Spacer(modifier = Modifier.height(AppSpacing.small))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.small)
                    ) {
                        OutlinedButton(
                            onClick = { imagePickerLauncher.launch("image/*") },
                            enabled = !isEncodingImage,
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(AppSpacing.small))
                            Text(
                                text = when {
                                    isEncodingImage -> "Processing..."
                                    imageData.isNotBlank() -> "Change Photo"
                                    else -> "Pick Photo"
                                },
                                color = AppColors.TextPrimary
                            )
                        }
                        if (imageData.isNotBlank()) {
                            OutlinedButton(
                                onClick = { imageData = "" },
                                enabled = !isEncodingImage
                            ) {
                                Text("Remove", color = AppColors.TextSecondary)
                            }
                        }
                    }
                    imageError?.let { err ->
                        Spacer(modifier = Modifier.height(AppSpacing.xSmall))
                        Text(err, color = AppColors.Error, fontSize = AppTextSizes.caption)
                    }
                    Spacer(modifier = Modifier.height(AppSpacing.small))
                    OutlinedTextField(
                        value = imageUrl,
                        onValueChange = { imageUrl = it },
                        label = { Text("Image URL (Optional)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = AppColors.TextMuted,
                            focusedBorderColor = AppColors.Primary
                        )
                    )
                    Spacer(modifier = Modifier.height(AppSpacing.small))
                    Text("Category", color = AppColors.TextSecondary, fontWeight = FontWeight.Bold)
                    Box {
                        OutlinedButton(onClick = { categoryExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(category.name, color = AppColors.TextPrimary)
                        }
                        DropdownMenu(expanded = categoryExpanded, onDismissRequest = { categoryExpanded = false }) {
                            EthiopianFoodCategory.values().forEach { cat ->
                                DropdownMenuItem(
                                    text = { Text(cat.name) },
                                    onClick = { category = cat; categoryExpanded = false }
                                )
                            }
                        }
                    }
                    
                    Spacer(modifier = Modifier.height(AppSpacing.medium))
                    Text("Classification", color = AppColors.TextSecondary, fontWeight = FontWeight.Bold)
                    
                    Box {
                        OutlinedButton(onClick = { foodTypeExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(foodType.name, color = AppColors.TextPrimary)
                        }
                        DropdownMenu(expanded = foodTypeExpanded, onDismissRequest = { foodTypeExpanded = false }) {
                            com.example.food.data.model.FoodType.values().forEach { type ->
                                DropdownMenuItem(
                                    text = { Text(type.name) },
                                    onClick = { foodType = type; foodTypeExpanded = false }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(AppSpacing.small))
                    Box {
                        OutlinedButton(onClick = { dietTypeExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(dietType.name, color = AppColors.TextPrimary)
                        }
                        DropdownMenu(expanded = dietTypeExpanded, onDismissRequest = { dietTypeExpanded = false }) {
                            com.example.food.data.model.DietType.values().forEach { type ->
                                DropdownMenuItem(
                                    text = { Text(type.name) },
                                    onClick = { dietType = type; dietTypeExpanded = false }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(AppSpacing.medium))
                    Text("Dietary Info", color = AppColors.TextSecondary, fontWeight = FontWeight.Bold)
                    
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = fastingFriendly, onCheckedChange = { fastingFriendly = it })
                        Text("Fasting Friendly", color = AppColors.TextPrimary)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = veganFriendly, onCheckedChange = { veganFriendly = it })
                        Text("Vegan", color = AppColors.TextPrimary)
                    }

                    Spacer(modifier = Modifier.height(AppSpacing.small))
                    Text("Spice Level", color = AppColors.TextSecondary, fontWeight = FontWeight.Bold)
                    Box {
                        OutlinedButton(onClick = { spiceExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(spiceLevel.name, color = AppColors.TextPrimary)
                        }
                        DropdownMenu(expanded = spiceExpanded, onDismissRequest = { spiceExpanded = false }) {
                            SpiceLevel.values().forEach { level ->
                                DropdownMenuItem(
                                    text = { Text(level.name) },
                                    onClick = { spiceLevel = level; spiceExpanded = false }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(AppSpacing.small))
                    Text("Protein Level", color = AppColors.TextSecondary, fontWeight = FontWeight.Bold)
                    Box {
                        OutlinedButton(onClick = { proteinExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(proteinLevel.name, color = AppColors.TextPrimary)
                        }
                        DropdownMenu(expanded = proteinExpanded, onDismissRequest = { proteinExpanded = false }) {
                            ProteinLevel.values().forEach { level ->
                                DropdownMenuItem(
                                    text = { Text(level.name) },
                                    onClick = { proteinLevel = level; proteinExpanded = false }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(AppSpacing.small))
                    Text("Meal Time", color = AppColors.TextSecondary, fontWeight = FontWeight.Bold)
                    Box {
                        OutlinedButton(onClick = { timeExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                            Text(mealTime.name, color = AppColors.TextPrimary)
                        }
                        DropdownMenu(expanded = timeExpanded, onDismissRequest = { timeExpanded = false }) {
                            MealTime.values().forEach { time ->
                                DropdownMenuItem(
                                    text = { Text(time.name) },
                                    onClick = { mealTime = time; timeExpanded = false }
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(AppSpacing.small))
                    OutlinedTextField(
                        value = tags,
                        onValueChange = { tags = it },
                        label = { Text("Tags (comma separated)") },
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedBorderColor = AppColors.TextMuted,
                            focusedBorderColor = AppColors.Primary
                        )
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isEncodingImage,
                onClick = {
                    val priceVal = price.toDoubleOrNull() ?: 0.0
                    onConfirm(
                        name,
                        priceVal,
                        imageData,
                        imageUrl.trim(),
                        category,
                        foodType,
                        dietType,
                        fastingFriendly,
                        veganFriendly,
                        spiceLevel,
                        proteinLevel,
                        mealTime,
                        tags,
                        ingredients,
                        mealRegion
                    )
                }
            ) {
                Text(if (initialMeal == null) "Add" else "Save", color = AppColors.Primary)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = AppColors.TextMuted)
            }
        }
    )
}

@Composable
fun VendorMealItem(
    meal: Meal,
    onToggleAvailability: (Boolean, (Boolean) -> Unit) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val responsive = AppResponsive.dimensions()
    var availability by remember(meal.id) { mutableStateOf(meal.isAvailable) }
    var availabilitySaving by remember(meal.id) { mutableStateOf(false) }
    LaunchedEffect(meal.isAvailable) {
        if (!availabilitySaving) availability = meal.isAvailable
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = AppColors.BackgroundSecondary,
        shape = AppShapes.large,
        border = androidx.compose.foundation.BorderStroke(1.dp, AppColors.TextPrimary.copy(alpha = 0.06f))
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth()
        ) {
            val cardPadding = if (maxWidth < 360.dp) 8.dp else 12.dp
            val compact = maxWidth - cardPadding * 2 < 340.dp
            val imageSize = if (compact) 48.dp else responsive.mealImageSize.coerceAtMost(64.dp)
            val priceText = "ETB ${"%,.0f".format(meal.price)}"
            val availabilityLabel = if (availability) "IN STOCK" else "OUT OF STOCK"

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(cardPadding)
            ) {
                if (compact) {
                    Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xSmall)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            MealImage(
                                imageData = meal.imageData,
                                imageUrl = meal.imageUrl,
                                contentDescription = meal.name,
                                modifier = Modifier
                                    .size(imageSize)
                                    .clip(AppShapes.medium)
                            )
                            Spacer(Modifier.width(AppSpacing.xSmall))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = meal.name,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.TextPrimary,
                                    fontSize = AppTextSizes.small,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = meal.category,
                                    fontSize = AppTextSizes.caption,
                                    color = AppColors.Primary,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = priceText,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.TextPrimary,
                                    fontSize = AppTextSizes.small,
                                    maxLines = 1
                                )
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AvailabilityLabel(
                                label = availabilityLabel,
                                available = availability,
                                modifier = Modifier.weight(1f)
                            )
                            MealAvailabilityActions(
                                availability = availability,
                                saving = availabilitySaving,
                                responsive = responsive,
                                onToggleAvailability = onToggleAvailability,
                                onAvailabilityChanged = { availability = it },
                                onSavingChanged = { availabilitySaving = it },
                                currentAvailability = meal.isAvailable,
                                onEdit = onEdit,
                                onDelete = onDelete
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MealImage(
                            imageData = meal.imageData,
                            imageUrl = meal.imageUrl,
                            contentDescription = meal.name,
                            modifier = Modifier
                                .size(imageSize)
                                .clip(AppShapes.medium)
                        )
                        Spacer(Modifier.width(AppSpacing.xSmall))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = meal.name,
                                fontWeight = FontWeight.Bold,
                                color = AppColors.TextPrimary,
                                fontSize = AppTextSizes.body,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = meal.category,
                                fontSize = AppTextSizes.caption,
                                color = AppColors.Primary,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = priceText,
                                    fontWeight = FontWeight.Bold,
                                    color = AppColors.TextPrimary,
                                    fontSize = AppTextSizes.small,
                                    maxLines = 1
                                )
                                AvailabilityLabel(
                                    label = availabilityLabel,
                                    available = availability
                                )
                            }
                        }
                        Spacer(Modifier.width(AppSpacing.xSmall))
                        MealAvailabilityActions(
                            availability = availability,
                            saving = availabilitySaving,
                            responsive = responsive,
                            onToggleAvailability = onToggleAvailability,
                            onAvailabilityChanged = { availability = it },
                            onSavingChanged = { availabilitySaving = it },
                            currentAvailability = meal.isAvailable,
                            onEdit = onEdit,
                            onDelete = onDelete
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AvailabilityLabel(label: String, available: Boolean, modifier: Modifier = Modifier) {
    Text(
        text = label,
        modifier = modifier,
        color = if (available) AppColors.Success else AppColors.Error,
        fontSize = AppTextSizes.micro,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.5.sp,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun MealAvailabilityActions(
    availability: Boolean,
    saving: Boolean,
    responsive: AppResponsiveDimensions,
    onToggleAvailability: (Boolean, (Boolean) -> Unit) -> Unit,
    onAvailabilityChanged: (Boolean) -> Unit,
    onSavingChanged: (Boolean) -> Unit,
    currentAvailability: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Switch(
            checked = availability,
            enabled = !saving,
            onCheckedChange = { isAvailable ->
                onAvailabilityChanged(isAvailable)
                onSavingChanged(true)
                onToggleAvailability(isAvailable) { confirmed ->
                    onSavingChanged(false)
                    if (!confirmed) onAvailabilityChanged(currentAvailability)
                }
            },
            colors = SwitchDefaults.colors(
                checkedThumbColor = AppColors.Success,
                checkedTrackColor = AppColors.Success.copy(alpha = 0.5f),
                uncheckedThumbColor = AppColors.TextMuted,
                uncheckedTrackColor = AppColors.ElevatedSurface
            )
        )
        IconButton(onClick = onEdit, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Edit Meal",
                tint = AppColors.Secondary.copy(alpha = 0.8f),
                modifier = Modifier.size(responsive.smallIcon)
            )
        }
        IconButton(onClick = onDelete, modifier = Modifier.size(48.dp)) {
            Icon(
                imageVector = Icons.Default.Delete,
                contentDescription = "Delete Meal",
                tint = AppColors.Error.copy(alpha = 0.8f),
                modifier = Modifier.size(responsive.smallIcon)
            )
        }
    }
}
