package com.example.friendmap

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Shader
import android.location.Location
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.text.format.DateUtils
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.verticalScroll
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import coil.ImageLoader
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.SetOptions
import com.google.firebase.functions.FirebaseFunctions
import com.google.firebase.functions.FirebaseFunctionsException
import com.google.firebase.storage.FirebaseStorage
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.example.friendmap.ui.theme.FriendMapTheme
import java.util.Locale
import kotlinx.coroutines.delay

data class UserMarker(
    val userId: String = "",
    val username: String = "Friend",
    val photoUrl: String = "",
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val lastSeen: Long = 0L,
    val sharingEnabled: Boolean = false
)

data class SearchUserItem(
    val uid: String = "",
    val username: String = "",
    val photoUrl: String = ""
)

data class FriendRequestItem(
    val requestId: String = "",
    val fromUid: String = "",
    val fromUsername: String = "",
    val fromPhotoUrl: String = ""
)

data class FriendInfo(
    val uid: String = "",
    val username: String = "",
    val photoUrl: String = ""
)

class MainActivity : ComponentActivity() {
    private var pendingOpenTab by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        pendingOpenTab = savedInstanceState?.getString(EXTRA_OPEN_TAB)
            ?: intent?.getStringExtra(EXTRA_OPEN_TAB)
        enableEdgeToEdge()
        setContent {
            FriendMapTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    AppRoot(
                        notificationOpenTab = pendingOpenTab,
                        onNotificationHandled = {
                            pendingOpenTab = null
                        }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingOpenTab = intent.getStringExtra(EXTRA_OPEN_TAB)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(EXTRA_OPEN_TAB, pendingOpenTab)
        super.onSaveInstanceState(outState)
    }
}

@Composable
fun AppRoot(
    notificationOpenTab: String?,
    onNotificationHandled: () -> Unit
) {
    val auth = remember { FirebaseAuth.getInstance() }
    var currentUser by remember { mutableStateOf(auth.currentUser) }

    if (currentUser == null) {
        AuthScreen(
            onAuthenticated = { user -> currentUser = user }
        )
    } else {
        FriendMapScreen(
            user = currentUser!!,
            notificationOpenTab = notificationOpenTab,
            onNotificationHandled = onNotificationHandled,
            onLogout = {
                auth.signOut()
                currentUser = null
            }
        )
    }
}

@Composable
fun AuthScreen(
    onAuthenticated: (FirebaseUser) -> Unit
) {
    val auth = remember { FirebaseAuth.getInstance() }
    val db = remember { FirebaseFirestore.getInstance() }
    val scrollState = rememberScrollState()

    var isLogin by remember { mutableStateOf(true) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var username by remember { mutableStateOf("") }
    var message by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primaryContainer,
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.tertiaryContainer
                    )
                )
            )
    ) {
        Box(
            modifier = Modifier
                .size(240.dp)
                .align(Alignment.TopEnd)
                .offset(x = 70.dp, y = (-40).dp)
                .clip(CircleShape)
                .background(
                    MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                )
        )

        Box(
            modifier = Modifier
                .size(180.dp)
                .align(Alignment.BottomStart)
                .offset(x = (-40).dp, y = 36.dp)
                .clip(CircleShape)
                .background(
                    MaterialTheme.colorScheme.tertiary.copy(alpha = 0.12f)
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
            ) {
                Text(
                    text = "FRIENDMAP",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    color = MaterialTheme.colorScheme.primary,
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(
                text = if (isLogin) "See where your people are." else "Create your live map circle.",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (isLogin) {
                    "Sign in to open the map, check requests, and share your location when you want."
                } else {
                    "Start with your profile, then add friends and choose when your location is visible."
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(22.dp))

            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(30.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.95f)
                ),
                elevation = CardDefaults.elevatedCardElevation(defaultElevation = 10.dp)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = if (isLogin) "Welcome back" else "New account",
                        style = MaterialTheme.typography.headlineSmall
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = if (isLogin) {
                            "Keep it simple: email, password, and you are in."
                        } else {
                            "Pick the name your friends will search for."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    if (!isLogin) {
                        OutlinedTextField(
                            value = username,
                            onValueChange = { username = it },
                            label = { Text("Username") },
                            singleLine = true,
                            shape = RoundedCornerShape(20.dp),
                            colors = friendMapTextFieldColors(),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (username.isBlank()) {
                                "Use 3-20 letters, numbers, dots, or underscores."
                            } else {
                                "Friends will find you as @${normalizeUsername(username)}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text("Email") },
                        singleLine = true,
                        shape = RoundedCornerShape(20.dp),
                        colors = friendMapTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("Password") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = RoundedCornerShape(20.dp),
                        colors = friendMapTextFieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(18.dp))

                    Button(
                        onClick = {
                            message = ""

                            if (email.isBlank() || password.isBlank() || (!isLogin && username.isBlank())) {
                                message = "Fill all required fields"
                                return@Button
                            }

                            if (!isLogin) {
                                val usernameError = validateUsername(username)
                                if (usernameError != null) {
                                    message = usernameError
                                    return@Button
                                }
                            }

                            loading = true

                            if (isLogin) {
                                auth.signInWithEmailAndPassword(email.trim(), password)
                                    .addOnSuccessListener { result ->
                                        loading = false
                                        result.user?.let(onAuthenticated)
                                    }
                                    .addOnFailureListener {
                                        loading = false
                                        message = it.message ?: "Login failed"
                                    }
                            } else {
                                auth.createUserWithEmailAndPassword(email.trim(), password)
                                    .addOnSuccessListener { result ->
                                        val newUser = result.user
                                        if (newUser == null) {
                                            loading = false
                                            message = "Account created but user missing"
                                            return@addOnSuccessListener
                                        }

                                        saveUserProfileWithUniqueUsername(
                                            db = db,
                                            userId = newUser.uid,
                                            email = newUser.email ?: email.trim(),
                                            username = username,
                                            photoUrl = "",
                                            sharingEnabled = false,
                                            location = null,
                                            updateLastSeen = true
                                        )
                                            .addOnSuccessListener {
                                                loading = false
                                                onAuthenticated(newUser)
                                            }
                                            .addOnFailureListener { error ->
                                                newUser.delete().addOnCompleteListener {
                                                    auth.signOut()
                                                    loading = false
                                                    message = readableErrorMessage(
                                                        error,
                                                        "Could not save profile"
                                                    )
                                                }
                                            }
                                    }
                                    .addOnFailureListener {
                                        loading = false
                                        message = it.message ?: "Register failed"
                                    }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Text(
                            if (loading) "Please wait..." else if (isLogin) "Open map" else "Create account"
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    OutlinedButton(
                        onClick = {
                            isLogin = !isLogin
                            message = ""
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(
                            1.dp,
                            MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                        )
                    ) {
                        Text(
                            if (isLogin) "Need an account? Register"
                            else "Already have an account? Sign in"
                        )
                    }

                    if (message.isNotBlank()) {
                        Spacer(modifier = Modifier.height(14.dp))
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = message,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                color = MaterialTheme.colorScheme.error,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("MissingPermission")
@Composable
fun FriendMapScreen(
    user: FirebaseUser,
    notificationOpenTab: String?,
    onNotificationHandled: () -> Unit,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? ComponentActivity
    val db = remember { FirebaseFirestore.getInstance() }
    val functions = remember { FirebaseFunctions.getInstance() }
    val storage = remember { FirebaseStorage.getInstance() }

    val userId = user.uid
    val defaultLocation = LatLng(45.7489, 21.2087)

    var myLocation by remember { mutableStateOf(defaultLocation) }
    var visibleFriends by remember { mutableStateOf(listOf<UserMarker>()) }

    var usernameInput by remember { mutableStateOf("") }
    var savedUsername by remember { mutableStateOf("") }
    var savedUsernameKey by remember { mutableStateOf("") }
    var savedPhotoUrl by remember { mutableStateOf("") }
    var sharingEnabled by remember { mutableStateOf(false) }
    var sharingEndsAt by remember { mutableStateOf<Long?>(null) }
    var profileLoaded by remember { mutableStateOf(false) }
    var savingProfile by remember { mutableStateOf(false) }
    var profileMessage by remember { mutableStateOf("") }
    var profileMessageIsError by remember { mutableStateOf(false) }

    var friendSearchInput by remember { mutableStateOf("") }
    var searchResult by remember { mutableStateOf<SearchUserItem?>(null) }
    var friendMessage by remember { mutableStateOf("") }
    var incomingRequests by remember { mutableStateOf(listOf<FriendRequestItem>()) }
    var friends by remember { mutableStateOf(listOf<FriendInfo>()) }
    var mapMessage by remember { mutableStateOf("") }
    var mapMessageIsError by remember { mutableStateOf(false) }
    var refreshingFriendId by remember { mutableStateOf<String?>(null) }
    var removingFriendId by remember { mutableStateOf<String?>(null) }

    var showSheet by remember { mutableStateOf(false) }
    var selectedTab by remember { mutableStateOf("map") }
    var selectedFriend by remember { mutableStateOf<UserMarker?>(null) }
    var hasCenteredOnce by remember { mutableStateOf(false) }
    var hasLocationFix by remember { mutableStateOf(false) }
    var isAppInForeground by remember { mutableStateOf(true) }
    var nowTick by remember { mutableStateOf(System.currentTimeMillis()) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false)

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(defaultLocation, 13f)
    }

    val fusedLocationClient = remember {
        LocationServices.getFusedLocationProviderClient(context)
    }

    var locationCallback by remember { mutableStateOf<LocationCallback?>(null) }
    val locationPermissions = remember {
        arrayOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
    }
    var hasPromptedForNotifications by remember { mutableStateOf(false) }
    var launchLocationPermissionRequest: (() -> Unit)? = null

    fun centerOn(latLng: LatLng, zoom: Float = 16f) {
        cameraPositionState.position = CameraPosition.fromLatLngZoom(latLng, zoom)
    }

    fun hasLocationPermission(): Boolean {
        val fineGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val coarseGranted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        return fineGranted || coarseGranted
    }

    fun hasNotificationPermission(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
    }

    fun openFriendDetails(friend: UserMarker) {
        selectedFriend = friend
        selectedTab = "map"
        showSheet = false
        mapMessage = ""
        centerOn(LatLng(friend.lat, friend.lng), 15f)
    }

    fun updateSharingState(
        enabled: Boolean,
        durationMinutes: Int? = null,
        message: String = ""
    ) {
        sharingEnabled = enabled
        sharingEndsAt = if (enabled && durationMinutes != null) {
            System.currentTimeMillis() + durationMinutes * 60_000L
        } else if (enabled) {
            null
        } else {
            null
        }

        if (message.isNotBlank()) {
            mapMessage = message
            mapMessageIsError = false
        } else if (enabled) {
            mapMessage = ""
        }
    }

    fun stopLocationTracking() {
        locationCallback?.let {
            fusedLocationClient.removeLocationUpdates(it)
        }
        locationCallback = null
    }

    fun clearSharedLocation() {
        if (!profileLoaded) return

        db.collection("users")
            .document(userId)
            .set(
                mapOf(
                    "sharingEnabled" to false,
                    "sharingUntil" to null,
                    "lat" to null,
                    "lng" to null
                ),
                SetOptions.merge()
            )
    }

    fun saveSharingPreference() {
        if (!profileLoaded) return

        val payload = mutableMapOf<String, Any?>(
            "sharingEnabled" to sharingEnabled,
            "sharingUntil" to if (sharingEnabled) sharingEndsAt else null,
            "lat" to if (sharingEnabled && hasLocationFix) myLocation.latitude else null,
            "lng" to if (sharingEnabled && hasLocationFix) myLocation.longitude else null
        )

        if (sharingEnabled) {
            payload["lastSeen"] = System.currentTimeMillis()
        }

        db.collection("users")
            .document(userId)
            .set(payload, SetOptions.merge())
    }

    fun pushMyLocationToProfile() {
        if (!profileLoaded || !sharingEnabled) return

        db.collection("users")
            .document(userId)
            .set(
                mapOf(
                    "sharingEnabled" to true,
                    "sharingUntil" to sharingEndsAt,
                    "lat" to myLocation.latitude,
                    "lng" to myLocation.longitude,
                    "lastSeen" to System.currentTimeMillis()
                ),
                SetOptions.merge()
            )
    }

    fun saveMyProfile(updatedPhotoUrl: String = savedPhotoUrl) {
        if (!profileLoaded) return

        val usernameError = validateUsername(usernameInput)
        if (usernameError != null) {
            profileMessage = usernameError
            profileMessageIsError = true
            return
        }

        savingProfile = true
        profileMessage = ""
        profileMessageIsError = false

        saveUserProfileWithUniqueUsername(
            db = db,
            userId = userId,
            email = user.email ?: "",
            username = usernameInput,
            photoUrl = updatedPhotoUrl,
            sharingEnabled = sharingEnabled,
            location = if (sharingEnabled && hasLocationFix) myLocation else null,
            updateLastSeen = sharingEnabled
        )
            .addOnSuccessListener {
                savedUsername = usernameInput.trim()
                usernameInput = savedUsername
                savedUsernameKey = normalizeUsername(savedUsername)
                savedPhotoUrl = updatedPhotoUrl
                profileMessage = "Profile saved"
                profileMessageIsError = false
            }
            .addOnFailureListener { error ->
                profileMessage = readableErrorMessage(error, "Could not save profile")
                profileMessageIsError = true
            }
            .addOnCompleteListener {
                savingProfile = false
            }
    }

    fun startLocationTracking() {
        val request = LocationRequest.Builder(
            Priority.PRIORITY_BALANCED_POWER_ACCURACY,
            12_000L
        ).setMinUpdateIntervalMillis(6_000L).build()

        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val location = result.lastLocation ?: return
                myLocation = LatLng(location.latitude, location.longitude)
                hasLocationFix = true

                if (!hasCenteredOnce) {
                    centerOn(myLocation)
                    hasCenteredOnce = true
                }

                pushMyLocationToProfile()
            }
        }

        stopLocationTracking()
        locationCallback = callback

        fusedLocationClient.requestLocationUpdates(
            request,
            callback,
            context.mainLooper
        )
    }

    fun syncLocationTracking(requestPermission: Boolean = true) {
        if (!profileLoaded) return

        if (!sharingEnabled) {
            stopLocationTracking()
            clearSharedLocation()
            return
        }

        if (!isAppInForeground) {
            stopLocationTracking()
            return
        }

        if (!hasLocationPermission()) {
            stopLocationTracking()

            if (requestPermission) {
                launchLocationPermissionRequest?.invoke()
            }
            return
        }

        saveSharingPreference()
        startLocationTracking()
    }

    fun requestFriendRefresh(friend: UserMarker) {
        refreshingFriendId = friend.userId
        mapMessage = ""
        mapMessageIsError = false

        requestFriendLocationRefresh(
            functions = functions,
            targetUid = friend.userId
        )
            .addOnSuccessListener {
                mapMessage = "Asked ${friend.username} to refresh their location."
                mapMessageIsError = false
                refreshingFriendId = null
            }
            .addOnFailureListener { error ->
                val functionsError = error as? FirebaseFunctionsException
                val errorText = readableErrorMessage(error, "Could not request a refresh right now.")
                val canUseFirestoreFallback = when (functionsError?.code) {
                    FirebaseFunctionsException.Code.INVALID_ARGUMENT,
                    FirebaseFunctionsException.Code.UNAUTHENTICATED -> false

                    FirebaseFunctionsException.Code.FAILED_PRECONDITION -> {
                        !errorText.contains("not sharing", ignoreCase = true)
                    }

                    else -> true
                }

                if (!canUseFirestoreFallback) {
                    mapMessage = if (errorText.contains("not sharing", ignoreCase = true)) {
                        "${friend.username} has live sharing turned off right now."
                    } else {
                        "Refresh needs both phones open and live. Try again in a moment."
                    }
                    mapMessageIsError = false
                    refreshingFriendId = null
                    return@addOnFailureListener
                }

                enqueueFriendLocationRefreshRequest(
                    db = db,
                    requesterUid = userId,
                    requesterUsername = savedUsername.ifBlank {
                        usernameInput.trim().ifBlank { "Friend" }
                    },
                    targetUid = friend.userId
                )
                    .addOnSuccessListener {
                        mapMessage =
                            "Asked ${friend.username} to refresh. If their app is open, it should update soon."
                        mapMessageIsError = false
                    }
                    .addOnFailureListener { fallbackError ->
                        val fallbackText = readableErrorMessage(fallbackError, errorText)
                        mapMessage = if (fallbackText.contains("permission", ignoreCase = true)) {
                            "Refresh needs both phones open and live. Try again in a moment."
                        } else {
                            "Refresh could not go through right now. Try again in a moment."
                        }
                        mapMessageIsError = false
                    }
                    .addOnCompleteListener {
                        refreshingFriendId = null
                    }
            }
    }

    fun removeFriend(
        friendUid: String,
        friendUsername: String,
        fromMap: Boolean = false
    ) {
        if (friendUid.isBlank()) return

        removingFriendId = friendUid

        val myFriendRef = db.collection("users")
            .document(userId)
            .collection("friends")
            .document(friendUid)

        val theirFriendRef = db.collection("users")
            .document(friendUid)
            .collection("friends")
            .document(userId)

        val outgoingRequestRef = db.collection("friend_requests")
            .document("${userId}_${friendUid}")

        val incomingRequestRef = db.collection("friend_requests")
            .document("${friendUid}_${userId}")

        val batch = db.batch()
        batch.delete(myFriendRef)
        batch.delete(theirFriendRef)
        batch.delete(outgoingRequestRef)
        batch.delete(incomingRequestRef)

        batch.commit()
            .addOnSuccessListener {
                if (selectedFriend?.userId == friendUid) {
                    selectedFriend = null
                }

                if (fromMap) {
                    mapMessage = "$friendUsername was removed from your map."
                    mapMessageIsError = false
                } else {
                    friendMessage = "$friendUsername removed"
                }
            }
            .addOnFailureListener { error ->
                val fallback = "Could not remove $friendUsername right now."
                if (fromMap) {
                    mapMessage = readableErrorMessage(error, fallback)
                    mapMessageIsError = false
                } else {
                    friendMessage = readableErrorMessage(error, fallback)
                }
            }
            .addOnCompleteListener {
                removingFriendId = null
            }
    }

    fun clearPendingRefreshRequest(
        requestId: String,
        onComplete: () -> Unit = {}
    ) {
        db.collection("location_refresh_requests")
            .document(requestId)
            .delete()
            .addOnCompleteListener {
                onComplete()
            }
    }

    fun processPendingRefreshRequest(
        requestId: String,
        requesterUid: String,
        onComplete: () -> Unit = {}
    ) {
        if (requesterUid.isBlank()) {
            clearPendingRefreshRequest(requestId, onComplete)
            return
        }

        db.collection("users")
            .document(userId)
            .collection("friends")
            .document(requesterUid)
            .get()
            .addOnSuccessListener { friendDoc ->
                if (!friendDoc.exists() || !profileLoaded || !sharingEnabled) {
                    clearPendingRefreshRequest(requestId, onComplete)
                    return@addOnSuccessListener
                }

                if (!hasLocationPermission()) {
                    if (hasLocationFix) {
                        pushMyLocationToProfile()
                    }
                    clearPendingRefreshRequest(requestId, onComplete)
                    return@addOnSuccessListener
                }

                fusedLocationClient.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    CancellationTokenSource().token
                )
                    .addOnSuccessListener { location ->
                        if (location != null) {
                            myLocation = LatLng(location.latitude, location.longitude)
                            hasLocationFix = true
                            pushMyLocationToProfile()
                        } else if (hasLocationFix) {
                            pushMyLocationToProfile()
                        }

                        clearPendingRefreshRequest(requestId, onComplete)
                    }
                    .addOnFailureListener {
                        if (hasLocationFix) {
                            pushMyLocationToProfile()
                        }
                        clearPendingRefreshRequest(requestId, onComplete)
                    }
            }
            .addOnFailureListener {
                clearPendingRefreshRequest(requestId, onComplete)
            }
    }

    fun loadSearchResult(foundUid: String) {
        if (foundUid == userId) {
            friendMessage = "That is you"
            return
        }

        db.collection("users")
            .document(foundUid)
            .get()
            .addOnSuccessListener { userDoc ->
                if (!userDoc.exists()) {
                    friendMessage = "No user found"
                    return@addOnSuccessListener
                }

                searchResult = SearchUserItem(
                    uid = foundUid,
                    username = userDoc.getString("username") ?: "",
                    photoUrl = userDoc.getString("photoUrl") ?: ""
                )
            }
            .addOnFailureListener { error ->
                friendMessage = readableErrorMessage(error, "Search failed")
            }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fine = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarse = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (fine || coarse) {
            syncLocationTracking(requestPermission = false)
        } else if (sharingEnabled) {
            sharingEnabled = false
            sharingEndsAt = null
            clearSharedLocation()
            mapMessage = "Location permission is needed before you can go live."
            mapMessageIsError = false
        }
    }
    launchLocationPermissionRequest = {
        permissionLauncher.launch(locationPermissions)
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            mapMessage = "Notifications are off, so friend requests and refresh alerts may stay silent."
            mapMessageIsError = false
        }
    }

    LaunchedEffect(userId) {
        syncUserMessagingToken(db, userId)

        db.collection("users").document(userId).get()
            .addOnSuccessListener { doc ->
                savedUsername = doc.getString("username") ?: ""
                savedUsernameKey = doc.getString("usernameKey") ?: ""
                usernameInput = savedUsername
                savedPhotoUrl = doc.getString("photoUrl") ?: ""
                sharingEnabled = doc.getBoolean("sharingEnabled") ?: false
                sharingEndsAt = doc.getLong("sharingUntil")

                val lat = doc.getDouble("lat")
                val lng = doc.getDouble("lng")
                if (lat != null && lng != null) {
                    myLocation = LatLng(lat, lng)
                    hasLocationFix = true
                }

                profileLoaded = true

                if (savedUsername.isNotBlank() && savedUsernameKey.isBlank()) {
                    saveUserProfileWithUniqueUsername(
                        db = db,
                        userId = userId,
                        email = user.email ?: "",
                        username = savedUsername,
                        photoUrl = savedPhotoUrl,
                        sharingEnabled = sharingEnabled,
                        location = if (sharingEnabled && hasLocationFix) myLocation else null,
                        updateLastSeen = sharingEnabled
                    )
                        .addOnSuccessListener {
                            savedUsernameKey = normalizeUsername(savedUsername)
                        }
                        .addOnFailureListener {
                            profileMessage = "Pick a unique username in Profile to finish upgrading your account."
                            profileMessageIsError = true
                        }
                }
            }
            .addOnFailureListener {
                profileLoaded = true
            }
    }

    LaunchedEffect(profileLoaded) {
        if (!profileLoaded || hasPromptedForNotifications || hasNotificationPermission()) {
            return@LaunchedEffect
        }

        hasPromptedForNotifications = true
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    LaunchedEffect(notificationOpenTab) {
        val targetTab = notificationOpenTab ?: return@LaunchedEffect

        selectedTab = targetTab
        showSheet = targetTab != TAB_MAP
        if (targetTab == TAB_MAP) {
            selectedFriend = null
        }

        onNotificationHandled()
    }

    LaunchedEffect(Unit) {
        while (true) {
            nowTick = System.currentTimeMillis()
            delay(30_000L)
        }
    }

    LaunchedEffect(profileLoaded, sharingEnabled, sharingEndsAt, nowTick) {
        if (!profileLoaded) return@LaunchedEffect

        if (isSharingActive(sharingEnabled, sharingEndsAt, nowTick).not() && sharingEnabled) {
            sharingEnabled = false
            sharingEndsAt = null
            stopLocationTracking()
            clearSharedLocation()
            mapMessage = "Live sharing ended automatically."
            mapMessageIsError = false
            return@LaunchedEffect
        }
    }

    LaunchedEffect(profileLoaded, sharingEnabled, sharingEndsAt) {
        if (!profileLoaded) return@LaunchedEffect

        if (isSharingActive(sharingEnabled, sharingEndsAt)) {
            syncLocationTracking()
        } else {
            stopLocationTracking()
            clearSharedLocation()
        }
    }

    DisposableEffect(userId) {
        val requestsListener = db.collection("friend_requests")
            .whereEqualTo("toUid", userId)
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    incomingRequests = snapshot.documents.map {
                        FriendRequestItem(
                            requestId = it.id,
                            fromUid = it.getString("fromUid") ?: "",
                            fromUsername = it.getString("fromUsername") ?: "Unknown",
                            fromPhotoUrl = it.getString("fromPhotoUrl") ?: ""
                        )
                    }
                }
            }

        val friendsListener = db.collection("users")
            .document(userId)
            .collection("friends")
            .addSnapshotListener { snapshot, _ ->
                if (snapshot != null) {
                    friends = snapshot.documents.map {
                        FriendInfo(
                            uid = it.getString("uid") ?: it.id,
                            username = it.getString("username") ?: "Friend",
                            photoUrl = it.getString("photoUrl") ?: ""
                        )
                    }
                }
            }

        onDispose {
            requestsListener.remove()
            friendsListener.remove()
        }
    }

    DisposableEffect(userId, profileLoaded) {
        if (!profileLoaded) {
            onDispose { }
        } else {
            val pendingRefreshIds = mutableSetOf<String>()

            val refreshRequestsListener = db.collection("location_refresh_requests")
                .whereEqualTo("targetUid", userId)
                .addSnapshotListener { snapshot, _ ->
                    snapshot?.documents?.forEach { document ->
                        val requestId = document.id
                        val status = document.getString("status") ?: "pending"

                        if (status != "pending" || pendingRefreshIds.contains(requestId)) {
                            return@forEach
                        }

                        pendingRefreshIds.add(requestId)
                        processPendingRefreshRequest(
                            requestId = requestId,
                            requesterUid = document.getString("requesterUid") ?: ""
                        ) {
                            pendingRefreshIds.remove(requestId)
                        }
                    }
                }

            onDispose {
                refreshRequestsListener.remove()
            }
        }
    }

    DisposableEffect(friends) {
        val registrations = mutableListOf<ListenerRegistration>()
        val friendMap = linkedMapOf<String, UserMarker>()

        friends.forEach { friend ->
            val reg = db.collection("users")
                .document(friend.uid)
                .addSnapshotListener { snapshot, _ ->
                    if (snapshot != null && snapshot.exists()) {
                        val lat = snapshot.getDouble("lat")
                        val lng = snapshot.getDouble("lng")
                        val name = snapshot.getString("username") ?: friend.username
                        val photo = snapshot.getString("photoUrl") ?: friend.photoUrl
                        val lastSeen = snapshot.getLong("lastSeen") ?: 0L
                        val isSharing = snapshot.getBoolean("sharingEnabled") ?: false
                        val sharingUntil = snapshot.getLong("sharingUntil")

                        if (isSharingActive(isSharing, sharingUntil) && lat != null && lng != null) {
                            friendMap[friend.uid] = UserMarker(
                                userId = friend.uid,
                                username = name,
                                photoUrl = photo,
                                lat = lat,
                                lng = lng,
                                lastSeen = lastSeen,
                                sharingEnabled = true
                            )
                        } else {
                            friendMap.remove(friend.uid)
                        }

                        visibleFriends = friendMap.values.toList()
                    }
                }

            registrations.add(reg)
        }

        onDispose {
            registrations.forEach { it.remove() }
        }
    }

    LaunchedEffect(visibleFriends, selectedFriend?.userId) {
        val selectedId = selectedFriend?.userId ?: return@LaunchedEffect
        selectedFriend = visibleFriends.firstOrNull { it.userId == selectedId }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult

        val avatarRef = storage.reference.child("avatars/$userId.jpg")

        avatarRef.putFile(uri)
            .addOnSuccessListener {
                avatarRef.downloadUrl.addOnSuccessListener { downloadUri ->
                    saveMyProfile(updatedPhotoUrl = downloadUri.toString())
                }
            }
            .addOnFailureListener { error ->
                profileMessage = readableErrorMessage(error, "Could not upload photo")
                profileMessageIsError = true
            }
    }

    DisposableEffect(activity, profileLoaded, sharingEnabled) {
        val lifecycle = activity?.lifecycle
        if (lifecycle == null) {
            onDispose {
                stopLocationTracking()
            }
        } else {
            val observer = LifecycleEventObserver { _, event ->
                when (event) {
                    Lifecycle.Event.ON_START,
                    Lifecycle.Event.ON_RESUME -> {
                        isAppInForeground = true
                        if (profileLoaded && isSharingActive(sharingEnabled, sharingEndsAt)) {
                            syncLocationTracking(requestPermission = false)
                        }
                    }

                    Lifecycle.Event.ON_STOP -> {
                        isAppInForeground = false
                        stopLocationTracking()
                    }

                    else -> Unit
                }
            }

            lifecycle.addObserver(observer)

            onDispose {
                lifecycle.removeObserver(observer)
                stopLocationTracking()
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            stopLocationTracking()
        }
    }

    val isSelfSharingLive = isSharingActive(sharingEnabled, sharingEndsAt, nowTick)
    val sharingModeLabel = if (isSelfSharingLive) {
        formatSharingRemaining(sharingEndsAt, nowTick)
    } else {
        "PRIVATE"
    }
    val spotlightName = selectedFriend?.username ?: savedUsername.ifBlank { "Friend Map" }
    val spotlightPhotoUrl = selectedFriend?.photoUrl ?: savedPhotoUrl
    val spotlightStatus = if (selectedFriend != null) {
        presenceLabel(selectedFriend!!.lastSeen)
    } else {
        when {
            isSelfSharingLive && isAppInForeground -> "Live now"
            isSelfSharingLive -> "Sharing paused"
            else -> "Private mode"
        }
    }
    val spotlightDistanceText = selectedFriend?.let { friend ->
        formatDistanceMeters(
            calculateDistanceMeters(
                myLocation.latitude,
                myLocation.longitude,
                friend.lat,
                friend.lng
            )
        )
    }
    val spotlightColors = if (selectedFriend != null) {
        presenceColors(selectedFriend!!.lastSeen)
    } else if (isSelfSharingLive) {
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    } else {
        MaterialTheme.colorScheme.surface.copy(alpha = 0.82f) to Color(0xFF11131B)
    }
    val heroTitle = formatHeroTitle(
        when {
            selectedFriend != null -> spotlightName
            savedUsername.isNotBlank() -> savedUsername
            else -> "Friend Map"
        }
    )
    val heroSubtitle = when {
        selectedFriend != null && spotlightDistanceText != null -> {
            "$spotlightStatus • $spotlightDistanceText"
        }

        isSelfSharingLive && sharingEndsAt != null -> {
            "You are live for ${formatSharingRemaining(sharingEndsAt, nowTick, compact = false)}."
        }

        isSelfSharingLive && isAppInForeground -> "Your location is flowing live across the map."
        isSelfSharingLive -> "Live mode wakes back up when you return to the app."
        else -> "Tap the center button when you want to go live."
    }
    val liveFriendsLabel = when (visibleFriends.size) {
        0 -> "NO FRIENDS LIVE"
        1 -> "1 FRIEND LIVE"
        else -> "${visibleFriends.size} FRIENDS LIVE"
    }
    val guidance = when {
        savedUsername.isBlank() -> Triple(
            "Set your username first",
            "Open Profile and pick the name your friends will search for.",
            "Profile"
        )

        !hasLocationPermission() -> Triple(
            "Allow location for live mode",
            "Location permission lets you go live and answer refresh requests faster.",
            "Allow"
        )

        friends.isEmpty() -> Triple(
            "Build your circle",
            "Use Add to search a friend's username and start filling the map.",
            "Add friend"
        )

        !isSelfSharingLive -> Triple(
            "Go live when you want",
            "Use 15m, 1h, or unlimited live mode depending on how long you want to share.",
            "Go live"
        )

        visibleFriends.isEmpty() -> Triple(
            "Waiting for friends to appear",
            "Friends show up here as soon as they turn on live sharing.",
            ""
        )

        else -> null
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(mapType = MapType.HYBRID),
            onMapClick = {
                selectedFriend = null
                mapMessage = ""
            }
        ) {
            if (isSelfSharingLive) {
                val myMarkerIcon = rememberAvatarMarkerIcon(
                    photoUrl = savedPhotoUrl,
                    username = savedUsername.ifBlank { "Me" },
                    isMe = true
                )
                val myMarkerState = remember { MarkerState(position = myLocation) }
                myMarkerState.position = myLocation

                Marker(
                    state = myMarkerState,
                    title = if (savedUsername.isBlank()) "Me" else savedUsername,
                    icon = myMarkerIcon,
                    onClick = {
                        selectedFriend = null
                        selectedTab = "profile"
                        showSheet = true
                        true
                    }
                )
            }

            visibleFriends.forEach { friend ->
                val friendMarkerIcon = rememberAvatarMarkerIcon(
                    photoUrl = friend.photoUrl,
                    username = friend.username,
                    isMe = false
                )
                val friendPosition = LatLng(friend.lat, friend.lng)
                val friendMarkerState = remember(friend.userId) {
                    MarkerState(position = friendPosition)
                }
                friendMarkerState.position = friendPosition

                Marker(
                    state = friendMarkerState,
                    title = friend.username,
                    icon = friendMarkerIcon,
                    onClick = {
                        openFriendDetails(friend)
                        true
                    }
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(0x33000000),
                            Color.Transparent,
                            Color(0x12FFFFFF)
                        )
                    )
                )
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
                    ),
                    shadowElevation = 10.dp
                ) {
                    Text(
                        text = if (selectedFriend != null) "SPOTLIGHT MODE" else "FRIENDMAP LIVE",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        color = MaterialTheme.colorScheme.primary,
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = heroTitle,
                    style = MaterialTheme.typography.displayLarge.copy(
                        shadow = Shadow(
                            color = Color.White.copy(alpha = 0.62f),
                            blurRadius = 18f
                        )
                    ),
                    color = Color(0xFF0F1117)
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = heroSubtitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xE6111422)
                )

                Spacer(modifier = Modifier.height(14.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    InfoChip(
                        text = spotlightStatus.uppercase(Locale.getDefault()),
                        containerColor = spotlightColors.first,
                        contentColor = spotlightColors.second
                    )
                    InfoChip(
                        text = if (selectedFriend == null && isSelfSharingLive) {
                            sharingModeLabel
                        } else {
                            liveFriendsLabel
                        },
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f),
                        contentColor = Color(0xFF141725)
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .shadow(16.dp, CircleShape)
                    .clip(CircleShape)
                    .clickable {
                        selectedTab = "profile"
                        showSheet = true
                    },
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.surface.copy(alpha = 0.85f))
            ) {
                Box(modifier = Modifier.padding(6.dp)) {
                    ProfileAvatar(
                        photoUrl = savedPhotoUrl,
                        username = savedUsername.ifBlank { "Me" },
                        size = 50
                    )
                }
            }
        }

        if (selectedFriend != null) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = 34.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                SpotlightAvatar(
                    photoUrl = spotlightPhotoUrl,
                    username = spotlightName,
                    isLive = selectedFriend?.sharingEnabled ?: isSelfSharingLive
                )

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.74f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)),
                    shadowElevation = 10.dp
                ) {
                    Text(
                        text = "TRACKING ${spotlightName.uppercase(Locale.getDefault())}",
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFF151827)
                    )
                }
            }
        }

        if (visibleFriends.isNotEmpty()) {
            FloatingFriendStack(
                friends = visibleFriends.filter { it.userId != selectedFriend?.userId }.take(4),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 16.dp, bottom = 156.dp),
                onSelect = { friend ->
                    openFriendDetails(friend)
                }
            )
        }

        CircleMapAction(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 158.dp),
            icon = Icons.Rounded.MyLocation,
            label = "Me",
            onClick = {
                selectedFriend = null
                centerOn(myLocation)
            }
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (selectedFriend != null) {
                SpotlightActionCard(
                    user = selectedFriend!!,
                    myLocation = myLocation,
                    mapMessage = mapMessage,
                    mapMessageIsError = mapMessageIsError,
                    refreshing = refreshingFriendId == selectedFriend!!.userId,
                    removing = removingFriendId == selectedFriend!!.userId,
                    onRefresh = {
                        selectedFriend?.let(::requestFriendRefresh)
                    },
                    onRoute = {
                        openGoogleMapsNavigation(
                            context = context,
                            lat = selectedFriend!!.lat,
                            lng = selectedFriend!!.lng
                        )
                    },
                    onDetails = {
                        selectedTab = "map"
                        showSheet = true
                    },
                    onRemove = {
                        selectedFriend?.let { friend ->
                            removeFriend(
                                friendUid = friend.userId,
                                friendUsername = friend.username,
                                fromMap = true
                            )
                        }
                    },
                    onClose = {
                        selectedFriend = null
                        mapMessage = ""
                    }
                )
            } else {
                if (mapMessage.isNotBlank()) {
                    FloatingMessageCard(
                        message = mapMessage,
                        isError = mapMessageIsError
                    )
                }

                guidance?.let { (title, subtitle, actionLabel) ->
                    MapGuidanceCard(
                        title = title,
                        subtitle = subtitle,
                        actionLabel = actionLabel,
                        onAction = {
                            when (actionLabel) {
                                "Profile" -> {
                                    selectedTab = "profile"
                                    showSheet = true
                                }

                                "Allow" -> {
                                    launchLocationPermissionRequest.invoke()
                                }

                                "Add friend" -> {
                                    selectedTab = "add"
                                    showSheet = true
                                }

                                "Go live" -> {
                                    updateSharingState(
                                        enabled = true,
                                        durationMinutes = 15,
                                        message = "Live sharing is on for 15 minutes."
                                    )
                                }
                            }
                        }
                    )
                }

                SharingPresetBar(
                    sharingEnabled = isSelfSharingLive,
                    sharingEndsAt = sharingEndsAt,
                    nowMillis = nowTick,
                    onPreset = { durationMinutes ->
                        updateSharingState(
                            enabled = true,
                            durationMinutes = durationMinutes,
                            message = when (durationMinutes) {
                                15 -> "Live sharing is on for 15 minutes."
                                60 -> "Live sharing is on for 1 hour."
                                else -> "Live sharing stays on until you turn it off."
                            }
                        )
                    },
                    onTurnOff = {
                        updateSharingState(
                            enabled = false,
                            message = "Live sharing turned off."
                        )
                        clearSharedLocation()
                    }
                )
            }

            LiveMapDock(
                sharingEnabled = isSelfSharingLive,
                liveModeLabel = sharingModeLabel,
                onMap = {
                    selectedTab = "map"
                    showSheet = true
                },
                onFriends = {
                    selectedTab = "friends"
                    showSheet = true
                },
                onAdd = {
                    selectedTab = "add"
                    showSheet = true
                },
                onProfile = {
                    selectedTab = "profile"
                    showSheet = true
                },
                onToggleLive = {
                    if (isSelfSharingLive) {
                        updateSharingState(
                            enabled = false,
                            message = "Live sharing turned off."
                        )
                        clearSharedLocation()
                    } else {
                        updateSharingState(
                            enabled = true,
                            message = "Live sharing stays on until you turn it off."
                        )
                    }
                }
            )
        }

        if (showSheet) {
            ModalBottomSheet(
                onDismissRequest = {
                    showSheet = false
                },
                sheetState = sheetState,
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
                contentColor = MaterialTheme.colorScheme.onSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = "FriendMap Control",
                        style = MaterialTheme.typography.headlineLarge
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = "Your live people map, requests, and profile tools in one place.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    if (selectedFriend != null) {
                        FriendMiniProfileCard(
                            user = selectedFriend!!,
                            myLocation = myLocation,
                            onCenter = {
                                centerOn(LatLng(selectedFriend!!.lat, selectedFriend!!.lng), 15f)
                                showSheet = false
                            },
                            onRoute = {
                                openGoogleMapsNavigation(
                                    context = context,
                                    lat = selectedFriend!!.lat,
                                    lng = selectedFriend!!.lng
                                )
                            },
                            onRefresh = {
                                selectedFriend?.let(::requestFriendRefresh)
                            },
                            refreshing = refreshingFriendId == selectedFriend!!.userId,
                            onClose = {
                                selectedFriend = null
                            }
                        )

                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    if (mapMessage.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (mapMessageIsError) {
                                MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                            } else {
                                MaterialTheme.colorScheme.secondaryContainer
                            }
                        ) {
                            Text(
                                text = mapMessage,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                color = if (mapMessageIsError) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                },
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }

                    ControlMenuGrid(
                        selectedTab = selectedTab,
                        liveCount = visibleFriends.size,
                        friendCount = friends.size,
                        requestCount = incomingRequests.size,
                        sharingEnabled = isSelfSharingLive,
                        onSelect = { tab -> selectedTab = tab }
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    ControlSectionHeader(
                        title = when (selectedTab) {
                            "map" -> "People on map"
                            "friends" -> "Your friends"
                            "requests" -> "Incoming requests"
                            "add" -> "Add a friend"
                            "profile" -> "Your profile"
                            else -> "FriendMap"
                        },
                        subtitle = when (selectedTab) {
                            "map" -> "See who is live right now and jump straight to them."
                            "friends" -> "Everyone you already have saved in your circle."
                            "requests" -> "Accept or decline the people who want to add you."
                            "add" -> "Search a username and send a new friend request."
                            "profile" -> "Change your name, photo, and sharing preferences."
                            else -> ""
                        }
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .wrapContentHeight()
                            .animateContentSize()
                    ) {
                        Crossfade(targetState = selectedTab, label = "sheet_tabs") { tab ->
                            when (tab) {
                                "map" -> {
                                    Column {
                                        if (visibleFriends.isEmpty()) {
                                            SectionEmptyState(
                                                title = "No friends visible right now",
                                                subtitle = "When a friend turns sharing on, they will appear here."
                                            )
                                        } else {
                                            LazyColumn(
                                                modifier = Modifier.heightIn(max = 360.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                items(visibleFriends) { friend ->
                                                    PersonRow(
                                                        user = friend,
                                                        myLocation = myLocation,
                                                        onView = {
                                                            openFriendDetails(friend)
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                "friends" -> {
                                    Column {
                                        if (friends.isEmpty()) {
                                            SectionEmptyState(
                                                title = "No friends yet",
                                                subtitle = "Search for someone by username to start building your map."
                                            )
                                        } else {
                                            LazyColumn(
                                                modifier = Modifier.heightIn(max = 360.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                items(friends) { friend ->
                                                    FriendRow(
                                                        friend = friend,
                                                        removing = removingFriendId == friend.uid,
                                                        onRemove = {
                                                            removeFriend(
                                                                friendUid = friend.uid,
                                                                friendUsername = friend.username
                                                            )
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                "requests" -> {
                                    Column {
                                        if (incomingRequests.isEmpty()) {
                                            SectionEmptyState(
                                                title = "No incoming requests",
                                                subtitle = "New friend invites will show up here."
                                            )
                                        } else {
                                            LazyColumn(
                                                modifier = Modifier.heightIn(max = 360.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                items(incomingRequests) { request ->
                                                    IncomingRequestRow(
                                                        request = request,
                                                        onAccept = {
                                                            val batch = db.batch()

                                                            val myFriendRef = db.collection("users")
                                                                .document(userId)
                                                                .collection("friends")
                                                                .document(request.fromUid)

                                                            val theirFriendRef = db.collection("users")
                                                                .document(request.fromUid)
                                                                .collection("friends")
                                                                .document(userId)

                                                            val requestRef = db.collection("friend_requests")
                                                                .document(request.requestId)

                                                            batch.set(
                                                                myFriendRef,
                                                                mapOf(
                                                                    "uid" to request.fromUid,
                                                                    "username" to request.fromUsername,
                                                                    "photoUrl" to request.fromPhotoUrl
                                                                )
                                                            )

                                                            batch.set(
                                                                theirFriendRef,
                                                                mapOf(
                                                                    "uid" to userId,
                                                                    "username" to savedUsername,
                                                                    "photoUrl" to savedPhotoUrl
                                                                )
                                                            )

                                                            batch.delete(requestRef)

                                                            batch.commit()
                                                                .addOnSuccessListener {
                                                                    friendMessage = "Friend added"
                                                                }
                                                                .addOnFailureListener {
                                                                    friendMessage = it.message ?: "Accept failed"
                                                                }
                                                        },
                                                        onDecline = {
                                                            db.collection("friend_requests")
                                                                .document(request.requestId)
                                                                .delete()
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                "add" -> {
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            OutlinedTextField(
                                                value = friendSearchInput,
                                                onValueChange = { friendSearchInput = it },
                                                label = { Text("Search username") },
                                                singleLine = true,
                                                shape = RoundedCornerShape(18.dp),
                                                colors = friendMapTextFieldColors(),
                                                modifier = Modifier.weight(1f)
                                            )

                                            Spacer(modifier = Modifier.width(8.dp))

                                            Button(
                                                onClick = {
                                                    friendMessage = ""
                                                    searchResult = null

                                                    val queryName = friendSearchInput.trim()
                                                    if (queryName.isBlank()) {
                                                        friendMessage = "Enter a username"
                                                        return@Button
                                                    }

                                                    val usernameKey = normalizeUsername(queryName)

                                                    db.collection("users")
                                                        .whereEqualTo("usernameKey", usernameKey)
                                                        .limit(1)
                                                        .get()
                                                        .addOnSuccessListener { usernameResult ->
                                                            val foundUid = usernameResult.documents
                                                                .firstOrNull()
                                                                ?.id

                                                            if (!foundUid.isNullOrBlank()) {
                                                                loadSearchResult(foundUid)
                                                            } else {
                                                                db.collection("users")
                                                                    .whereEqualTo("username", queryName)
                                                                    .limit(1)
                                                                    .get()
                                                                    .addOnSuccessListener { result ->
                                                                        val doc = result.documents.firstOrNull()
                                                                        if (doc == null) {
                                                                            friendMessage = "No user found"
                                                                        } else {
                                                                            loadSearchResult(doc.id)
                                                                        }
                                                                    }
                                                                    .addOnFailureListener { error ->
                                                                        friendMessage = readableErrorMessage(
                                                                            error,
                                                                            "Search failed"
                                                                        )
                                                                    }
                                                            }
                                                        }
                                                        .addOnFailureListener { error ->
                                                            friendMessage = readableErrorMessage(
                                                                error,
                                                                "Search failed"
                                                            )
                                                        }
                                                },
                                                shape = RoundedCornerShape(18.dp)
                                            ) {
                                                Text("Find")
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        if (searchResult != null) {
                                            SearchResultRow(
                                                user = searchResult!!,
                                                alreadyFriend = friends.any { it.uid == searchResult!!.uid },
                                                onSendRequest = {
                                                    val target = searchResult ?: return@SearchResultRow
                                                    val requestId = "${userId}_${target.uid}"

                                                    db.collection("friend_requests")
                                                        .document(requestId)
                                                        .set(
                                                            mapOf(
                                                                "fromUid" to userId,
                                                                "fromUsername" to savedUsername,
                                                                "fromPhotoUrl" to savedPhotoUrl,
                                                                "toUid" to target.uid,
                                                                "createdAt" to System.currentTimeMillis()
                                                            )
                                                        )
                                                        .addOnSuccessListener {
                                                            friendMessage = "Friend request sent"
                                                        }
                                                        .addOnFailureListener {
                                                            friendMessage = it.message ?: "Could not send request"
                                                        }
                                                }
                                            )
                                        }

                                        if (friendMessage.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(8.dp))
                                            Surface(
                                                shape = RoundedCornerShape(16.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer
                                            ) {
                                                Text(
                                                    text = friendMessage,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }
                                        }
                                    }
                                }

                                "profile" -> {
                                    Column {
                                        OutlinedTextField(
                                            value = usernameInput,
                                            onValueChange = { usernameInput = it },
                                            label = { Text("Username") },
                                            singleLine = true,
                                            shape = RoundedCornerShape(18.dp),
                                            colors = friendMapTextFieldColors(),
                                            modifier = Modifier.fillMaxWidth()
                                        )

                                        Spacer(modifier = Modifier.height(8.dp))

                                        Text(
                                            text = if (usernameInput.isBlank()) {
                                                "Unique username, 3-20 chars, letters/numbers/dots/underscores."
                                            } else {
                                                "Search name: @${normalizeUsername(usernameInput)}"
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )

                                        Spacer(modifier = Modifier.height(10.dp))

                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = {
                                                    saveMyProfile()
                                                },
                                                enabled = !savingProfile,
                                                shape = RoundedCornerShape(18.dp)
                                            ) {
                                                Text(if (savingProfile) "Saving..." else "Save")
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    photoPicker.launch(
                                                        PickVisualMediaRequest(
                                                            ActivityResultContracts.PickVisualMedia.ImageOnly
                                                        )
                                                    )
                                                },
                                                shape = RoundedCornerShape(18.dp)
                                            ) {
                                                Text("Photo")
                                            }

                                            OutlinedButton(
                                                onClick = onLogout,
                                                shape = RoundedCornerShape(18.dp)
                                            ) {
                                                Text("Logout")
                                            }
                                        }

                                        Spacer(modifier = Modifier.height(12.dp))

                                        if (profileMessage.isNotBlank()) {
                                            Surface(
                                                shape = RoundedCornerShape(18.dp),
                                                color = if (profileMessageIsError) {
                                                    MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
                                                } else {
                                                    MaterialTheme.colorScheme.secondaryContainer
                                                }
                                            ) {
                                                Text(
                                                    text = profileMessage,
                                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                                    color = if (profileMessageIsError) {
                                                        MaterialTheme.colorScheme.error
                                                    } else {
                                                        MaterialTheme.colorScheme.onSecondaryContainer
                                                    },
                                                    style = MaterialTheme.typography.bodyMedium
                                                )
                                            }

                                            Spacer(modifier = Modifier.height(12.dp))
                                        }

                                        SectionEmptyState(
                                            title = if (isSelfSharingLive) {
                                                if (isAppInForeground) "Sharing location is ON" else "Sharing pauses in background"
                                            } else {
                                                "Sharing location is OFF"
                                            },
                                            subtitle = "You can update your unique username or photo here any time."
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }
    }
}

@Composable
fun SpotlightAvatar(
    photoUrl: String,
    username: String,
    isLive: Boolean
) {
    Box(
        modifier = Modifier.size(214.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.34f),
                            Color.Transparent
                        )
                    ),
                    CircleShape
                )
        )

        Box(
            modifier = Modifier
                .size(182.dp)
                .border(
                    width = 2.dp,
                    color = Color.White.copy(alpha = 0.72f),
                    shape = CircleShape
                )
                .background(
                    Color.White.copy(alpha = 0.18f),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(152.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.secondary,
                                MaterialTheme.colorScheme.primary
                            )
                        ),
                        CircleShape
                    )
                    .padding(7.dp),
                contentAlignment = Alignment.Center
            ) {
                ProfileAvatar(
                    photoUrl = photoUrl,
                    username = username,
                    size = 138
                )
            }
        }

        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 10.dp, y = 18.dp),
            shape = RoundedCornerShape(999.dp),
            color = if (isLive) {
                MaterialTheme.colorScheme.secondary
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
            },
            shadowElevation = 12.dp
        ) {
            Text(
                text = if (isLive) "LIVE" else "PRIVATE",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                style = MaterialTheme.typography.labelLarge,
                color = if (isLive) {
                    MaterialTheme.colorScheme.onSecondary
                } else {
                    Color(0xFF171A25)
                }
            )
        }
    }
}

@Composable
fun FloatingFriendStack(
    friends: List<UserMarker>,
    modifier: Modifier = Modifier,
    onSelect: (UserMarker) -> Unit
) {
    if (friends.isEmpty()) return

    val displayFriends = friends.take(3)
    val overflowCount = (friends.size - displayFriends.size).coerceAtLeast(0)

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)),
        shadowElevation = 14.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width((displayFriends.size * 28 + 28).dp)
                    .height(42.dp)
            ) {
                displayFriends.forEachIndexed { index, friend ->
                    Box(
                        modifier = Modifier
                            .offset(x = (index * 24).dp)
                            .clickable { onSelect(friend) }
                    ) {
                        ProfileAvatar(
                            photoUrl = friend.photoUrl,
                            username = friend.username,
                            size = 42
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = if (overflowCount > 0) "+$overflowCount more live" else "Live friends",
                style = MaterialTheme.typography.labelLarge,
                color = Color(0xFF141827)
            )
        }
    }
}

@Composable
fun CircleMapAction(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .size(68.dp)
            .clip(RoundedCornerShape(24.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)),
        shadowElevation = 14.dp
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color(0xFF141827)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = Color(0xFF141827)
            )
        }
    }
}

@Composable
fun SpotlightActionCard(
    user: UserMarker,
    myLocation: LatLng,
    mapMessage: String,
    mapMessageIsError: Boolean,
    refreshing: Boolean,
    removing: Boolean,
    onRefresh: () -> Unit,
    onRoute: () -> Unit,
    onDetails: () -> Unit,
    onRemove: () -> Unit,
    onClose: () -> Unit
) {
    val distanceText = remember(
        myLocation.latitude,
        myLocation.longitude,
        user.lat,
        user.lng
    ) {
        formatDistanceMeters(
            calculateDistanceMeters(
                myLocation.latitude,
                myLocation.longitude,
                user.lat,
                user.lng
            )
        )
    }

    val status = remember(user.lastSeen) { presenceLabel(user.lastSeen) }
    val statusColors = remember(user.lastSeen) { presenceColors(user.lastSeen) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(30.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)),
        shadowElevation = 18.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp)
        ) {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tracking ${user.username}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = distanceText,
                        style = MaterialTheme.typography.headlineLarge,
                        color = Color(0xFF131722)
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = status,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClick = onClose),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
                ) {
                    Box(modifier = Modifier.padding(10.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = Color(0xFF151827)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            InfoChip(
                text = status.uppercase(Locale.getDefault()),
                containerColor = statusColors.first,
                contentColor = statusColors.second
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SpotlightActionButton(
                    modifier = Modifier.weight(1f),
                    label = if (refreshing) "Refreshing" else "Refresh",
                    icon = Icons.Rounded.Refresh,
                    enabled = !refreshing && !removing,
                    onClick = onRefresh
                )

                SpotlightActionButton(
                    modifier = Modifier.weight(1f),
                    label = "Route",
                    icon = Icons.Rounded.Directions,
                    enabled = !removing,
                    onClick = onRoute
                )

                SpotlightActionButton(
                    modifier = Modifier.weight(1f),
                    label = "Details",
                    icon = Icons.Rounded.Map,
                    filled = true,
                    enabled = !removing,
                    onClick = onDetails
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            SpotlightActionButton(
                modifier = Modifier.fillMaxWidth(),
                label = if (removing) "Removing friend" else "Remove friend",
                icon = Icons.Rounded.PersonRemove,
                enabled = !removing && !refreshing,
                onClick = onRemove
            )

            if (mapMessage.isNotBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                FloatingMessageCard(
                    message = mapMessage,
                    isError = mapMessageIsError
                )
            }
        }
    }
}

@Composable
fun SpotlightActionButton(
    modifier: Modifier = Modifier,
    label: String,
    icon: ImageVector,
    filled: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    if (filled) {
        Button(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier,
            shape = RoundedCornerShape(20.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Icon(imageVector = icon, contentDescription = label)
            Spacer(modifier = Modifier.width(6.dp))
            Text(label)
        }
    } else {
        OutlinedButton(
            onClick = onClick,
            enabled = enabled,
            modifier = modifier,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(
                1.dp,
                MaterialTheme.colorScheme.outline.copy(alpha = 0.34f)
            )
        ) {
            Icon(imageVector = icon, contentDescription = label)
            Spacer(modifier = Modifier.width(6.dp))
            Text(label)
        }
    }
}

@Composable
fun FloatingMessageCard(
    message: String,
    isError: Boolean
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = if (isError) {
            MaterialTheme.colorScheme.error.copy(alpha = 0.12f)
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.82f)
        },
        border = BorderStroke(
            1.dp,
            if (isError) {
                MaterialTheme.colorScheme.error.copy(alpha = 0.24f)
            } else {
                MaterialTheme.colorScheme.surface.copy(alpha = 0.9f)
            }
        ),
        shadowElevation = 12.dp
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
            color = if (isError) MaterialTheme.colorScheme.error else Color(0xFF151827)
        )
    }
}

@Composable
fun MapGuidanceCard(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.84f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)),
        shadowElevation = 12.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF151827)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (actionLabel.isNotBlank()) {
                Spacer(modifier = Modifier.width(12.dp))
                OutlinedButton(
                    onClick = onAction,
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

@Composable
fun SharingPresetBar(
    sharingEnabled: Boolean,
    sharingEndsAt: Long?,
    nowMillis: Long,
    onPreset: (Int?) -> Unit,
    onTurnOff: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)),
        shadowElevation = 10.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Text(
                text = if (sharingEnabled) {
                    "Live mode: ${formatSharingRemaining(sharingEndsAt, nowMillis, compact = false)}"
                } else {
                    "Quick live modes"
                },
                style = MaterialTheme.typography.titleSmall,
                color = Color(0xFF151827)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SharingPresetButton(
                    modifier = Modifier.weight(1f),
                    label = "15m",
                    selected = sharingEnabled &&
                        sharingEndsAt != null &&
                        sharingEndsAt > nowMillis &&
                        sharingEndsAt - nowMillis <= 20 * 60_000L,
                    onClick = { onPreset(15) }
                )
                SharingPresetButton(
                    modifier = Modifier.weight(1f),
                    label = "1h",
                    selected = sharingEnabled &&
                        sharingEndsAt != null &&
                        sharingEndsAt - nowMillis > 20 * 60_000L,
                    onClick = { onPreset(60) }
                )
                SharingPresetButton(
                    modifier = Modifier.weight(1f),
                    label = "Until off",
                    selected = sharingEnabled && sharingEndsAt == null,
                    onClick = { onPreset(null) }
                )
                SharingPresetButton(
                    modifier = Modifier.weight(1f),
                    label = "Stop",
                    selected = false,
                    onClick = onTurnOff
                )
            }
        }
    }
}

@Composable
fun SharingPresetButton(
    modifier: Modifier = Modifier,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            1.dp,
            if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
        ),
        colors = ButtonDefaults.outlinedButtonColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surface
            },
            contentColor = if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                Color(0xFF151827)
            }
        )
    ) {
        Text(label)
    }
}

@Composable
fun LiveMapDock(
    sharingEnabled: Boolean,
    liveModeLabel: String,
    onMap: () -> Unit,
    onFriends: () -> Unit,
    onAdd: () -> Unit,
    onProfile: () -> Unit,
    onToggleLive: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(32.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)),
        shadowElevation = 18.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            DockShortcutButton(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Map,
                label = "Map",
                onClick = onMap
            )
            DockShortcutButton(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Group,
                label = "Friends",
                onClick = onFriends
            )

            LiveDockCenterButton(
                sharingEnabled = sharingEnabled,
                liveModeLabel = liveModeLabel,
                onClick = onToggleLive
            )

            DockShortcutButton(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Add,
                label = "Add",
                onClick = onAdd
            )
            DockShortcutButton(
                modifier = Modifier.weight(1f),
                icon = Icons.Rounded.Person,
                label = "Profile",
                onClick = onProfile
            )
        }
    }
}

@Composable
fun DockShortcutButton(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .clip(RoundedCornerShape(22.dp))
                .clickable(onClick = onClick),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.62f)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = Color(0xFF171A26)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF171A26),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun LiveDockCenterButton(
    sharingEnabled: Boolean,
    liveModeLabel: String,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .padding(horizontal = 8.dp)
            .size(78.dp)
            .shadow(18.dp, CircleShape)
            .clip(CircleShape)
            .background(
                brush = if (sharingEnabled) {
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.secondary,
                            MaterialTheme.colorScheme.primary
                        )
                    )
                } else {
                    Brush.linearGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.surface
                        )
                    )
                }
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = if (sharingEnabled) "LIVE" else "GO",
                style = MaterialTheme.typography.titleMedium,
                color = if (sharingEnabled) {
                    MaterialTheme.colorScheme.onSecondary
                } else {
                    Color(0xFF121624)
                }
            )
            Text(
                text = if (sharingEnabled) liveModeLabel else "LIVE",
                style = MaterialTheme.typography.labelMedium,
                color = if (sharingEnabled) {
                    MaterialTheme.colorScheme.onSecondary
                } else {
                    Color(0xFF121624)
                }
            )
        }
    }
}

