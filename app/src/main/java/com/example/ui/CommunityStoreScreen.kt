package com.example.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Login
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.StoreItem
import com.example.model.AssetKind
import com.example.model.CustomAsset
import com.example.ui.theme.PaintCobalt
import com.example.ui.theme.PaintCrimson
import com.example.ui.theme.PaintLeaf
import com.example.ui.theme.PaintSunshine
import com.example.ui.theme.PaintViolet
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.UUID

private tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

private enum class StoreSortMode(val label: String) {
    TOP_LIKED("Top Liked"),
    MOST_DOWNLOADED("Popular"),
    NEWEST("Newest")
}

private sealed interface StoreFeedState {
    data object Loading : StoreFeedState
    data class Success(val items: List<StoreItem>) : StoreFeedState
    data class Error(val message: String) : StoreFeedState
}

@Composable
fun CommunityStoreScreen(
    vm: PaintCraftViewModel,
    onBack: () -> Unit,
    onOpenStudio: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            attemptSilentGoogleSignIn(context, credentialManager, scope) {
                currentUser = Firebase.auth.currentUser
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(16.dp)
            .navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.testTag("store_back_button")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("Creation Store", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "Publish & download blocks, creatures, items & skins",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (currentUser != null) {
                IconButton(
                    onClick = {
                        scope.launch {
                            withContext(NonCancellable) {
                                try {
                                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                                } catch (e: Exception) {
                                    Log.w("Auth", "Clear credential failed: ${e.message}")
                                } finally {
                                    Firebase.auth.signOut()
                                }
                            }
                        }
                    },
                    modifier = Modifier.testTag("store_signout_button")
                ) {
                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Sign out")
                }
            }
        }

        val user = currentUser
        if (user == null) {
            StoreAuthGateCard(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onSignedIn = { currentUser = Firebase.auth.currentUser }
            )
        } else {
            key(user.uid) {
                AuthenticatedStoreContent(
                    uid = user.uid,
                    vm = vm,
                    onOpenStudio = onOpenStudio
                )
            }
        }
    }
}

