package com.example.food.domain.usecase

import com.example.food.core.util.Resource
import com.example.food.data.model.Order
import com.example.food.data.model.OrderActor
import com.example.food.data.model.OrderItem
import com.example.food.data.model.OrderStatus
import com.example.food.data.model.OrderStatusTransition
import com.example.food.data.model.OrderType
import com.example.food.data.model.PaymentStatus
import com.example.food.data.model.PaymentType
import com.example.food.data.model.User
import com.example.food.data.model.UserRole
import com.example.food.data.repository.MealRepository
import com.example.food.data.repository.OrderRepository
import com.example.food.data.repository.VendorRepository
import com.example.food.data.model.isOpenForCustomers
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class OrderUseCase(
    private val orderRepository: OrderRepository = OrderRepository(),
    private val mealRepository: MealRepository = MealRepository(),
    private val vendorRepository: VendorRepository = VendorRepository()
) {
    suspend fun placeOrder(user: User, mealIds: List<String>): Resource<Order> {
        if (user.role != UserRole.CUSTOMER) return Resource.Error("Only customers can place orders")
        if (mealIds.isEmpty()) return Resource.Error("Cannot place an empty order")

        val itemCounts = mealIds.groupingBy { it }.eachCount()
        val items = mutableListOf<OrderItem>()
        var foodTotal = 0.0
        var vendorId: String? = null
        var vendorName: String? = null

        for ((mealId, quantity) in itemCounts) {
            val meal = mealRepository.getMealById(mealId) ?: return Resource.Error("Meal not found: $mealId")
            if (!meal.isAvailable) return Resource.Error("Meal unavailable: ${meal.name}")
            if (vendorId != null && vendorId != meal.vendorId) {
                return Resource.Error("Orders must contain meals from a single vendor")
            }
            vendorId = meal.vendorId
            vendorName = meal.businessName
            items += OrderItem(meal.id, meal.name, meal.price, quantity, meal.category, meal.fastingFriendly)
            foodTotal += meal.price * quantity
        }

        val vendor = vendorRepository.getVendorById(vendorId.orEmpty())
        if (vendor?.isOpenForCustomers() != true) {
            return Resource.Error("Vendor is closed or unavailable")
        }

        val order = Order(
            orderId = UUID.randomUUID().toString(),
            customerId = user.userId,
            customerName = user.displayName ?: "Unknown",
            vendorId = vendorId.orEmpty(),
            businessName = vendorName.orEmpty(),
            items = items,
            foodTotal = foodTotal,
            total = foodTotal,
            type = OrderType.TAKEAWAY,
            paymentType = PaymentType.CASH,
            paymentStatus = PaymentStatus.NOT_REQUIRED
        )
        return when (val result = orderRepository.saveOrder(order)) {
            is Resource.Success -> Resource.Success(order)
            is Resource.Error -> Resource.Error(result.message ?: "Failed to place order")
            is Resource.Loading -> Resource.Loading()
        }
    }

    suspend fun updateOrderStatus(user: User, orderId: String, nextStatus: OrderStatus): Resource<Unit> {
        val order = orderRepository.getOrderById(orderId) ?: return Resource.Error("Order not found")
        val actor = when (user.role) {
            UserRole.VENDOR -> {
                if (order.vendorId != user.userId) return Resource.Error("Unauthorized: You do not own this order")
                OrderActor.VENDOR
            }
            UserRole.CUSTOMER -> {
                if (order.customerId != user.userId) return Resource.Error("Unauthorized: This is not your order")
                OrderActor.CUSTOMER
            }
            UserRole.ADMIN -> return Resource.Error("Admins cannot change order status in the app")
        }

        if (!OrderStatusTransition.isAllowed(
                order.status,
                nextStatus,
                actor,
                order.type,
                order.paymentType,
                order.paymentStatus
            )
        ) {
            return Resource.Error("Invalid ${actor.name.lowercase()} transition from ${order.status} to $nextStatus")
        }

        return orderRepository.updateOrderStatus(orderId, nextStatus, actor)
    }

    suspend fun updatePaymentStatus(orderId: String, status: PaymentStatus): Resource<Unit> =
        orderRepository.updatePaymentStatus(orderId, status)

    suspend fun markTransferPaymentPaid(orderId: String): Resource<Unit> =
        orderRepository.markTransferPaymentPaid(orderId)

    suspend fun rejectTransferPayment(orderId: String): Resource<Unit> =
        orderRepository.rejectTransferPayment(orderId)

    suspend fun handOverDelivery(orderId: String): Resource<Unit> =
        orderRepository.handOverDelivery(orderId)

    fun getMyOrders(userId: String): Flow<Resource<List<Order>>> = orderRepository.getOrdersForUser(userId)

    fun getIncomingOrders(vendorId: String): Flow<Resource<List<Order>>> =
        orderRepository.getOrdersForVendor(vendorId)
}