fun formatHeroTitle(raw: String): String {
    val words = raw
        .trim()
        .split(Regex("\\s+"))
        .filter { it.isNotBlank() }

    return when {
        words.isEmpty() -> "FRIEND\nMAP"
        words.size == 1 -> words.first().uppercase(Locale.getDefault())
        words.size == 2 -> words.joinToString("\n") { it.uppercase(Locale.getDefault()) }
        else -> listOf(
            words.first().uppercase(Locale.getDefault()),
            words.drop(1).joinToString(" ").uppercase(Locale.getDefault())
        ).joinToString("\n")
    }
}

@Composable
fun FriendMiniProfileCard(
    user: UserMarker,
    myLocation: LatLng,
    onCenter: () -> Unit,
    onRoute: () -> Unit,
    onRefresh: () -> Unit,
    refreshing: Boolean,
    onClose: () -> Unit
) {
    val distanceText = remember(
        myLocation.latitude,
        myLocation.longitude,
        user.lat,
        user.lng
    ) {
        formatDistanceMeters(
            calculateDistanceMeters(
                myLocation.latitude,
                myLocation.longitude,
                user.lat,
                user.lng
            )
        )
    }

    val status = remember(user.lastSeen) { presenceLabel(user.lastSeen) }
    val statusColors = remember(user.lastSeen) { presenceColors(user.lastSeen) }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.38f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProfileAvatar(
                    photoUrl = user.photoUrl,
                    username = user.username,
                    size = 60
                )

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = user.username,
                        style = MaterialTheme.typography.titleLarge
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    InfoChip(
                        text = status,
                        containerColor = statusColors.first,
                        contentColor = statusColors.second
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Text(
                        text = distanceText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TextButton(onClick = onClose) {
                    Text("Close")
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onCenter,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Center")
                }

                OutlinedButton(
                    onClick = onRefresh,
                    enabled = !refreshing,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(if (refreshing) "Refreshing..." else "Refresh")
                }

                OutlinedButton(
                    onClick = onRoute,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Route")
                }
            }
        }
    }
}

