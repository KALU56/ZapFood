package com.example.food.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.food.core.util.Resource
import com.example.food.data.model.Meal
import com.example.food.data.model.MealFilters
import com.example.food.data.model.User
import com.example.food.domain.usecase.MealUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import com.example.food.core.connectivity.AppNetworkGuard
import com.example.food.core.connectivity.NetworkGuardResult

class MealViewModel(
    private val mealUseCase: MealUseCase = MealUseCase()
) : ViewModel() {

    private val _mealsState = MutableStateFlow<Resource<List<Meal>>>(Resource.Loading())
    val mealsState: StateFlow<Resource<List<Meal>>> = _mealsState.asStateFlow()

    private val _currentFilters = MutableStateFlow(MealFilters())
    val currentFilters: StateFlow<MealFilters> = _currentFilters.asStateFlow()

    private var fetchJob: Job? = null

    init {
        fetchMeals()
    }

    fun fetchMeals() {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            mealUseCase.getFilteredMeals(_currentFilters.value).collect {
                _mealsState.value = it
            }
        }
        viewModelScope.launch {
            delay(10_000)
            if (_mealsState.value is Resource.Loading) {
                _mealsState.value = Resource.Error("No connection")
            }
        }
    }

    fun updateFilters(newFilters: MealFilters) {
        _currentFilters.value = newFilters
        fetchMeals()
    }

    fun searchMeals(query: String) {
        updateFilters(_currentFilters.value.copy(query = query))
    }

    fun applyCategory(category: com.example.food.data.model.EthiopianFoodCategory?, userId: String? = null) {
        updateFilters(_currentFilters.value.copy(category = category))
        userId?.let { uid ->
            // Log category view
        }
    }

    fun createMeal(user: User, meal: Meal, onResult: (Resource<Unit>) -> Unit) {
        viewModelScope.launch {
            runGuardedMealWrite("meal_save:${meal.id}") { mealUseCase.createMeal(user, meal) }.let(onResult)
        }
    }

    fun seedMeals(vendorIds: List<String>, onResult: (Resource<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = mealUseCase.seedMeals(vendorIds)
            onResult(result)
        }
    }

    fun seedMealsForVendor(user: com.example.food.data.model.User, onResult: (Resource<Unit>) -> Unit) {
        viewModelScope.launch {
            val result = mealUseCase.seedMealsForVendor(user)
            onResult(result)
        }
    }

    fun deleteMeal(id: String, onResult: (Resource<Unit>) -> Unit) {
        viewModelScope.launch {
            runGuardedMealWrite("meal_delete:$id") { mealUseCase.deleteMeal(id) }.let(onResult)
        }
    }

    fun updateMeal(meal: Meal, onResult: (Resource<Unit>) -> Unit) {
        viewModelScope.launch {
            runGuardedMealWrite("meal_save:${meal.id}") { mealUseCase.updateMeal(meal) }.let(onResult)
        }
    }

    private suspend fun runGuardedMealWrite(
        key: String,
        action: suspend () -> Resource<Unit>
    ): Resource<Unit> = when (val guarded = AppNetworkGuard.guard.run(key, action)) {
        is NetworkGuardResult.Success -> guarded.value
        is NetworkGuardResult.Offline ->
            Resource.Error("No internet. This action needs a connection. Try again when you are online.")
        is NetworkGuardResult.Timeout ->
            Resource.Error("Could not reach the server. Check your connection and try again.")
        is NetworkGuardResult.Failure ->
            Resource.Error("Could not reach the server. Check your connection and try again.")
        is NetworkGuardResult.Duplicate ->
            Resource.Error("This action is already in progress.")
    }

    fun fetchMealsByVendor(vendorId: String) {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            mealUseCase.getMealsByVendor(vendorId).collect {
                _mealsState.value = it
            }
        }
    }
}

