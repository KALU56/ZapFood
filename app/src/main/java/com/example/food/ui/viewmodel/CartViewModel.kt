package com.example.food.ui.viewmodel

import androidx.lifecycle.ViewModel
import com.example.food.data.model.Meal
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

data class CartState(
    val meals: List<Pair<Meal, Int>> = emptyList()
) {
    val subtotal: Double
        get() = com.example.food.domain.manager.PricingEngine.calculateSubtotal(
            meals.map { it.first.price to it.second }
        )
}

class CartViewModel : ViewModel() {
    private val _cartState = MutableStateFlow(CartState())
    val cartState: StateFlow<CartState> = _cartState.asStateFlow()

    fun addMeal(meal: Meal) {
        _cartState.update { state ->
            val existing = state.meals.find { it.first.id == meal.id }
            if (existing != null) {
                state.copy(meals = state.meals.map { 
                    if (it.first.id == meal.id) it.first to it.second + 1 else it 
                })
            } else {
                state.copy(meals = state.meals + (meal to 1))
            }
        }
    }

    fun decreaseMeal(mealId: String) {
        _cartState.update { state ->
            val existing = state.meals.find { it.first.id == mealId } ?: return@update state
            if (existing.second <= 1) {
                state.copy(meals = state.meals.filter { it.first.id != mealId })
            } else {
                state.copy(meals = state.meals.map {
                    if (it.first.id == mealId) it.first to it.second - 1 else it
                })
            }
        }
    }

    fun removeMeal(mealId: String) {
        _cartState.update { state ->
            state.copy(meals = state.meals.filter { it.first.id != mealId })
        }
    }

    fun removeMealsFromVendor(vendorId: String) {
        _cartState.update { state ->
            state.copy(meals = state.meals.filter { it.first.vendorId != vendorId })
        }
    }

    fun clearCart() {
        _cartState.value = CartState()
    }
}