@Composable
fun ControlMenuGrid(
    selectedTab: String,
    liveCount: Int,
    friendCount: Int,
    requestCount: Int,
    sharingEnabled: Boolean,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ControlMenuButton(
                modifier = Modifier.weight(1f),
                title = "Map",
                subtitle = if (liveCount == 1) "1 person live" else "$liveCount people live",
                icon = Icons.Rounded.Map,
                badge = if (liveCount > 0) liveCount.toString() else "",
                selected = selectedTab == "map",
                onClick = { onSelect("map") }
            )
            ControlMenuButton(
                modifier = Modifier.weight(1f),
                title = "Friends",
                subtitle = if (friendCount == 1) "1 saved friend" else "$friendCount saved friends",
                icon = Icons.Rounded.Group,
                badge = if (friendCount > 0) friendCount.toString() else "",
                selected = selectedTab == "friends",
                onClick = { onSelect("friends") }
            )
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            ControlMenuButton(
                modifier = Modifier.weight(1f),
                title = "Requests",
                subtitle = if (requestCount == 0) "Nothing waiting" else "People waiting on you",
                icon = Icons.Rounded.Notifications,
                badge = if (requestCount > 0) requestCount.toString() else "",
                selected = selectedTab == "requests",
                onClick = { onSelect("requests") }
            )
            ControlMenuButton(
                modifier = Modifier.weight(1f),
                title = "Add",
                subtitle = "Search by username",
                icon = Icons.Rounded.Add,
                selected = selectedTab == "add",
                onClick = { onSelect("add") }
            )
        }

        ControlMenuButton(
            modifier = Modifier.fillMaxWidth(),
            title = "Profile",
            subtitle = if (sharingEnabled) "Live sharing is on" else "Profile and privacy settings",
            icon = Icons.Rounded.Person,
            selected = selectedTab == "profile",
            onClick = { onSelect("profile") }
        )
    }
}

