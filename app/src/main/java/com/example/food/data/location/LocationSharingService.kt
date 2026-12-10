package com.example.food.data.location

import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.location.Location
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.example.food.data.repository.FirebaseDriverRepository
import com.google.android.gms.location.*
import com.google.firebase.firestore.GeoPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class LocationSharingService : Service() {
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val driverRepository = FirebaseDriverRepository()

    private var driverUid: String? = null
    private var orderId: String? = null

    private var lastWrittenTime = 0L
    private var lastWrittenLocation: Location? = null

    companion object {
        const val EXTRA_DRIVER_UID = "extra_driver_uid"
        const val EXTRA_ORDER_ID = "extra_order_id"
        const val CHANNEL_ID = "delivery_location_channel"
        const val NOTIFICATION_ID = 9001

        fun shouldThrottleOrSkip(
            newLocation: Location,
            lastLocation: Location?,
            lastTime: Long,
            minTimeMs: Long = 10_000L,
            minDistanceMeters: Float = 20f
        ): Boolean {
            if (newLocation.accuracy > 100f) return true // Drop poor accuracy
            val now = System.currentTimeMillis()
            if (now - lastTime < minTimeMs) return true // Throttled by time
            if (lastLocation != null) {
                val distance = newLocation.distanceTo(lastLocation)
                if (distance < minDistanceMeters) return true // Throttled by displacement
            }
            return false
        }
    }

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)
        createNotificationChannel()
    }

    @SuppressLint("MissingPermission")
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        driverUid = intent?.getStringExtra(EXTRA_DRIVER_UID)
        orderId = intent?.getStringExtra(EXTRA_ORDER_ID)

        if (driverUid.isNullOrEmpty() || orderId.isNullOrEmpty()) {
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("ZapFood Driver")
            .setContentText("Sharing location for delivery #$orderId")
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setOngoing(true)
            .build()

        try {
            startForeground(NOTIFICATION_ID, notification)
        } catch (e: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is android.app.ForegroundServiceStartNotAllowedException) {
                // ForegroundServiceStartNotAllowedException handled
            }
            stopSelf()
            return START_NOT_STICKY
        }

        startLocationUpdates()

        return START_STICKY
    }

    @SuppressLint("MissingPermission")
    private fun startLocationUpdates() {
        val locationRequest = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 10_000L)
            .setMinUpdateIntervalMillis(5_000L)
            .setMinUpdateDistanceMeters(20f)
            .build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val location = result.lastLocation ?: return
                val uid = driverUid ?: return
                val oid = orderId ?: return

                if (shouldThrottleOrSkip(location, lastWrittenLocation, lastWrittenTime)) {
                    return
                }

                lastWrittenTime = System.currentTimeMillis()
                lastWrittenLocation = location

                serviceScope.launch {
                    driverRepository.updateLocation(
                        uid = uid,
                        orderId = oid,
                        location = GeoPoint(location.latitude, location.longitude)
                    )
                }
            }
        }

        try {
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, mainLooper)
        } catch (e: Exception) {
            // handle permission exception
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Delivery Location Sharing",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Used for real-time delivery tracking by customers"
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::fusedLocationClient.isInitialized && ::locationCallback.isInitialized) {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        }
        val uid = driverUid
        if (!uid.isNullOrEmpty()) {
            serviceScope.launch {
                driverRepository.updateLocation(uid, null, null)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null
}
