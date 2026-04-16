package com.example.friendmap

import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.tasks.Task
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.messaging.FirebaseMessaging
import java.util.Locale

private val USERNAME_REGEX = Regex("^[A-Za-z0-9._]{3,20}$")

fun normalizeUsername(username: String): String {
    return username.trim().lowercase(Locale.ROOT)
}

fun validateUsername(username: String): String? {
    val trimmed = username.trim()

    return when {
        trimmed.length < 3 -> "Username must be at least 3 characters"
        trimmed.length > 20 -> "Username must be 20 characters or less"
        !USERNAME_REGEX.matches(trimmed) -> {
            "Use only letters, numbers, dots, or underscores"
        }
        !trimmed.any { it.isLetterOrDigit() } -> {
            "Username needs at least one letter or number"
        }
        else -> null
    }
}

fun readableErrorMessage(
    throwable: Throwable?,
    fallback: String
): String {
    val rawMessage = throwable?.message?.substringAfterLast(": ")?.trim()
    return if (rawMessage.isNullOrBlank()) fallback else rawMessage
}

fun saveUserProfileWithUniqueUsername(
    db: FirebaseFirestore,
    userId: String,
    email: String,
    username: String,
    photoUrl: String,
    sharingEnabled: Boolean,
    location: LatLng?,
    updateLastSeen: Boolean
): Task<Void> {
    val trimmedUsername = username.trim()
    val usernameKey = normalizeUsername(trimmedUsername)
    val userRef = db.collection("users").document(userId)
    return db.collection("users")
        .whereEqualTo("usernameKey", usernameKey)
        .get()
        .continueWithTask { usernameKeyTask ->
            val usernameKeyResult = usernameKeyTask.result
                ?: throw (usernameKeyTask.exception ?: IllegalStateException("Could not check username"))

            val usernameKeyTaken = usernameKeyResult.documents.any { document ->
                document.id != userId
            }

            if (usernameKeyTaken) {
                throw IllegalStateException("That username is already taken")
            }

            db.collection("users")
                .whereEqualTo("username", trimmedUsername)
                .get()
        }
        .continueWithTask { usernameTask ->
            val usernameResult = usernameTask.result
                ?: throw (usernameTask.exception ?: IllegalStateException("Could not check username"))

            val usernameTaken = usernameResult.documents.any { document ->
                document.id != userId
            }

            if (usernameTaken) {
                throw IllegalStateException("That username is already taken")
            }

            val now = System.currentTimeMillis()
            val userPayload = mutableMapOf<String, Any?>(
                "uid" to userId,
                "email" to email,
                "username" to trimmedUsername,
                "usernameKey" to usernameKey,
                "photoUrl" to photoUrl,
                "sharingEnabled" to sharingEnabled,
                "lat" to if (sharingEnabled && location != null) location.latitude else null,
                "lng" to if (sharingEnabled && location != null) location.longitude else null
            )

            if (updateLastSeen) {
                userPayload["lastSeen"] = now
            }

            userRef.set(userPayload, SetOptions.merge())
        }
}

fun syncUserMessagingToken(
    db: FirebaseFirestore,
    userId: String
) {
    FirebaseMessaging.getInstance().token
        .addOnSuccessListener { token ->
            if (token.isBlank()) return@addOnSuccessListener

            db.collection("users")
                .document(userId)
                .set(
                    mapOf("fcmToken" to token),
                    SetOptions.merge()
                )
        }
}

fun requestFriendLocationRefresh(
    functions: FirebaseFunctions,
    targetUid: String
): Task<Any?> {
    return functions.getHttpsCallable("requestLocationRefresh")
        .call(mapOf("targetUid" to targetUid))
        .continueWith { task -> task.result?.data }
}

fun enqueueFriendLocationRefreshRequest(
    db: FirebaseFirestore,
    requesterUid: String,
    requesterUsername: String,
    targetUid: String
): Task<Void> {
    val requestId = "${targetUid}_${requesterUid}"

    return db.collection("location_refresh_requests")
        .document(requestId)
        .set(
            mapOf(
                "requesterUid" to requesterUid,
                "requesterUsername" to requesterUsername,
                "targetUid" to targetUid,
                "status" to "pending",
                "createdAt" to System.currentTimeMillis()
            ),
            SetOptions.merge()
        )
}