@Composable
fun ControlMenuButton(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    icon: ImageVector,
    badge: String = "",
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(26.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(26.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        },
        border = BorderStroke(
            1.dp,
            if (selected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
            } else {
                MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)
            }
        ),
        shadowElevation = if (selected) 6.dp else 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surface
                    }
                ) {
                    Box(modifier = Modifier.padding(10.dp)) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            tint = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.weight(1f))

                if (badge.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = badge,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    Color(0xFF151827)
                }
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = if (selected) {
                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
            )
        }
    }
}

@Composable
fun ControlSectionHeader(
    title: String,
    subtitle: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.34f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun SearchResultRow(
    user: SearchUserItem,
    alreadyFriend: Boolean,
    onSendRequest: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileAvatar(
                photoUrl = user.photoUrl,
                username = user.username,
                size = 42
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user.username,
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(4.dp))
                InfoChip(
                    text = if (alreadyFriend) "Already added" else "Ready to add",
                    containerColor = if (alreadyFriend) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    },
                    contentColor = if (alreadyFriend) {
                        MaterialTheme.colorScheme.onSecondaryContainer
                    } else {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    }
                )
            }

            if (alreadyFriend) {
                Text(
                    text = "Added",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.labelLarge
                )
            } else {
                OutlinedButton(
                    onClick = onSendRequest,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Add")
                }
            }
        }
    }
}

