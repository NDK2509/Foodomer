package com.example.foodomer.ui.viewmodels

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.foodomer.database.entities.Category
import com.example.foodomer.database.entities.Food
import com.example.foodomer.database.entities.MealType
import com.example.foodomer.database.repositories.CategoryRepository
import com.example.foodomer.database.repositories.FoodRepository
import com.example.foodomer.utils.capitalize
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FoodState(
    val name: String = "",
    val price: String = "",
    val categoryId: Int? = null,
    val description: String = "",
    val restaurantName: String = "",
    val address: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val mealTypes: Set<MealType> = emptySet(),
    val existingImgUri: String = "",
    val editingFoodId: Int? = null,
    val isLoadingFood: Boolean = false,
    val isSaving: Boolean = false,
    val nameError: String? = null,
    val priceError: String? = null,
    val categoryError: String? = null,
    val descriptionError: String? = null,
    val imageError: String? = null
) {
    val isEditMode: Boolean get() = editingFoodId != null
    val hasCoordinates: Boolean
        get() = latitude != null && longitude != null &&
            latitude.isFinite() && longitude.isFinite() &&
            latitude in -90.0..90.0 && longitude in -180.0..180.0
}

sealed interface CategoriesLoadState {
    data object Loading : CategoriesLoadState
    data class Loaded(val categories: List<Category>) : CategoriesLoadState
}

sealed interface CreateFoodEvent {
    data class Saved(val foodName: String, val isEdit: Boolean) : CreateFoodEvent
    data class Error(val message: String) : CreateFoodEvent
}