@Composable
private fun StoreAuthGateCard(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSignedIn: () -> Unit
) {
    var isLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SketchCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SwatchBox(color = PaintViolet, size = 44.dp) {
                    Icon(Icons.Filled.Storefront, contentDescription = null, tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Sign in to Creation Store", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Publish your Paint Studio creations, give likes, and download skins, blocks & creatures from other painters.",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            authError?.let { msg ->
                Spacer(modifier = Modifier.height(10.dp))
                Text(msg, color = PaintCrimson, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            }

            Spacer(modifier = Modifier.height(14.dp))
            SketchButton(
                text = if (isLoading) "Signing in..." else "Sign in with Google",
                onClick = {
                    if (!isLoading) {
                        isLoading = true
                        authError = null
                        launchInteractiveGoogleSignIn(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onSuccess = {
                                isLoading = false
                                onSignedIn()
                            },
                            onCancelled = {
                                isLoading = false
                            },
                            onError = { err ->
                                isLoading = false
                                authError = err
                            }
                        )
                    }
                },
                tag = "store_google_signin_button",
                containerColor = PaintCobalt,
                modifier = Modifier.fillMaxWidth(),
                leadingIcon = {
                    if (isLoading) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                    } else {
                        Icon(Icons.Filled.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedStoreContent(
    uid: String,
    vm: PaintCraftViewModel,
    onOpenStudio: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val localAssets by vm.customAssetsState.collectAsStateWithLifecycle()
    val opts by vm.optionsState.collectAsStateWithLifecycle()

    val feedFlow = remember(uid) {
        vm.storeRepo.observePublishedItems()
            .map<List<StoreItem>, StoreFeedState> { StoreFeedState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                emit(StoreFeedState.Error(root.message ?: "Could not load store creations"))
            }
    }
    val feedState by feedFlow.collectAsStateWithLifecycle(initialValue = StoreFeedState.Loading)

    val likedFlow = remember(uid) {
        vm.storeRepo.observeUserLikedIds(uid)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptySet())
            }
    }
    val likedIds by likedFlow.collectAsStateWithLifecycle(initialValue = emptySet())

    var filterKind by remember { mutableStateOf<AssetKind?>(null) }
    var sortMode by remember { mutableStateOf(StoreSortMode.TOP_LIKED) }
    var searchQuery by remember { mutableStateOf("") }
    var bannerMsg by remember { mutableStateOf<String?>(null) }
    var showPublishDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Publish CTA Bar
        SketchCard(containerColor = MaterialTheme.colorScheme.secondaryContainer, contentPadding = PaddingValues(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Share Your Art", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "${localAssets.size} custom creations + active skin ready",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                SketchButton(
                    text = "Publish",
                    onClick = { showPublishDialog = true },
                    tag = "store_open_publish_button",
                    containerColor = PaintLeaf,
                    leadingIcon = { Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp)) }
                )
            }
        }

        AnimatedVisibility(visible = bannerMsg != null, enter = fadeIn(), exit = fadeOut()) {
            bannerMsg?.let { msg ->
                SketchCard(containerColor = PaintSunshine.copy(alpha = 0.28f), contentPadding = PaddingValues(12.dp)) {
                    Text(msg, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Search + Filters + Sort
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            label = { Text("Search blocks, skins, creatures...") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("store_search_input")
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SketchChip(text = "All", selected = filterKind == null, onClick = { filterKind = null }, selectedColor = PaintCobalt)
            AssetKind.entries.forEach { kind ->
                SketchChip(
                    text = kind.label,
                    selected = filterKind == kind,
                    onClick = { filterKind = kind },
                    tag = "store_filter_${kind.name.lowercase()}",
                    selectedColor = PaintCobalt
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StoreSortMode.entries.forEach { mode ->
                SketchChip(
                    text = mode.label,
                    selected = sortMode == mode,
                    onClick = { sortMode = mode },
                    selectedColor = PaintViolet
                )
            }
        }

        when (val state = feedState) {
            is StoreFeedState.Loading -> {
                SketchCard {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        CircularProgressIndicator(modifier = Modifier.size(26.dp))
                        Text("Loading community creations...", style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
            is StoreFeedState.Error -> {
                SketchCard(containerColor = PaintCrimson.copy(alpha = 0.14f)) {
                    Text("Store Error", style = MaterialTheme.typography.titleMedium, color = PaintCrimson)
                    Text(state.message, style = MaterialTheme.typography.bodyMedium)
                }
            }
            is StoreFeedState.Success -> {
                val filtered = state.items
                    .filter { item ->
                        (filterKind == null || item.parsedKind() == filterKind) &&
                            (searchQuery.isBlank() ||
                                item.name.contains(searchQuery, ignoreCase = true) ||
                                item.authorName.contains(searchQuery, ignoreCase = true) ||
                                item.description.contains(searchQuery, ignoreCase = true))
                    }
                    .let { list ->
                        when (sortMode) {
                            StoreSortMode.TOP_LIKED -> list.sortedByDescending { it.likesCount }
                            StoreSortMode.MOST_DOWNLOADED -> list.sortedByDescending { it.downloadsCount }
                            StoreSortMode.NEWEST -> list.sortedByDescending { it.createdAt?.seconds ?: 0L }
                        }
                    }

                if (filtered.isEmpty()) {
                    SketchCard {
                        Text(
                            "No creations match yet. Be the first to paint & publish one!",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        SketchButton(text = "Open Paint Studio", onClick = onOpenStudio, containerColor = PaintCobalt)
                    }
                } else {
                    filtered.forEach { item ->
                        val isLiked = item.id in likedIds
                        val isMine = item.authorId == uid
                        SketchCard(contentPadding = PaddingValues(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                PixelGridPreview(pixels = item.pixelsAsIntList(), modifier = Modifier.size(56.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        item.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        "${item.parsedKind().label} • by ${item.authorName}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    if (item.description.isNotBlank()) {
                                        Text(
                                            item.description,
                                            style = MaterialTheme.typography.bodyMedium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SketchButton(
                                    text = "${item.likesCount}",
                                    onClick = {
                                        scope.launch {
                                            val res = vm.storeRepo.toggleLike(item.id, isLiked)
                                            if (res.isFailure) {
                                                bannerMsg = "Like failed: ${res.exceptionOrNull()?.localizedMessage ?: "error"}"
                                            }
                                        }
                                    },
                                    tag = "store_like_${item.id}",
                                    containerColor = if (isLiked) PaintCrimson else MaterialTheme.colorScheme.surface,
                                    contentColor = if (isLiked) Color.White else MaterialTheme.colorScheme.onSurface,
                                    leadingIcon = {
                                        Icon(
                                            if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                            contentDescription = "Like",
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                )
                                SketchButton(
                                    text = "Download (${item.downloadsCount})",
                                    onClick = {
                                        scope.launch {
                                            val res = vm.importStoreItemToGame(item)
                                            bannerMsg = res.getOrElse {
                                                "Download failed: ${it.localizedMessage ?: "error"}"
                                            }
                                        }
                                    },
                                    tag = "store_download_${item.id}",
                                    containerColor = PaintLeaf,
                                    modifier = Modifier.weight(1f),
                                    leadingIcon = {
                                        Icon(Icons.Filled.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                                    }
                                )
                                if (isMine) {
                                    IconButton(
                                        onClick = {
                                            scope.launch {
                                                val res = vm.storeRepo.deleteListing(item.id)
                                                bannerMsg = if (res.isSuccess) "Removed '${item.name}' from Store."
                                                else "Delete failed."
                                            }
                                        }
                                    ) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete listing", tint = PaintCrimson)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPublishDialog) {
        var selectedAsset by remember { mutableStateOf<CustomAsset?>(localAssets.firstOrNull()) }
        var publishDesc by remember { mutableStateOf("Hand-painted in PaintCraft!") }
        var isPublishing by remember { mutableStateOf(false) }

        val activeSkinCandidate = remember(opts.playerSkinPixels, opts.playerName) {
            CustomAsset(
                id = UUID.randomUUID().toString(),
                runtimeId = 700,
                name = "${opts.playerName}'s Skin",
                kind = AssetKind.SKIN,
                pixelsArgb = opts.playerSkinPixels,
                accentColorHex = ((opts.playerSkinPixels.firstOrNull() ?: 0xFFFFFFFF.toInt()).toLong() and 0xFFFFFFFFL)
            )
        }
        val candidates = remember(localAssets, activeSkinCandidate) {
            listOf(activeSkinCandidate) + localAssets
        }

        AlertDialog(
            onDismissRequest = { if (!isPublishing) showPublishDialog = false },
            title = { Text("Publish to Creation Store") },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Pick one of your painted assets or current skin:", style = MaterialTheme.typography.bodyMedium)
                    candidates.forEach { asset ->
                        val picked = selectedAsset?.id == asset.id
                        SketchChip(
                            text = "${asset.name} (${asset.kind.label})",
                            selected = picked,
                            onClick = { selectedAsset = asset },
                            selectedColor = PaintCobalt,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = publishDesc,
                        onValueChange = { publishDesc = it.take(180) },
                        label = { Text("Description") },
                        maxLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                SketchButton(
                    text = if (isPublishing) "Publishing..." else "Publish Now",
                    onClick = {
                        val target = selectedAsset ?: activeSkinCandidate
                        if (!isPublishing) {
                            isPublishing = true
                            scope.launch {
                                val res = vm.publishCustomAssetToStore(target, publishDesc)
                                isPublishing = false
                                showPublishDialog = false
                                bannerMsg = if (res.isSuccess) {
                                    "Published '${target.name}' to the Creation Store!"
                                } else {
                                    "Publish error: ${res.exceptionOrNull()?.localizedMessage ?: "unknown"}"
                                }
                            }
                        }
                    },
                    tag = "store_confirm_publish_button",
                    containerColor = PaintLeaf
                )
            },
            dismissButton = {
                TextButton(onClick = { if (!isPublishing) showPublishDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun PixelGridPreview(pixels: List<Int>, modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFFF1F5F9))
            .border(2.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp))
    ) {
        val cw = size.width / 16f
        val ch = size.height / 16f
        for (y in 0 until 16) {
            for (x in 0 until 16) {
                val c = pixels.getOrNull(y * 16 + x) ?: 0
                if ((c ushr 24) > 8) {
                    drawRect(Color(c), Offset(x * cw, y * ch), Size(cw + 0.5f, ch + 0.5f))
                }
            }
        }
    }
}

private fun attemptSilentGoogleSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSuccess: () -> Unit
) {
    val activity = context.findActivity() ?: return
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder().addCredentialOption(googleIdOption).build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onSuccess()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }
}

private fun launchInteractiveGoogleSignIn(
    context: Context,
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onSuccess: () -> Unit,
    onCancelled: () -> Unit,
    onError: (String) -> Unit
) {
    val activity = context.findActivity() ?: run {
        onError("Unable to open Google Sign-In without an Activity.")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onError("Google Sign-In client configuration missing.")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder().addCredentialOption(signInOption).build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onSuccess()
            } else {
                onError("Unexpected credential type.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In cancelled or dismissed: ${e.message}", e)
            onCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onError(e.localizedMessage ?: "Sign in failed")
        }
    }
}