@Composable
fun IncomingRequestRow(
    request: FriendRequestItem,
    onAccept: () -> Unit,
    onDecline: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProfileAvatar(
                    photoUrl = request.fromPhotoUrl,
                    username = request.fromUsername,
                    size = 42
                )

                Spacer(modifier = Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = request.fromUsername,
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    InfoChip(
                        text = "Wants to add you",
                        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onAccept,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Accept")
                }

                OutlinedButton(
                    onClick = onDecline,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Decline")
                }
            }
        }
    }
}

@Composable
fun FriendRow(
    friend: FriendInfo,
    removing: Boolean,
    onRemove: () -> Unit
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileAvatar(
                photoUrl = friend.photoUrl,
                username = friend.username,
                size = 42
            )

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = friend.username,
                    style = MaterialTheme.typography.titleSmall
                )
                Spacer(modifier = Modifier.height(4.dp))
                InfoChip(
                    text = "Saved friend",
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            OutlinedButton(
                onClick = onRemove,
                enabled = !removing,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outline.copy(alpha = 0.34f)
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.PersonRemove,
                    contentDescription = if (removing) "Removing friend" else "Remove friend"
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (removing) "Removing" else "Remove")
            }
        }
    }
}

@Composable
fun PersonRow(
    user: UserMarker,
    myLocation: LatLng,
    onView: () -> Unit
) {
    val distanceText = remember(
        myLocation.latitude,
        myLocation.longitude,
        user.lat,
        user.lng
    ) {
        formatDistanceMeters(
            calculateDistanceMeters(
                myLocation.latitude,
                myLocation.longitude,
                user.lat,
                user.lng
            )
        )
    }

    val status = remember(user.lastSeen) { presenceLabel(user.lastSeen) }
    val statusColors = remember(user.lastSeen) { presenceColors(user.lastSeen) }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileAvatar(
                photoUrl = user.photoUrl,
                username = user.username,
                size = 46
            )

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = user.username,
                    style = MaterialTheme.typography.titleMedium
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    InfoChip(
                        text = status,
                        containerColor = statusColors.first,
                        contentColor = statusColors.second
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    Text(
                        text = distanceText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = onView,
                shape = RoundedCornerShape(16.dp)
            ) {
                Text("Open")
            }
        }
    }
}

