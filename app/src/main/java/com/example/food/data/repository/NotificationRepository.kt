package com.example.food.data.repository

import com.example.food.core.util.Resource
import com.example.food.data.model.Notification
import com.example.food.data.model.NotificationStatus
import com.example.food.data.model.NotificationType
import com.example.food.domain.repository.INotificationRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class NotificationRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance(),
    private val auth: FirebaseAuth = FirebaseAuth.getInstance()
) : INotificationRepository {

    override fun getUserNotifications(
        userId: String,
        limit: Int,
        lastTimestamp: Long?
    ): Flow<Resource<List<Notification>>> = observeUserNotifications(userId) { notifications ->
        notifications
            .filter { lastTimestamp == null || it.createdAt < lastTimestamp }
            .sortedByDescending { it.createdAt }
            .take(limit.coerceAtLeast(0))
    }

    override fun getUnreadNotifications(userId: String): Flow<Resource<List<Notification>>> =
        observeUserNotifications(userId) { notifications ->
            notifications.filterNot { it.isRead }.sortedByDescending { it.createdAt }
        }

    override fun getUnreadCount(userId: String): Flow<Resource<Int>> = callbackFlow {
        if (!isCurrentUser(userId)) {
            trySend(Resource.Error("You can read only your own notifications."))
            close()
            return@callbackFlow
        }
        val listener = userDocument(userId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(Resource.Error(error.localizedMessage ?: "Failed to count notifications"))
                return@addSnapshotListener
            }
            try {
                val count = snapshot?.takeIf { it.exists() }
                    ?.let(::notificationsFrom)
                    ?.count { !it.isRead } ?: 0
                trySend(Resource.Success(count))
            } catch (exception: Exception) {
                trySend(Resource.Error(exception.localizedMessage ?: "Notification data is invalid"))
            }
        }
        awaitClose { listener.remove() }
    }

    override suspend fun saveNotification(notification: Notification): Resource<Unit> {
        if (!isCurrentUser(notification.userId)) {
            return Resource.Error("You can save notifications only to your own profile.")
        }
        return updateNotifications(notification.userId) { current ->
            require(current.none { it.id == notification.id }) {
                "This notification already exists."
            }
            (current + notification)
                .sortedByDescending { it.createdAt }
                .take(MAX_NOTIFICATIONS)
        }
    }

    override suspend fun markAsRead(notificationId: String): Resource<Unit> {
        val userId = currentUserId()
            ?: return Resource.Error("Sign in to update notifications.")
        return updateNotifications(userId) { notifications ->
            notifications.map { notification ->
                if (notification.id == notificationId) {
                    notification.copy(
                        status = NotificationStatus.READ,
                        isRead = true,
                        readAt = System.currentTimeMillis()
                    )
                } else {
                    notification
                }
            }
        }
    }

    override suspend fun markAllAsRead(userId: String): Resource<Unit> {
        if (!isCurrentUser(userId)) {
            return Resource.Error("You can update only your own notifications.")
        }
        return updateNotifications(userId) { notifications ->
            notifications.map { notification ->
                notification.copy(
                    status = NotificationStatus.READ,
                    isRead = true,
                    readAt = notification.readAt ?: System.currentTimeMillis()
                )
            }
        }
    }

    override suspend fun updateStatus(
        notificationId: String,
        status: NotificationStatus
    ): Resource<Unit> {
        val userId = currentUserId()
            ?: return Resource.Error("Sign in to update notifications.")
        return updateNotifications(userId) { notifications ->
            notifications.map { notification ->
                if (notification.id != notificationId) {
                    notification
                } else {
                    notification.copy(
                        status = status,
                        isRead = status != NotificationStatus.UNREAD,
                        readAt = if (status == NotificationStatus.UNREAD) {
                            null
                        } else {
                            notification.readAt ?: System.currentTimeMillis()
                        }
                    )
                }
            }
        }
    }

    override suspend fun deleteNotification(notificationId: String): Resource<Unit> {
        val userId = currentUserId()
            ?: return Resource.Error("Sign in to delete notifications.")
        return updateNotifications(userId) { notifications ->
            notifications.filterNot { it.id == notificationId }
        }
    }

    override suspend fun clearAllNotifications(userId: String): Resource<Unit> {
        if (!isCurrentUser(userId)) {
            return Resource.Error("You can clear only your own notifications.")
        }
        return updateNotifications(userId) { emptyList() }
    }

    private fun observeUserNotifications(
        userId: String,
        transform: (List<Notification>) -> List<Notification>
    ): Flow<Resource<List<Notification>>> = callbackFlow {
        if (!isCurrentUser(userId)) {
            trySend(Resource.Error("You can read only your own notifications."))
            close()
            return@callbackFlow
        }
        trySend(Resource.Loading())
        val listener = userDocument(userId).addSnapshotListener { snapshot, error ->
            if (error != null) {
                trySend(Resource.Error(error.localizedMessage ?: "Failed to fetch notifications"))
                return@addSnapshotListener
            }
            try {
                val notifications = snapshot?.takeIf { it.exists() }
                    ?.let(::notificationsFrom)
                    .orEmpty()
                trySend(Resource.Success(transform(notifications)))
            } catch (exception: Exception) {
                trySend(Resource.Error(exception.localizedMessage ?: "Notification data is invalid"))
            }
        }
        awaitClose { listener.remove() }
    }

    private suspend fun updateNotifications(
        userId: String,
        transform: (List<Notification>) -> List<Notification>
    ): Resource<Unit> = try {
        require(isCurrentUser(userId)) { "You can update only your own notifications." }
        val userRef = userDocument(userId)
        firestore.runTransaction { transaction ->
            val snapshot = transaction.get(userRef)
            require(snapshot.exists()) { "User profile not found." }
            val updated = transform(notificationsFrom(snapshot))
            require(updated.size <= MAX_NOTIFICATIONS) {
                "The notification limit has been reached."
            }
            transaction.update(userRef, "notifications", updated.map(::toFirestoreMap))
            null
        }.await()
        Resource.Success(Unit)
    } catch (exception: Exception) {
        Resource.Error(exception.localizedMessage ?: "Failed to update notifications")
    }

    private fun notificationsFrom(snapshot: DocumentSnapshot): List<Notification> {
        val stored = snapshot.get("notifications") as? List<*> ?: return emptyList()
        return stored.map { item ->
            val data = item as? Map<*, *> ?: error("Notification data is invalid.")
            val isRead = data["isRead"] as? Boolean ?: false
            Notification(
                id = data.string("id"),
                userId = snapshot.id,
                title = data.string("title"),
                message = data.string("message"),
                type = NotificationType.valueOf(data.string("type")),
                status = data.string("status")
                    .takeIf(String::isNotBlank)
                    ?.let(NotificationStatus::valueOf)
                    ?: if (isRead) NotificationStatus.READ else NotificationStatus.UNREAD,
                createdAt = (data["createdAt"] as? Number)?.toLong()
                    ?: error("Notification timestamp is missing."),
                isRead = isRead,
                relatedOrderId = data["relatedOrderId"] as? String,
                readAt = (data["readAt"] as? Number)?.toLong(),
                route = data["route"] as? String
            )
        }
    }

    private fun Map<*, *>.string(field: String): String =
        this[field] as? String ?: error("Notification field '$field' is missing.")

    private fun toFirestoreMap(notification: Notification): Map<String, Any?> = mapOf(
        "id" to notification.id,
        "userId" to notification.userId,
        "title" to notification.title,
        "message" to notification.message,
        "type" to notification.type.name,
        "status" to notification.status.name,
        "createdAt" to notification.createdAt,
        "isRead" to notification.isRead,
        "relatedOrderId" to notification.relatedOrderId,
        "readAt" to notification.readAt,
        "route" to notification.route
    )

    private fun userDocument(userId: String) = firestore.collection("users").document(userId)

    private fun currentUserId(): String? = auth.currentUser?.uid

    private fun isCurrentUser(userId: String): Boolean = currentUserId() == userId

    private companion object {
        const val MAX_NOTIFICATIONS = 100
    }
}