class CreateFoodViewModel(
    private val foodRepository: FoodRepository,
    categoryRepository: CategoryRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(FoodState())
    val uiState: StateFlow<FoodState> = _uiState.asStateFlow()

    private val _imgUri = MutableStateFlow<Uri?>(null)
    val imgUri: StateFlow<Uri?> = _imgUri.asStateFlow()

    private val _events = Channel<CreateFoodEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    val categoriesState: StateFlow<CategoriesLoadState> = categoryRepository.getAll()
        .map { CategoriesLoadState.Loaded(it) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = CategoriesLoadState.Loading
        )

    private var loadedFoodId: Int? = null
    private var editingFoodTemplate: Food? = null

    fun loadFood(foodId: Int) {
        if (loadedFoodId == foodId) return
        loadedFoodId = foodId
        _uiState.update { it.copy(isLoadingFood = true) }

        viewModelScope.launch {
            val food = foodRepository.getById(foodId).firstOrNull()
            if (food != null) {
                editingFoodTemplate = food
                _uiState.update {
                    it.copy(
                        name = food.name,
                        price = food.price.toString(),
                        categoryId = food.categoryId,
                        description = food.description,
                        restaurantName = food.restaurantName,
                        address = food.address,
                        latitude = food.latitude,
                        longitude = food.longitude,
                        mealTypes = food.mealTypes,
                        existingImgUri = food.img,
                        editingFoodId = food.id,
                        isLoadingFood = false
                    )
                }
            } else {
                _uiState.update { it.copy(isLoadingFood = false) }
                _events.send(CreateFoodEvent.Error("Food item could not be found."))
            }
        }
    }

    fun setName(name: String) {
        _uiState.update { it.copy(name = name, nameError = null) }
    }

    fun setPrice(price: String) {
        _uiState.update { it.copy(price = price, priceError = null) }
    }

    fun setCategoryId(categoryId: Int) {
        _uiState.update { it.copy(categoryId = categoryId, categoryError = null) }
    }

    fun setDescription(description: String) {
        _uiState.update { it.copy(description = description, descriptionError = null) }
    }

    fun setRestaurantName(restaurantName: String) {
        _uiState.update { it.copy(restaurantName = restaurantName) }
    }

    fun setAddress(address: String) {
        _uiState.update { it.copy(address = address) }
    }

    fun setCoordinates(latitude: Double?, longitude: Double?) {
        val valid = latitude != null && longitude != null &&
            latitude.isFinite() && longitude.isFinite() &&
            latitude in -90.0..90.0 && longitude in -180.0..180.0
        _uiState.update {
            if (valid) {
                it.copy(latitude = latitude, longitude = longitude)
            } else {
                it.copy(latitude = null, longitude = null)
            }
        }
    }

    fun clearCoordinates() {
        _uiState.update { it.copy(latitude = null, longitude = null) }
    }

    fun toggleMealType(mealType: MealType) {
        _uiState.update { state ->
            val updated = if (mealType in state.mealTypes) {
                state.mealTypes - mealType
            } else {
                state.mealTypes + mealType
            }
            state.copy(mealTypes = updated)
        }
    }

    fun setImgUri(uri: Uri?) {
        _imgUri.value = uri
        if (uri != null) {
            _uiState.update { it.copy(imageError = null) }
        }
    }

    fun setExistingImgUri(uriString: String) {
        _uiState.update { it.copy(existingImgUri = uriString, imageError = null) }
    }

    fun saveFood(saveImage: suspend (Uri) -> String?) {
        val current = _uiState.value
        if (current.isSaving) return

        val trimmedName = current.name.trim()
        val sanitizedPrice = current.price.replace(" ", "").replace(",", "").replace(".", "")
        val trimmedDescription = current.description.trim()
        val trimmedRestaurant = current.restaurantName.trim()
        val trimmedAddress = current.address.trim()
        val pickedUri = _imgUri.value

        val parsedPrice = sanitizedPrice.toIntOrNull()
        val nameError = if (trimmedName.isEmpty()) "Food name is required" else null
        val priceError = when {
            sanitizedPrice.isEmpty() -> "Price is required"
            parsedPrice == null || parsedPrice < 0 -> "Enter a valid non-negative price (< 2 billion)"
            else -> null
        }
        val categoryError = if (current.categoryId == null) "Please select a category" else null
        val descriptionError = if (trimmedDescription.isEmpty()) "Description is required" else null
        val imageError = if (pickedUri == null && current.existingImgUri.isBlank()) {
            "Please choose a food image"
        } else null

        if (nameError != null ||
            priceError != null ||
            categoryError != null ||
            descriptionError != null ||
            imageError != null
        ) {
            _uiState.update {
                it.copy(
                    nameError = nameError,
                    priceError = priceError,
                    categoryError = categoryError,
                    descriptionError = descriptionError,
                    imageError = imageError
                )
            }
            val toastMessage = priceError ?: categoryError ?: imageError ?: "Please fill all required fields!"
            viewModelScope.launch {
                _events.send(CreateFoodEvent.Error(toastMessage))
            }
            return
        }

        val formattedName = trimmedName.capitalize()
        val categoryId = current.categoryId!!
        val validPrice = parsedPrice!!
        val lat = if (current.hasCoordinates) current.latitude else null
        val lng = if (current.hasCoordinates) current.longitude else null

        _uiState.update {
            it.copy(
                name = formattedName,
                price = sanitizedPrice,
                description = trimmedDescription,
                restaurantName = trimmedRestaurant,
                address = trimmedAddress,
                isSaving = true
            )
        }

        viewModelScope.launch {
            try {
                val resolvedImageUri = if (pickedUri != null) {
                    saveImage(pickedUri) ?: run {
                        _uiState.update { it.copy(isSaving = false, imageError = "Could not process image") }
                        _events.send(CreateFoodEvent.Error("Could not process the selected image."))
                        return@launch
                    }
                } else {
                    current.existingImgUri
                }

                val existing = editingFoodTemplate
                if (existing != null && current.editingFoodId != null) {
                    foodRepository.update(
                        existing.copy(
                            name = formattedName,
                            categoryId = categoryId,
                            price = validPrice,
                            description = trimmedDescription,
                            img = resolvedImageUri,
                            restaurantName = trimmedRestaurant,
                            address = trimmedAddress,
                            latitude = lat,
                            longitude = lng,
                            mealTypes = current.mealTypes,
                            updatedAt = System.currentTimeMillis()
                        )
                    )
                    _uiState.update { it.copy(isSaving = false) }
                    _events.send(CreateFoodEvent.Saved(formattedName, isEdit = true))
                } else {
                    foodRepository.insert(
                        Food(
                            name = formattedName,
                            categoryId = categoryId,
                            price = validPrice,
                            description = trimmedDescription,
                            img = resolvedImageUri,
                            restaurantName = trimmedRestaurant,
                            address = trimmedAddress,
                            latitude = lat,
                            longitude = lng,
                            mealTypes = current.mealTypes
                        )
                    )
                    _uiState.update { it.copy(isSaving = false) }
                    _events.send(CreateFoodEvent.Saved(formattedName, isEdit = false))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.update { it.copy(isSaving = false) }
                _events.send(CreateFoodEvent.Error("Could not save food. Please try again."))
            }
        }
    }
}