@Composable
fun friendMapTextFieldColors() = TextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.surface,
    unfocusedContainerColor = MaterialTheme.colorScheme.surface,
    disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
    focusedIndicatorColor = MaterialTheme.colorScheme.primary,
    unfocusedIndicatorColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f),
    focusedLabelColor = MaterialTheme.colorScheme.primary,
    unfocusedLabelColor = MaterialTheme.colorScheme.onSurfaceVariant,
    cursorColor = MaterialTheme.colorScheme.primary
)

@Composable
fun InfoChip(
    text: String,
    containerColor: Color,
    contentColor: Color
) {
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = containerColor
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            color = contentColor,
            style = MaterialTheme.typography.labelMedium
        )
    }
}

@Composable
fun SectionEmptyState(
    title: String,
    subtitle: String
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

fun calculateDistanceMeters(
    startLat: Double,
    startLng: Double,
    endLat: Double,
    endLng: Double
): Float {
    val results = FloatArray(1)
    Location.distanceBetween(startLat, startLng, endLat, endLng, results)
    return results[0]
}

fun formatDistanceMeters(distanceMeters: Float): String {
    return when {
        distanceMeters < 1000f -> "${distanceMeters.toInt()} m away"
        distanceMeters < 10000f -> String.format(
            Locale.getDefault(),
            "%.1f km away",
            distanceMeters / 1000f
        )
        else -> "${(distanceMeters / 1000f).toInt()} km away"
    }
}

fun isSharingActive(
    sharingEnabled: Boolean,
    sharingUntil: Long?,
    now: Long = System.currentTimeMillis()
): Boolean {
    return sharingEnabled && (sharingUntil == null || sharingUntil > now)
}

fun formatSharingRemaining(
    sharingUntil: Long?,
    now: Long = System.currentTimeMillis(),
    compact: Boolean = true
): String {
    if (sharingUntil == null) {
        return if (compact) "OPEN" else "until you turn it off"
    }

    val remainingMs = (sharingUntil - now).coerceAtLeast(0L)
    val remainingMinutes = ((remainingMs + 59_999L) / 60_000L).toInt().coerceAtLeast(1)

    return if (compact) {
        if (remainingMinutes >= 60) {
            "${(remainingMinutes + 59) / 60}H"
        } else {
            "${remainingMinutes}M"
        }
    } else {
        if (remainingMinutes >= 60) {
            "${(remainingMinutes + 59) / 60} hour${if ((remainingMinutes + 59) / 60 == 1) "" else "s"}"
        } else {
            "$remainingMinutes minute${if (remainingMinutes == 1) "" else "s"}"
        }
    }
}

fun presenceLabel(lastSeen: Long): String {
    if (lastSeen <= 0L) return "Unknown"

    val age = System.currentTimeMillis() - lastSeen
    return when {
        age <= 30_000L -> "Live now"
        age <= 2 * 60_000L -> "Just updated"
        age <= 10 * 60_000L -> "Recently active"
        else -> DateUtils.getRelativeTimeSpanString(
            lastSeen,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS,
            DateUtils.FORMAT_ABBREV_RELATIVE
        ).toString()
    }
}

fun presenceColors(lastSeen: Long): Pair<Color, Color> {
    if (lastSeen <= 0L) return Color(0xFFE1E7DA) to Color(0xFF445047)

    val age = System.currentTimeMillis() - lastSeen
    return when {
        age <= 30_000L -> Color(0xFFD7F8E3) to Color(0xFF0F6B37)
        age <= 2 * 60_000L -> Color(0xFFE6F4FF) to Color(0xFF0B57D0)
        age <= 10 * 60_000L -> Color(0xFFFFF1CC) to Color(0xFF8A5A00)
        else -> Color(0xFFF1F3F4) to Color(0xFF5F6368)
    }
}

fun openGoogleMapsNavigation(
    context: Context,
    lat: Double,
    lng: Double
) {
    val navIntent = Intent(
        Intent.ACTION_VIEW,
        Uri.parse("google.navigation:q=$lat,$lng")
    ).apply {
        setPackage("com.google.android.apps.maps")
    }

    if (navIntent.resolveActivity(context.packageManager) != null) {
        context.startActivity(navIntent)
    } else {
        val fallbackIntent = Intent(
            Intent.ACTION_VIEW,
            Uri.parse("geo:$lat,$lng?q=$lat,$lng")
        )
        if (fallbackIntent.resolveActivity(context.packageManager) != null) {
            context.startActivity(fallbackIntent)
        }
    }
}

@Composable
fun ProfileAvatar(photoUrl: String, username: String, size: Int) {
    Box(
        modifier = Modifier
            .size(size.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer)
            .border(2.dp, MaterialTheme.colorScheme.surface, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        if (photoUrl.isBlank()) {
            Text(
                text = username.take(1).uppercase(Locale.getDefault()),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        } else {
            SubcomposeAsyncImage(
                model = photoUrl,
                contentDescription = username,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape),
                contentScale = ContentScale.Crop,
                loading = {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = username.take(1).uppercase(Locale.getDefault()),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                },
                error = {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = username.take(1).uppercase(Locale.getDefault()),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            )
        }
    }
}

@Composable
fun rememberAvatarMarkerIcon(
    photoUrl: String,
    username: String,
    isMe: Boolean
): BitmapDescriptor {
    val context = LocalContext.current
    val initial = username.take(1).uppercase(Locale.getDefault())

    val fallbackIcon = remember(username, isMe) {
        createAvatarMarkerBitmap(
            photoBitmap = null,
            initial = initial,
            isMe = isMe
        )
    }

    val markerIcon by produceState(
        initialValue = fallbackIcon,
        photoUrl,
        username,
        isMe
    ) {
        if (photoUrl.isBlank()) {
            value = fallbackIcon
        } else {
            val bitmap = loadBitmapFromUrl(context, photoUrl)
            value = createAvatarMarkerBitmap(
                photoBitmap = bitmap,
                initial = initial,
                isMe = isMe
            )
        }
    }

    return markerIcon
}

suspend fun loadBitmapFromUrl(context: Context, url: String): Bitmap? {
    return try {
        val loader = ImageLoader(context)
        val request = ImageRequest.Builder(context)
            .data(url)
            .allowHardware(false)
            .build()

        when (val result = loader.execute(request)) {
            is SuccessResult -> result.drawable.toBitmap()
            else -> null
        }
    } catch (_: Exception) {
        null
    }
}

fun createAvatarMarkerBitmap(
    photoBitmap: Bitmap?,
    initial: String,
    isMe: Boolean
): BitmapDescriptor {
    val width = 140
    val height = 140
    val centerX = width / 2f
    val centerY = height / 2f
    val outerRadius = 52f
    val innerRadius = 44f

    val output = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(output)

    val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = if (isMe) android.graphics.Color.parseColor("#14695C")
        else android.graphics.Color.WHITE
    }

    canvas.drawCircle(centerX, centerY, outerRadius, outerPaint)

    if (photoBitmap != null) {
        val square = cropCenterSquare(photoBitmap)
        val scaled = Bitmap.createScaledBitmap(
            square,
            (innerRadius * 2).toInt(),
            (innerRadius * 2).toInt(),
            true
        )

        val avatarShader = BitmapShader(
            scaled,
            Shader.TileMode.CLAMP,
            Shader.TileMode.CLAMP
        )

        val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = avatarShader
        }

        canvas.drawCircle(centerX, centerY, innerRadius, imagePaint)
    } else {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isMe) android.graphics.Color.parseColor("#14695C")
            else android.graphics.Color.parseColor("#DDE7DE")
        }

        canvas.drawCircle(centerX, centerY, innerRadius, bgPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isMe) android.graphics.Color.WHITE else android.graphics.Color.BLACK
            textSize = 38f
            textAlign = Paint.Align.CENTER
            isFakeBoldText = true
        }

        val y = centerY - ((textPaint.descent() + textPaint.ascent()) / 2)
        canvas.drawText(initial, centerX, y, textPaint)
    }

    return BitmapDescriptorFactory.fromBitmap(output)
}

fun cropCenterSquare(bitmap: Bitmap): Bitmap {
    val size = minOf(bitmap.width, bitmap.height)
    val x = (bitmap.width - size) / 2
    val y = (bitmap.height - size) / 2
    return Bitmap.createBitmap(bitmap, x, y, size, size)
}
