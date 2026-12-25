package com.example.game.cloud

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.R
import com.example.game.EggMarketCatalog
import com.example.game.LeaderboardEntryUi
import com.example.game.MetaState
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = Firebase.auth.currentUser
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

    val jsonString = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }.toString()

    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

@Keep
@IgnoreExtraProperties
data class PlayerProfile(
    val userId: String = "",
    val displayName: String = "Fighter",
    val coins: Long = 220L,
    val unlockedBreedIds: List<String> = listOf("pula"),
    val breedStars: Map<String, Long> = mapOf("pula" to 1L),
    val selectedP1BreedId: String = "pula",
    val selectedP2BreedId: String = "ginto",
    val selectedArenaId: String = "sunset",
    val totalWins: Long = 0L,
    val onlineWins: Long = 0L,
    val onlineLosses: Long = 0L,
    val eggsHatched: Long = 0L,
    val eggPityCount: Long = 0L,
    val playroomGameId: String = "",
    val roomCode: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

class PlayerRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun sanitizeArena(id: String): String =
        if (id in listOf("sunset", "bamboo", "cyber")) id else "sunset"

    private fun sanitizeStars(meta: MetaState): Map<String, Long> =
        meta.breedStars.entries
            .take(32)
            .associate { it.key to it.value.toLong().coerceIn(1L, EggMarketCatalog.MAX_STAR.toLong()) }

    suspend fun loadOrCreateProfile(fallbackMeta: MetaState): Result<PlayerProfile> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val displayName = (auth.currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Fighter").take(60)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snap = docRef.get().await()
            if (snap.exists()) {
                val loaded = snap.toObject(PlayerProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (loaded != null) {
                    Result.success(loaded)
                } else {
                    Result.failure(IllegalStateException("Could not decode PlayerProfile"))
                }
            } else {
                val safeBreeds = (fallbackMeta.unlockedBreedIds + "pula").take(32)
                val safeStars = sanitizeStars(fallbackMeta)
                val safeArena = sanitizeArena(fallbackMeta.selectedArenaId)
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to displayName,
                    "coins" to fallbackMeta.coins.toLong().coerceIn(0L, 10_000_000L),
                    "unlockedBreedIds" to safeBreeds,
                    "breedStars" to safeStars,
                    "selectedP1BreedId" to fallbackMeta.selectedP1BreedId.take(40),
                    "selectedP2BreedId" to fallbackMeta.selectedP2BreedId.take(40),
                    "selectedArenaId" to safeArena,
                    "totalWins" to fallbackMeta.totalWins.toLong().coerceIn(0L, 1_000_000L),
                    "onlineWins" to fallbackMeta.onlineWins.toLong().coerceIn(0L, 1_000_000L),
                    "onlineLosses" to fallbackMeta.onlineLosses.toLong().coerceIn(0L, 1_000_000L),
                    "eggsHatched" to fallbackMeta.eggsHatched.toLong().coerceIn(0L, 1_000_000L),
                    "eggPityCount" to fallbackMeta.eggPityCount.toLong().coerceIn(0L, 50L),
                    "playroomGameId" to fallbackMeta.playroomGameId.take(120),
                    "roomCode" to fallbackMeta.roomCode.take(8),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
                Result.success(
                    PlayerProfile(
                        userId = uid,
                        displayName = displayName,
                        coins = fallbackMeta.coins.toLong(),
                        unlockedBreedIds = safeBreeds,
                        breedStars = safeStars,
                        selectedP1BreedId = fallbackMeta.selectedP1BreedId,
                        selectedP2BreedId = fallbackMeta.selectedP2BreedId,
                        selectedArenaId = safeArena,
                        totalWins = fallbackMeta.totalWins.toLong(),
                        onlineWins = fallbackMeta.onlineWins.toLong(),
                        onlineLosses = fallbackMeta.onlineLosses.toLong(),
                        eggsHatched = fallbackMeta.eggsHatched.toLong(),
                        eggPityCount = fallbackMeta.eggPityCount.toLong(),
                        playroomGameId = fallbackMeta.playroomGameId,
                        roomCode = fallbackMeta.roomCode
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, docPath)
            Result.failure(e)
        }
    }

    suspend fun syncMeta(meta: MetaState, displayName: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val safeName = displayName.ifBlank { "Fighter" }.take(60)
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val safeBreeds = (meta.unlockedBreedIds + "pula").take(32)
            val updateMap = mapOf(
                "displayName" to safeName,
                "coins" to meta.coins.toLong().coerceIn(0L, 10_000_000L),
                "unlockedBreedIds" to safeBreeds,
                "breedStars" to sanitizeStars(meta),
                "selectedP1BreedId" to meta.selectedP1BreedId.take(40),
                "selectedP2BreedId" to meta.selectedP2BreedId.take(40),
                "selectedArenaId" to sanitizeArena(meta.selectedArenaId),
                "totalWins" to meta.totalWins.toLong().coerceIn(0L, 1_000_000L),
                "onlineWins" to meta.onlineWins.toLong().coerceIn(0L, 1_000_000L),
                "onlineLosses" to meta.onlineLosses.toLong().coerceIn(0L, 1_000_000L),
                "eggsHatched" to meta.eggsHatched.toLong().coerceIn(0L, 1_000_000L),
                "eggPityCount" to meta.eggPityCount.toLong().coerceIn(0L, 50L),
                "playroomGameId" to meta.playroomGameId.take(120),
                "roomCode" to meta.roomCode.take(8),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.update(updateMap).await()
            // Keep public leaderboard entry fresh in sync
            publishLeaderboard(meta, safeName)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun publishLeaderboard(meta: MetaState, displayName: String): Result<Unit> {
        var docPath = "leaderboard/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("leaderboard").document(uid)
            docPath = ref.path
            val data = mapOf(
                "userId" to uid,
                "displayName" to displayName.ifBlank { "Fighter" }.take(60),
                "trophies" to meta.trophies().toLong().coerceIn(0L, 10_000_000L),
                "onlineWins" to meta.onlineWins.toLong().coerceIn(0L, 1_000_000L),
                "totalWins" to meta.totalWins.toLong().coerceIn(0L, 1_000_000L),
                "favoriteBreedId" to meta.selectedP1BreedId.take(40),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(data).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun fetchTopLeaderboard(limit: Long = 20): Result<List<LeaderboardEntryUi>> {
        return try {
            requireUserId()
            val snap = db.collection("leaderboard")
                .orderBy("trophies", Query.Direction.DESCENDING)
                .limit(limit)
                .get()
                .await()
            val list = snap.documents.mapIndexed { idx, doc ->
                LeaderboardEntryUi(
                    rank = idx + 1,
                    userId = doc.getString("userId") ?: doc.id,
                    displayName = doc.getString("displayName") ?: "Fighter",
                    trophies = (doc.getLong("trophies") ?: 0L).toInt(),
                    onlineWins = (doc.getLong("onlineWins") ?: 0L).toInt(),
                    totalWins = (doc.getLong("totalWins") ?: 0L).toInt(),
                    favoriteBreedId = doc.getString("favoriteBreedId") ?: "pula"
                )
            }
            Result.success(list)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "leaderboard")
            Result.failure(e)
        }
    }
}
