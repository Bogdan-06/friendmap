package com.example.friendmap

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

class RefreshMessagingService : FirebaseMessagingService() {

    private val auth by lazy { FirebaseAuth.getInstance() }
    private val db by lazy { FirebaseFirestore.getInstance() }

    override fun onNewToken(token: String) {
        val uid = auth.currentUser?.uid ?: return

        db.collection("users")
            .document(uid)
            .set(
                mapOf("fcmToken" to token),
                SetOptions.merge()
            )
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        val messageType = remoteMessage.data["type"] ?: return

        when (messageType) {
            MESSAGE_TYPE_REFRESH_LOCATION -> {
                val requesterName = remoteMessage.data["requesterUsername"]
                    ?.takeIf { it.isNotBlank() }
                    ?: "A friend"

                showNotification(
                    notificationId = (
                        remoteMessage.data["requestId"]
                            ?: remoteMessage.data["requestedAt"]
                            ?: System.currentTimeMillis().toString()
                        ).hashCode(),
                    title = remoteMessage.data["title"] ?: "Refresh request",
                    body = remoteMessage.data["body"]
                        ?: "$requesterName asked you to refresh your live location.",
                    openTab = remoteMessage.data["openTab"] ?: TAB_MAP
                )

                handleRefreshLocation()
            }

            MESSAGE_TYPE_FRIEND_REQUEST -> {
                showNotification(
                    notificationId = (
                        remoteMessage.data["requestId"]
                            ?: remoteMessage.data["fromUid"]
                            ?: System.currentTimeMillis().toString()
                        ).hashCode(),
                    title = remoteMessage.data["title"] ?: "New friend request",
                    body = remoteMessage.data["body"]
                        ?: "${remoteMessage.data["fromUsername"] ?: "Someone"} wants to add you.",
                    openTab = remoteMessage.data["openTab"] ?: TAB_REQUESTS
                )
            }

            MESSAGE_TYPE_FRIEND_CONNECTED -> {
                showNotification(
                    notificationId = (
                        remoteMessage.data["friendUid"]
                            ?: System.currentTimeMillis().toString()
                        ).hashCode(),
                    title = remoteMessage.data["title"] ?: "Friend added",
                    body = remoteMessage.data["body"]
                        ?: "A new friend was added to your map.",
                    openTab = remoteMessage.data["openTab"] ?: TAB_FRIENDS
                )
            }
        }
    }

    private fun handleRefreshLocation() {
        val uid = auth.currentUser?.uid ?: return

        val fineGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            this,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (!fineGranted && !coarseGranted) return

        db.collection("users").document(uid).get()
            .addOnSuccessListener { doc ->
                val sharingEnabled = doc.getBoolean("sharingEnabled") ?: false
                val sharingUntil = doc.getLong("sharingUntil")
                if (!isSharingActive(sharingEnabled, sharingUntil)) {
                    return@addOnSuccessListener
                }

                val fusedLocationClient =
                    LocationServices.getFusedLocationProviderClient(this)

                fusedLocationClient.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    CancellationTokenSource().token
                ).addOnSuccessListener { location ->
                    if (location != null) {
                        db.collection("users")
                            .document(uid)
                            .set(
                                mapOf(
                                    "lat" to location.latitude,
                                    "lng" to location.longitude,
                                    "lastSeen" to System.currentTimeMillis()
                                ),
                                SetOptions.merge()
                            )
                    }
                }
            }
    }

    private fun showNotification(
        notificationId: Int,
        title: String,
        body: String,
        openTab: String
    ) {
        if (
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        ensureNotificationChannel()

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_OPEN_TAB, openTab)
        }

        val pendingIntent = PendingIntent.getActivity(
            this,
            openTab.hashCode(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(
            this,
            FRIENDMAP_NOTIFICATION_CHANNEL_ID
        )
            .setSmallIcon(android.R.drawable.ic_dialog_map)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(this).notify(notificationId, notification)
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return

        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(FRIENDMAP_NOTIFICATION_CHANNEL_ID) != null) {
            return
        }

        val channel = NotificationChannel(
            FRIENDMAP_NOTIFICATION_CHANNEL_ID,
            FRIENDMAP_NOTIFICATION_CHANNEL_NAME,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = FRIENDMAP_NOTIFICATION_CHANNEL_DESCRIPTION
        }

        manager.createNotificationChannel(channel)
    }
}
