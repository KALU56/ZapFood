package com.example.food.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.food.core.util.Resource
import com.example.food.core.util.TransferPayment
import com.example.food.data.model.Order
import com.example.food.data.model.OrderStatus
import com.example.food.data.model.PaymentStatus
import com.example.food.data.model.PaymentType
import com.example.food.data.remote.VerifyEtClient
import com.example.food.data.remote.VerifyEtClientResult
import com.example.food.data.repository.OrderRepository
import com.example.food.data.repository.VendorRepository
import com.example.food.data.repository.VerifyEtKeyRepository
import com.example.food.domain.payment.VerifyEtDecision
import com.example.food.domain.payment.VerifyEtFailure
import com.example.food.domain.payment.VerifyEtPaymentDecision
import com.example.food.domain.payment.VerifyEtEvidence
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.example.food.core.connectivity.AppNetworkGuard
import com.example.food.core.connectivity.NetworkGuardResult

sealed interface VerifyEtOrderState {
    data object Checking : VerifyEtOrderState
    data object NeedsKey : VerifyEtOrderState
    data object PaidVerified : VerifyEtOrderState
    data class Failed(val failure: VerifyEtFailure) : VerifyEtOrderState
    data class ServiceError(val message: String) : VerifyEtOrderState
}

class VerifyEtPaymentViewModel(
    private val keyRepository: VerifyEtKeyRepository = VerifyEtKeyRepository(),
    private val orderRepository: OrderRepository = OrderRepository(),
    private val vendorRepository: VendorRepository = VendorRepository(),
    private val client: VerifyEtClient = VerifyEtClient()
) : ViewModel() {
    private val _states = MutableStateFlow<Map<String, VerifyEtOrderState>>(emptyMap())
    val states: StateFlow<Map<String, VerifyEtOrderState>> = _states.asStateFlow()

    private val checkingOrderIds = mutableSetOf<String>()
    private val autoCheckedReferences = mutableSetOf<String>()

    fun processPendingOrders(orders: List<Order>, hasKey: Boolean) {
        orders.asSequence()
            .filter {
                it.paymentType == PaymentType.TRANSFER &&
                    it.paymentStatus == PaymentStatus.PENDING_CHECK &&
                    it.status in setOf(OrderStatus.PLACED, OrderStatus.ACCEPTED, OrderStatus.PREPARING, OrderStatus.READY)
            }
            .forEach { order ->
                if (!hasKey) {
                    if (order.orderId !in checkingOrderIds) {
                        setState(order.orderId, VerifyEtOrderState.NeedsKey)
                    }
                    return@forEach
                }
                val referenceKey = referenceKey(order)
                if (autoCheckedReferences.add(referenceKey)) {
                    launchCheck(order)
                }
            }
    }

    fun checkNow(order: Order) {
        launchCheck(order)
    }

    private fun launchCheck(order: Order) {
        if (order.orderId in checkingOrderIds) return
        if (order.paymentType != PaymentType.TRANSFER ||
            order.paymentStatus != PaymentStatus.PENDING_CHECK ||
            order.status !in setOf(OrderStatus.PLACED, OrderStatus.ACCEPTED, OrderStatus.PREPARING, OrderStatus.READY)
        ) {
            return
        }

        checkingOrderIds += order.orderId
        setState(order.orderId, VerifyEtOrderState.Checking)
        viewModelScope.launch {
            try {
                checkOrder(order)
            } catch (e: Exception) {
                setState(
                    order.orderId,
                    VerifyEtOrderState.ServiceError(
                        e.localizedMessage ?: "Could not complete the verify.et check."
                    )
                )
            } finally {
                checkingOrderIds -= order.orderId
            }
        }
    }

    private suspend fun checkOrder(order: Order) {
        val apiKey = when (val result = keyRepository.readKey(order.vendorId)) {
            is Resource.Success<*> -> result.data as? String
            is Resource.Error<*> -> {
                setState(order.orderId, VerifyEtOrderState.ServiceError(
                    result.message ?: "Could not read the verify.et key."
                ))
                return
            }
            is Resource.Loading<*> -> null
        }
        if (apiKey.isNullOrBlank()) {
            setState(order.orderId, VerifyEtOrderState.NeedsKey)
            return
        }

        val vendor = vendorRepository.getVendorById(order.vendorId)
        if (vendor == null || vendor.payAccountNumber.isBlank()) {
            setState(
                order.orderId,
                VerifyEtOrderState.ServiceError(
                    "Add the vendor's receiving account in store settings before checking."
                )
            )
            return
        }
        val reference = TransferPayment.normalizeReference(order.paymentRef.orEmpty())
        val result = client.verify(
            apiKey = apiKey,
            bankName = order.paymentBank.orEmpty(),
            reference = reference,
            paymentExtra = order.paymentExtra,
            settlementAccount = vendor.payAccountNumber
        )
        when (result) {
            is VerifyEtClientResult.ServiceError ->
                setState(order.orderId, VerifyEtOrderState.ServiceError(result.message))
            is VerifyEtClientResult.Completed -> decideAndRecord(order, reference, vendor.payAccountNumber, result.evidence)
        }
    }

    private suspend fun decideAndRecord(
        order: Order,
        reference: String,
        vendorAccount: String,
        evidence: VerifyEtEvidence
    ) {
        val alreadyUsed = try {
            orderRepository.paymentReferenceExists(reference)
        } catch (e: Exception) {
            setState(
                order.orderId,
                VerifyEtOrderState.ServiceError(
                    e.localizedMessage ?: "Could not check whether this reference was used before."
                )
            )
            return
        }
        when (
            val decision = VerifyEtPaymentDecision.decide(
                evidence = evidence,
                orderTotal = order.foodTotal,
                vendorAccount = vendorAccount,
                referenceAlreadyUsed = alreadyUsed
            )
        ) {
            is VerifyEtDecision.Accepted -> {
                val guarded = AppNetworkGuard.guard.run("verify_payment:${order.orderId}") {
                    orderRepository.markTransferPaymentVerified(
                        orderId = order.orderId,
                        expectedReference = reference,
                        verifiedAmount = decision.amount
                    )
                }
                when (guarded) {
                    is NetworkGuardResult.Success -> when (
                        val result = guarded.value
                    ) {
                        is Resource.Success<*> -> setState(order.orderId, VerifyEtOrderState.PaidVerified)
                        is Resource.Error<*> -> {
                            val failure = if (
                                result.message?.contains("already used", ignoreCase = true) == true
                            ) VerifyEtFailure.REFERENCE_ALREADY_USED else null
                            if (failure != null) {
                                setState(order.orderId, VerifyEtOrderState.Failed(failure))
                            } else {
                                setState(
                                    order.orderId,
                                    VerifyEtOrderState.ServiceError(
                                        result.message ?: "Could not save the verified payment."
                                    )
                                )
                            }
                        }
                        is Resource.Loading<*> -> Unit
                    }
                    is NetworkGuardResult.Offline -> setState(
                        order.orderId,
                        VerifyEtOrderState.ServiceError("No internet. This action needs a connection. Try again when you are online.")
                    )
                    is NetworkGuardResult.Timeout, is NetworkGuardResult.Failure -> setState(
                        order.orderId,
                        VerifyEtOrderState.ServiceError("Could not reach the server. Check your connection and try again.")
                    )
                    is NetworkGuardResult.Duplicate -> Unit
                }
            }
            is VerifyEtDecision.Rejected ->
                setState(order.orderId, VerifyEtOrderState.Failed(decision.failure))
            is VerifyEtDecision.ServiceError ->
                setState(order.orderId, VerifyEtOrderState.ServiceError(decision.message))
        }
    }

    private fun referenceKey(order: Order): String =
        "${order.orderId}:${TransferPayment.normalizeReference(order.paymentRef.orEmpty())}"

    private fun setState(orderId: String, state: VerifyEtOrderState) {
        _states.value = _states.value + (orderId to state)
    }
}
