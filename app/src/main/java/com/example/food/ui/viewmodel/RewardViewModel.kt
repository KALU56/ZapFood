package com.example.food.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.food.core.util.Resource
import com.example.food.domain.usecase.RewardUseCase
import com.example.food.data.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RewardViewModel(
    private val rewardUseCase: RewardUseCase = RewardUseCase()
) : ViewModel() {

    private val _pointsBalance = MutableStateFlow(0)
    val pointsBalance: StateFlow<Int> = _pointsBalance.asStateFlow()

    fun fetchBalance(userId: String) {
        viewModelScope.launch {
            val result = rewardUseCase.getBalance(userId)
            if (result is Resource.Success) {
                _pointsBalance.value = result.data ?: 0
            }
        }
    }

    fun redeemPoints(userId: String, points: Int) {
        viewModelScope.launch {
            val result = rewardUseCase.redeemPoints(userId, points)
            if (result is Resource.Success) {
                fetchBalance(userId)
            }
        }
    }
}
