package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.example.model.AssetKind
import com.example.model.CreatureBehavior
import com.example.model.CreatureShape
import com.example.model.CustomAsset
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val auth = FirebaseAuth.getInstance()
    val currentUser = auth.currentUser

    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class StoreItem(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val name: String = "",
    val description: String = "",
    val kind: String = AssetKind.BLOCK.name,
    val published: Boolean = true,
    val pixelsArgb: List<Long> = emptyList(),
    val accentColorHex: Long = 0xFF2563EB,
    val hardness: Double = 1.4,
    val emitsLight: Boolean = false,
    val powerTier: Long = 3L,
    val attackDamage: Double = 9.0,
    val creatureShape: String = CreatureShape.QUADRUPED.name,
    val creatureBehavior: String = CreatureBehavior.TAMEABLE.name,
    val maxHealth: Double = 24.0,
    val likesCount: Long = 0L,
    val downloadsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun parsedKind(): AssetKind =
        enumValues<AssetKind>().firstOrNull { it.name == kind } ?: AssetKind.BLOCK

    fun parsedShape(): CreatureShape =
        enumValues<CreatureShape>().firstOrNull { it.name == creatureShape } ?: CreatureShape.QUADRUPED

    fun parsedBehavior(): CreatureBehavior =
        enumValues<CreatureBehavior>().firstOrNull { it.name == creatureBehavior } ?: CreatureBehavior.TAMEABLE

    fun pixelsAsIntList(): List<Int> = if (pixelsArgb.size == 256) {
        pixelsArgb.map { it.toInt() }
    } else {
        List(256) { idx -> pixelsArgb.getOrNull(idx)?.toInt() ?: accentColorHex.toInt() }
    }
}

class CommunityStoreRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google para usar la Tienda de Creaciones.")
    }

    fun observePublishedItems(): Flow<List<StoreItem>> = flow {
        val uid = requireUserId()
        val path = "store_items"
        emitAll(
            db.collection(path)
                .whereEqualTo("published", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(StoreItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.likesCount }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeUserLikedIds(uid: String): Flow<Set<String>> = flow {
        val currentUid = requireUserId()
        require(uid == currentUid) { "User ID mismatch" }
        val path = "users/$uid/liked_items"
        emitAll(
            db.collection("users").document(uid).collection("liked_items")
                .snapshots()
                .map { snapshot -> snapshot.documents.map { it.id }.toSet() }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun publishAsset(
        asset: CustomAsset,
        authorName: String,
        description: String
    ): Result<String> {
        var docPath = "store_items"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("store_items").document()
            docPath = docRef.path

            val safePixels = if (asset.pixelsArgb.size == 256) {
                asset.pixelsArgb.map { it.toLong() }
            } else {
                List(256) { idx -> (asset.pixelsArgb.getOrNull(idx) ?: asset.accentColorHex.toInt()).toLong() }
            }
            val validKind = asset.kind.name
            val validShape = asset.creatureShape.name
            val validBehavior = asset.creatureBehavior.name

            val payload = mapOf(
                "authorId" to uid,
                "authorName" to authorName.trim().ifBlank { "Painter" }.take(40),
                "name" to asset.name.trim().ifBlank { "Custom ${asset.kind.label}" }.take(50),
                "description" to description.trim().take(180),
                "kind" to validKind,
                "published" to true,
                "pixelsArgb" to safePixels,
                "accentColorHex" to asset.accentColorHex,
                "hardness" to asset.hardness.toDouble().coerceIn(0.2, 10.0),
                "emitsLight" to asset.emitsLight,
                "powerTier" to asset.powerTier.coerceIn(1, 9),
                "attackDamage" to asset.attackDamage.toDouble().coerceIn(1.0, 40.0),
                "creatureShape" to validShape,
                "creatureBehavior" to validBehavior,
                "maxHealth" to asset.maxHealth.toDouble().coerceIn(5.0, 200.0),
                "likesCount" to 0,
                "downloadsCount" to 0,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(itemId: String, currentlyLiked: Boolean): Result<Unit> {
        var docPath = "store_items/$itemId"
        return try {
            val uid = requireUserId()
            require(itemId.isNotBlank()) { "Store item ID required" }
            val itemRef = db.collection("store_items").document(itemId)
            val likeRef = db.collection("users").document(uid).collection("liked_items").document(itemId)
            docPath = itemRef.path

            val batch = db.batch()
            if (!currentlyLiked) {
                batch.set(
                    likeRef,
                    mapOf(
                        "userId" to uid,
                        "itemId" to itemId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.update(
                    itemRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.delete(likeRef)
                batch.update(
                    itemRef,
                    mapOf(
                        "likesCount" to FieldValue.increment(-1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordDownload(itemId: String): Result<Unit> {
        val docPath = "store_items/$itemId"
        return try {
            requireUserId()
            require(itemId.isNotBlank()) { "Store item ID required" }
            db.collection("store_items").document(itemId)
                .update(
                    mapOf(
                        "downloadsCount" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteListing(itemId: String): Result<Unit> {
        val docPath = "store_items/$itemId"
        return try {
            requireUserId()
            require(itemId.isNotBlank()) { "Store item ID required" }
            db.collection("store_items").document(itemId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
