package com.example.game.cloud

import android.content.Context
import com.example.R
import com.example.game.NetCombatEvent
import com.example.game.NetFighterState
import com.example.game.PvpRoomSummary
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

/**
 * Real-time 1v1 PvP room repository backed by Firestore /rooms/{roomCode}.
 */
class PvpRoomRepository(private val db: FirebaseFirestore) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUid(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Sign in with Google to use real-time Online PvP.")

    private fun generateCode(): String {
        val letters = "ABCDEFGHJKLMNPQRSTUVWXYZ"
        return (1..4).map { letters[Random.nextInt(letters.length)] }.joinToString("")
    }

    suspend fun createRoom(hostName: String, breedId: String, arenaId: String): Result<PvpRoomSummary> {
        val code = generateCode()
        val safeArena = if (arenaId in listOf("sunset", "bamboo", "cyber")) arenaId else "sunset"
        return try {
            val uid = requireUid()
            val safeName = hostName.ifBlank { "Fighter" }.take(60)
            val data = mapOf(
                "roomCode" to code,
                "hostUid" to uid,
                "hostName" to safeName,
                "hostBreedId" to breedId.take(40),
                "guestUid" to "",
                "guestName" to "",
                "guestBreedId" to "",
                "arenaId" to safeArena,
                "status" to "waiting",
                "winnerUid" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("rooms").document(code).set(data).await()
            Result.success(
                PvpRoomSummary(
                    roomCode = code,
                    hostUid = uid,
                    hostName = safeName,
                    hostBreedId = breedId,
                    arenaId = safeArena,
                    status = "waiting"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "rooms/$code")
            Result.failure(e)
        }
    }

    suspend fun joinRoom(rawCode: String, guestName: String, breedId: String): Result<PvpRoomSummary> {
        val code = rawCode.trim().uppercase().filter { it in 'A'..'Z' }.take(4)
        if (code.length != 4) return Result.failure(IllegalArgumentException("Enter a 4-letter Room Code."))
        return try {
            val uid = requireUid()
            val ref = db.collection("rooms").document(code)
            val snap = ref.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("Room $code not found."))
            }
            val summary = snap.toRoomSummary()
            if (summary.hostUid == uid) {
                return Result.success(summary)
            }
            if (summary.status != "waiting" || summary.guestUid.isNotBlank()) {
                return Result.failure(IllegalStateException("Room $code is already full or finished."))
            }
            val safeName = guestName.ifBlank { "Challenger" }.take(60)
            ref.update(
                mapOf(
                    "guestUid" to uid,
                    "guestName" to safeName,
                    "guestBreedId" to breedId.take(40),
                    "status" to "active",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(
                summary.copy(
                    guestUid = uid,
                    guestName = safeName,
                    guestBreedId = breedId,
                    status = "active"
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "rooms/$code")
            Result.failure(e)
        }
    }

    /**
     * Real-time matchmaking queue backed by Firestore /rooms.
     * Atomically claims an open waiting room from another real player using a transaction;
     * otherwise creates a waiting room and returns Pair(room, isHost = true) so the player
     * waits until another real challenger joins.
     */
    suspend fun findOrCreateMatch(
        playerName: String,
        breedId: String,
        arenaId: String
    ): Result<Pair<PvpRoomSummary, Boolean>> {
        return try {
            val uid = requireUid()
            val safeName = playerName.ifBlank { "Challenger" }.take(60)
            val safeBreed = breedId.take(40)
            val nowMs = System.currentTimeMillis()
            val maxAgeMs = 15L * 60L * 1000L

            val querySnap = db.collection("rooms")
                .whereEqualTo("status", "waiting")
                .limit(15)
                .get()
                .await()

            val candidates = querySnap.documents
                .filter { doc ->
                    val hostUid = doc.getString("hostUid") ?: ""
                    val guestUid = doc.getString("guestUid") ?: ""
                    val updatedMs = doc.getTimestamp("updatedAt")?.toDate()?.time ?: nowMs
                    hostUid.isNotBlank() && hostUid != uid && guestUid.isBlank() && (nowMs - updatedMs) <= maxAgeMs
                }

            for (doc in candidates) {
                val ref = doc.reference
                val claimed = try {
                    db.runTransaction { tx ->
                        val fresh = tx.get(ref)
                        if (!fresh.exists()) return@runTransaction null
                        val status = fresh.getString("status") ?: ""
                        val hostUid = fresh.getString("hostUid") ?: ""
                        val guestUid = fresh.getString("guestUid") ?: ""
                        if (status != "waiting" || hostUid == uid || guestUid.isNotBlank()) {
                            return@runTransaction null
                        }
                        tx.update(
                            ref,
                            mapOf(
                                "guestUid" to uid,
                                "guestName" to safeName,
                                "guestBreedId" to safeBreed,
                                "status" to "active",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        fresh.toRoomSummary().copy(
                            guestUid = uid,
                            guestName = safeName,
                            guestBreedId = safeBreed,
                            status = "active"
                        )
                    }.await()
                } catch (_: Exception) {
                    null
                }
                if (claimed != null) {
                    return Result.success(claimed to false)
                }
            }

            // No compatible waiting player found — enter the live matchmaking queue by hosting
            createRoom(safeName, safeBreed, arenaId).map { it to true }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, "rooms")
            Result.failure(e)
        }
    }

    fun observeRoom(
        roomCode: String,
        isHost: Boolean,
        onRoomUpdate: (PvpRoomSummary, NetFighterState?, NetCombatEvent?) -> Unit
    ): ListenerRegistration {
        return db.collection("rooms").document(roomCode)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null || !snap.exists()) return@addSnapshotListener
                val summary = snap.toRoomSummary()
                val remoteStateKey = if (isHost) "guestState" else "hostState"
                val remoteEventKey = if (isHost) "guestEvent" else "hostEvent"
                val remoteState = (snap.get(remoteStateKey) as? Map<*, *>)?.toNetState()
                val remoteEvent = (snap.get(remoteEventKey) as? Map<*, *>)?.toNetEvent()
                onRoomUpdate(summary, remoteState, remoteEvent)
            }
    }

    fun observeOpenRooms(onRooms: (List<PvpRoomSummary>) -> Unit): ListenerRegistration {
        return db.collection("rooms")
            .whereEqualTo("status", "waiting")
            .limit(12)
            .addSnapshotListener { snap, err ->
                if (err != null || snap == null) return@addSnapshotListener
                val rooms = snap.documents.map { it.toRoomSummary() }
                onRooms(rooms)
            }
    }

    suspend fun pushLocalUpdate(
        roomCode: String,
        isHost: Boolean,
        state: NetFighterState,
        event: NetCombatEvent?
    ) {
        try {
            val stateKey = if (isHost) "hostState" else "guestState"
            val eventKey = if (isHost) "hostEvent" else "guestEvent"
            val payload = mutableMapOf<String, Any>(
                stateKey to mapOf(
                    "x" to state.x.toDouble(),
                    "y" to state.y.toDouble(),
                    "z" to state.z.toDouble(),
                    "yaw" to state.yaw.toDouble(),
                    "hp" to state.hp.toDouble(),
                    "hype" to state.hype.toDouble(),
                    "action" to state.action,
                    "rounds" to state.rounds.toLong(),
                    "seq" to state.seq
                ),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (event != null) {
                payload[eventKey] = mapOf(
                    "type" to event.type,
                    "damage" to event.damage.toDouble(),
                    "seq" to event.seq
                )
            }
            db.collection("rooms").document(roomCode).update(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Transient packet drops are smoothed by next sync tick
        }
    }

    suspend fun finishRoom(roomCode: String, winnerUid: String) {
        try {
            db.collection("rooms").document(roomCode).update(
                mapOf(
                    "status" to "finished",
                    "winnerUid" to winnerUid.take(128),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (_: Exception) {
        }
    }

    suspend fun deleteRoom(roomCode: String) {
        try {
            db.collection("rooms").document(roomCode).delete().await()
        } catch (_: Exception) {
        }
    }

    private fun DocumentSnapshot.toRoomSummary(): PvpRoomSummary = PvpRoomSummary(
        roomCode = getString("roomCode") ?: id,
        hostUid = getString("hostUid") ?: "",
        hostName = getString("hostName") ?: "Host",
        hostBreedId = getString("hostBreedId") ?: "pula",
        guestUid = getString("guestUid") ?: "",
        guestName = getString("guestName") ?: "",
        guestBreedId = getString("guestBreedId") ?: "",
        arenaId = getString("arenaId") ?: "sunset",
        status = getString("status") ?: "waiting",
        winnerUid = getString("winnerUid") ?: ""
    )

    private fun Map<*, *>.toNetState(): NetFighterState = NetFighterState(
        x = (this["x"] as? Number)?.toFloat() ?: 0f,
        y = (this["y"] as? Number)?.toFloat() ?: 0f,
        z = (this["z"] as? Number)?.toFloat() ?: 0f,
        yaw = (this["yaw"] as? Number)?.toFloat() ?: 0f,
        hp = (this["hp"] as? Number)?.toFloat() ?: 100f,
        hype = (this["hype"] as? Number)?.toFloat() ?: 0f,
        action = (this["action"] as? String) ?: "IDLE",
        rounds = (this["rounds"] as? Number)?.toInt() ?: 0,
        seq = (this["seq"] as? Number)?.toLong() ?: 0L
    )

    private fun Map<*, *>.toNetEvent(): NetCombatEvent = NetCombatEvent(
        type = (this["type"] as? String) ?: "",
        damage = (this["damage"] as? Number)?.toFloat() ?: 0f,
        seq = (this["seq"] as? Number)?.toLong() ?: 0L
    )
}
