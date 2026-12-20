package com.pamage.gunpaperscissors.data

import android.annotation.SuppressLint
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Source
import com.pamage.gunpaperscissors.domain.normalizedClothesIndex
import com.google.firebase.firestore.ktx.firestore
import com.google.firebase.ktx.Firebase
import kotlinx.coroutines.tasks.await

object FirestoreRepository {
    data class ReplayReadiness(
        val accepted: Boolean,
        val gameStarted: Boolean,
        val readyCount: Int,
        val playerCount: Int
    )

    enum class InviteGameStatus {
        AVAILABLE,
        MISSING,
        FINISHED,
        UNKNOWN
    }

    @SuppressLint("StaticFieldLeak")
    private val db = Firebase.firestore
    private val games = db.collection("games")
    private val replayStatus = db.collection("game_replay_status")

    private fun normalizeId(id: String) = id.trim().uppercase()

    private suspend fun <T> safeFirestoreCall(block: suspend () -> T): T? {
        return try {
            block()
        } catch (_: FirebaseFirestoreException) {
            null
        } catch (_: Exception) {
            null
        }
    }

    fun listenToInviteGame(
        idRaw: String,
        onStatusChanged: (InviteGameStatus) -> Unit,
        onError: (Exception) -> Unit
    ): ListenerRegistration {
        val gameRef = games.document(normalizeId(idRaw))
        return gameRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                onError(error)
                return@addSnapshotListener
            }
            if (snapshot == null) return@addSnapshotListener
            if (!snapshot.exists()) {
                onStatusChanged(InviteGameStatus.MISSING)
                return@addSnapshotListener
            }

            val started = snapshot.getBoolean("started") ?: false
            if (!started) {
                onStatusChanged(InviteGameStatus.AVAILABLE)
                return@addSnapshotListener
            }

            val playerEntries = (snapshot.get("playersState") as? List<*>)
                ?.mapNotNull { it as? Map<*, *> }
                ?.takeIf { it.isNotEmpty() }
                ?: (snapshot.get("players") as? List<*>)
                    ?.mapNotNull { it as? Map<*, *> }
                ?: emptyList()
            val aliveCount = playerEntries.count { player ->
                val lives = (player["lives"] as? Number)?.toInt() ?: 3
                lives > 0
            }
            onStatusChanged(
                if (aliveCount <= 1) InviteGameStatus.FINISHED else InviteGameStatus.AVAILABLE
            )
        }
    }

    private suspend fun resolveGameSnapshot(idRaw: String): DocumentSnapshot? {
        val id = normalizeId(idRaw)
        if (id.isBlank()) return null

        val direct = safeFirestoreCall { games.document(id).get().await() } ?: return null
        if (direct.exists()) return direct

        val fallback = safeFirestoreCall { games.whereEqualTo("code", id).limit(1).get().await() } ?: return null
        return fallback.documents.firstOrNull()
    }

    private suspend fun resolveGameRef(idRaw: String): DocumentReference? {
        return resolveGameSnapshot(idRaw)?.reference
    }

    suspend fun gameExists(idRaw: String): Boolean? {
        val id = normalizeId(idRaw)
        if (id.isBlank()) return false

        val direct = safeFirestoreCall {
            games.document(id).get(Source.SERVER).await()
        } ?: return null
        if (direct.exists()) return true

        val fallback = safeFirestoreCall {
            games.whereEqualTo("code", id).limit(1).get(Source.SERVER).await()
        } ?: return null
        return fallback.documents.isNotEmpty()
    }

    suspend fun markReplayFinished(gameId: String, playerId: String): Boolean {
        if (gameId.isBlank() || playerId.isBlank()) return false
        return try {
            games.document(normalizeId(gameId))
                .update("replayFinished", FieldValue.arrayUnion(playerId))
                .await()
            replayStatus.document(normalizeId(gameId))
                .collection("finished")
                .document(playerId)
                .set(mapOf("playerId" to playerId))
                .await()
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun markReplayReady(gameId: String, playerId: String): ReplayReadiness {
        val id = normalizeId(gameId)
        if (id.isBlank() || playerId.isBlank()) {
            return ReplayReadiness(false, false, 0, 0)
        }

        val gameRef = games.document(id)
        return try {
            db.runTransaction { transaction ->
                val snapshot = transaction.get(gameRef)
                if (!snapshot.exists()) {
                    return@runTransaction ReplayReadiness(false, false, 0, 0)
                }

                val replayPlayers = (snapshot.get("replayPlayers") as? List<*>)
                    ?.mapNotNull { it as? Map<*, *> }
                    ?: (snapshot.get("players") as? List<*>)
                        ?.mapNotNull { it as? Map<*, *> }
                        .orEmpty()
                val finishedIds = (snapshot.get("replayFinished") as? List<*>)
                    ?.filterIsInstance<String>()
                    .orEmpty()
                    .toSet()
                val players = replayPlayers.filter { player ->
                    val idInGame = player["id"] as? String
                    idInGame != null && idInGame !in finishedIds
                }
                val playerIds = players.mapNotNull { it["id"] as? String }.toSet()
                if (playerId !in playerIds || players.size < 2) {
                    return@runTransaction ReplayReadiness(false, false, 0, players.size)
                }

                val readyIds = (
                    (snapshot.get("replayReady") as? List<*>)?.filterIsInstance<String>().orEmpty() +
                        playerId
                    ).toSet().intersect(playerIds)
                if (readyIds.containsAll(playerIds)) {
                    val lobbyStates = players.map { player ->
                        val backgroundIndex = (player["backgroundIndex"] as? Number)?.toInt() ?: 0
                        mapOf(
                            "id" to (player["id"] as? String).orEmpty(),
                            "name" to (player["name"] as? String).orEmpty(),
                            "backgroundIndex" to backgroundIndex,
                            "skinIndex" to ((player["skinIndex"] as? Number)?.toInt() ?: 0),
                            "clothesIndex" to normalizedClothesIndex(
                                backgroundIndex,
                                (player["clothesIndex"] as? Number)?.toInt() ?: 0
                            ),
                            "lives" to 3,
                            "bullets" to 2,
                            "protectedLastTurn" to false,
                            "usedDoubleShoot" to false,
                            "usedSuperProtection" to false,
                            "usedBomb" to false,
                            "usedBlock" to false,
                            "eliminatedAtTurn" to null
                        )
                    }
                    transaction.update(
                        gameRef,
                        mapOf(
                            "players" to players,
                            "playersState" to lobbyStates,
                            "initialPlayers" to playerIds.toList(),
                            "replayPlayers" to players,
                            "replayReady" to emptyList<String>(),
                            "replayWaiting" to false,
                            "replayFinished" to emptyList<String>(),
                            "started" to false,
                            "choices" to emptyMap<String, Any>(),
                            "turn" to 0,
                            "lastTurnPlayers" to emptyList<Map<String, Any>>(),
                            "lastTurnChoices" to emptyMap<String, Any>(),
                            "lastTurn" to -1L
                        )
                    )
                    ReplayReadiness(true, true, readyIds.size, playerIds.size)
                } else {
                    transaction.update(
                        gameRef,
                        mapOf(
                            "replayReady" to readyIds.toList(),
                            "replayWaiting" to true
                        )
                    )
                    ReplayReadiness(true, false, readyIds.size, playerIds.size)
                }
            }.await()
        } catch (_: Exception) {
            ReplayReadiness(false, false, 0, 0)
        }
    }

    private suspend fun finishedReplayPlayerIds(gameId: String): Set<String> {
        return replayStatus.document(normalizeId(gameId))
            .collection("finished")
            .get(Source.SERVER)
            .await()
            .documents
            .map { it.id }
            .toSet()
    }

    private suspend fun clearReplayFinished(gameId: String, playerId: String) {
        replayStatus.document(normalizeId(gameId))
            .collection("finished")
            .document(playerId)
            .delete()
            .await()
    }

    suspend fun removeFinishedGameIfNeeded(idRaw: String): InviteGameStatus {
        val id = normalizeId(idRaw)
        if (id.isBlank()) return InviteGameStatus.MISSING

        val gameRef = games.document(id)
        return try {
            db.runTransaction { transaction ->
                val snapshot = transaction.get(gameRef)
                if (!snapshot.exists()) return@runTransaction InviteGameStatus.MISSING

                val started = snapshot.getBoolean("started") ?: false
                if (!started) return@runTransaction InviteGameStatus.AVAILABLE

                val playerStates = (snapshot.get("playersState") as? List<*>)
                    ?.mapNotNull { it as? Map<*, *> }
                    ?: emptyList()
                val playerEntries = if (playerStates.isNotEmpty()) {
                    playerStates
                } else {
                    (snapshot.get("players") as? List<*>)
                        ?.mapNotNull { it as? Map<*, *> }
                        ?: emptyList()
                }
                val aliveCount = playerEntries.count { player ->
                    val lives = (player["lives"] as? Number)?.toInt() ?: 3
                    lives > 0
                }

                if (aliveCount <= 1) {
                    transaction.delete(gameRef)
                    InviteGameStatus.FINISHED
                } else {
                    InviteGameStatus.AVAILABLE
                }
            }.await()
        } catch (_: Exception) {
            InviteGameStatus.UNKNOWN
        }
    }

    suspend fun createGame(
        hostId: String,
        hostName: String,
        backgroundIndex: Int = 0,
        skinIndex: Int = 0,
        clothesIndex: Int = 0
    ): String {
        val id = generateId()
        val docRef = games.document(id)
        val payload = mapOf(
            "code" to id,
            "players" to listOf(
                mapOf(
                    "id" to hostId,
                    "name" to hostName,
                    "backgroundIndex" to backgroundIndex,
                    "skinIndex" to skinIndex,
                    "clothesIndex" to normalizedClothesIndex(backgroundIndex, clothesIndex)
                )
            ),
            "started" to false,
            "turn" to 0,
            "gameSession" to 0L,
            "replayReady" to emptyList<String>(),
            "replayWaiting" to false,
            "replayFinished" to emptyList<String>(),
            "lastTurnPlayers" to emptyList<Map<String, Any>>(),
            "lastTurnChoices" to emptyMap<String, Any>(),
            "lastTurn" to -1L
        )
        return safeFirestoreCall { docRef.set(payload).await(); id } ?: ""
    }

    suspend fun joinGame(
        idRaw: String,
        playerId: String,
        name: String,
        backgroundIndex: Int = 0,
        skinIndex: Int = 0,
        clothesIndex: Int = 0
    ): Boolean {
        val id = normalizeId(idRaw)
        if (id.isBlank()) return false

        val snap = resolveGameSnapshot(id) ?: return false
        val docRef = snap.reference
        val snapRead = safeFirestoreCall { docRef.get().await() } ?: return false
        if (!snapRead.exists()) return false

        val playersRaw = (snapRead.get("players") as? List<*>)?.mapNotNull { it as? Map<*, *> } ?: emptyList()
        val players = playersRaw.mapNotNull { it["id"] as? String }
        val initialPlayers = (snapRead.get("initialPlayers") as? List<*>)?.mapNotNull { it as? String } ?: players
        val started = snapRead.getBoolean("started") ?: false

        if (started) {
            if (initialPlayers.isEmpty()) return false
            if (!initialPlayers.contains(playerId)) return false
            if (players.contains(playerId)) return true

            val defaultState = mapOf(
                "id" to playerId,
                "name" to name,
                "backgroundIndex" to backgroundIndex,
                "skinIndex" to skinIndex,
                "clothesIndex" to normalizedClothesIndex(backgroundIndex, clothesIndex),
                "lives" to 3,
                "bullets" to 2,
                "protectedLastTurn" to false,
                "usedDoubleShoot" to false,
                "usedSuperProtection" to false,
                "usedBomb" to false,
                "usedBlock" to false
            )
            val currentPlayersState = (snapRead.get("playersState") as? List<*>)?.mapNotNull { it as? Map<*, *> } ?: emptyList()
            val nextPlayersState = currentPlayersState + defaultState
            val updated = safeFirestoreCall {
                docRef.update(
                    mapOf(
                        "players" to FieldValue.arrayUnion(
                            mapOf(
                                "id" to playerId,
                                "name" to name,
                                "backgroundIndex" to backgroundIndex,
                                "skinIndex" to skinIndex,
                                "clothesIndex" to normalizedClothesIndex(backgroundIndex, clothesIndex)
                            )
                        ),
                        "playersState" to nextPlayersState
                    )
                ).await()
            }
            val joined = updated != null
            if (joined) {
                try {
                    clearReplayFinished(id, playerId)
                } catch (_: Exception) {
                    // A stale marker is harmless; it will be replaced when the player finishes again.
                }
            }
            return joined
        }

        val joined = try {
            db.runTransaction { transaction ->
                val latest = transaction.get(docRef)
                if (!latest.exists()) return@runTransaction false

                val latestPlayers = (latest.get("players") as? List<*>)
                    ?.mapNotNull { it as? Map<*, *> }
                    ?: emptyList()
                val latestPlayerIds = latestPlayers.mapNotNull { it["id"] as? String }
                if (playerId in latestPlayerIds) return@runTransaction true

                val latestStarted = latest.getBoolean("started") ?: false
                val latestInitialPlayers = (latest.get("initialPlayers") as? List<*>)
                    ?.mapNotNull { it as? String }
                    ?: latestPlayerIds
                if (latestStarted && playerId !in latestInitialPlayers) {
                    return@runTransaction false
                }

                val nextPlayers = latestPlayers + mapOf(
                    "id" to playerId,
                    "name" to name,
                    "backgroundIndex" to backgroundIndex,
                    "skinIndex" to skinIndex,
                    "clothesIndex" to normalizedClothesIndex(backgroundIndex, clothesIndex)
                )
                val existingStates = (latest.get("playersState") as? List<*>)
                    ?.mapNotNull { it as? Map<*, *> }
                    ?.associateBy { it["id"] as? String }
                    ?: emptyMap()
                val nextPlayersState = nextPlayers.mapNotNull { player ->
                    val id = player["id"] as? String ?: return@mapNotNull null
                    existingStates[id] ?: mapOf(
                        "id" to id,
                        "name" to (player["name"] as? String ?: ""),
                        "backgroundIndex" to ((player["backgroundIndex"] as? Number)?.toInt() ?: 0),
                        "skinIndex" to ((player["skinIndex"] as? Number)?.toInt() ?: 0),
                        "clothesIndex" to normalizedClothesIndex(
                            (player["backgroundIndex"] as? Number)?.toInt() ?: 0,
                            (player["clothesIndex"] as? Number)?.toInt() ?: 0
                        ),
                        "lives" to 3,
                        "bullets" to 2,
                        "protectedLastTurn" to false,
                        "usedDoubleShoot" to false,
                        "usedSuperProtection" to false,
                        "usedBomb" to false,
                        "usedBlock" to false
                    )
                }
                val updates = mutableMapOf<String, Any>(
                    "players" to nextPlayers,
                    "playersState" to nextPlayersState
                )
                if (latestStarted) {
                    updates["initialPlayers"] = latestInitialPlayers + playerId
                }
                transaction.update(docRef, updates)
                true
            }.await()
        } catch (_: Exception) {
            false
        }
        if (joined) {
            try {
                clearReplayFinished(id, playerId)
            } catch (_: Exception) {
                // A stale marker is harmless; it will be replaced when the player finishes again.
            }
        }
        return joined
    }

    suspend fun leaveGame(idRaw: String, playerId: String): Boolean {
        val id = normalizeId(idRaw)
        val docRef = games.document(id)
        val snap = safeFirestoreCall { docRef.get().await() } ?: return false
        if (!snap.exists()) return false

        val playersRaw = (snap.get("players") as? List<*>)?.mapNotNull { it as? Map<*, *> } ?: emptyList()
        val nextPlayersRaw = playersRaw.filterNot { (it["id"] as? String) == playerId }

        if (nextPlayersRaw.isEmpty()) {
            return safeFirestoreCall { docRef.delete().await(); true } ?: false
        }

        val updates = mutableMapOf<String, Any>(
            "players" to nextPlayersRaw
        )

        val playersState = (snap.get("playersState") as? List<*>)?.mapNotNull { it as? Map<*, *> } ?: emptyList()
        if (playersState.isNotEmpty()) {
            updates["playersState"] = playersState.filterNot { (it["id"] as? String) == playerId }
        }

        val choices = (snap.get("choices") as? Map<*, *>)?.mapNotNull { (k, v) ->
            val key = k as? String
            val value = v as? Map<*, *>
            if (key != null && value != null) key to value else null
        }?.toMap() ?: emptyMap()
        if (choices.isNotEmpty()) {
            val nextChoices = choices.toMutableMap()
            nextChoices.remove(playerId)
            updates["choices"] = nextChoices
        }

        return safeFirestoreCall { docRef.update(updates).await(); true } ?: false
    }

    suspend fun submitChoice(idRaw: String, playerId: String, action: String, target: String?): Boolean {
        val id = normalizeId(idRaw)
        val docRef = games.document(id)
        val choiceMap = if (target != null) mapOf("action" to action, "target" to target) else mapOf("action" to action)
        return safeFirestoreCall { docRef.update("choices.${playerId}", choiceMap).await(); true } ?: false
    }

    // listen to full game doc and expose playersState, choices, started, turn
    fun listenToGame(
        idRaw: String,
        onUpdate: (
            playersState: List<Map<String, Any>>,
            choices: Map<String, Map<String, Any>>?,
            started: Boolean,
            turn: Long?,
            lastTurnPlayers: List<Map<String, Any?>>?,
            lastTurnChoices: Map<String, Map<String, Any>>?,
            lastTurn: Long?,
            replayReady: Set<String>,
            replayWaiting: Boolean,
            gameSession: Long
        ) -> Unit,
        onError: (Exception) -> Unit = {}
    ): ListenerRegistration {
        val id = normalizeId(idRaw)
        val ref = games.document(id)
        return ref.addSnapshotListener { snap, exception ->
            if (exception != null) {
                onError(exception)
                return@addSnapshotListener
            }
            if (snap == null) return@addSnapshotListener
            if (!snap.exists()) {
                onError(IllegalStateException("Game document no longer exists"))
                return@addSnapshotListener
            }

            val playersState = resolvePlayersState(snap)
            val choices = resolveChoices(snap)
            val started = snap.getBoolean("started") ?: false
            val turn = snap.getLong("turn")
            val lastTurnPlayers = (snap.get("lastTurnPlayers") as? List<*>)
                ?.mapNotNull { player ->
                    val fields = player as? Map<*, *> ?: return@mapNotNull null
                    fields.entries.mapNotNull { (key, value) ->
                        (key as? String)?.let { it to value }
                    }.toMap()
                }
            val lastTurnChoices = (snap.get("lastTurnChoices") as? Map<*, *>)
                ?.mapNotNull { (key, value) ->
                    val playerId = key as? String
                    val choice = (value as? Map<*, *>)?.entries?.mapNotNull { (choiceKey, choiceValue) ->
                        val field = choiceKey as? String ?: return@mapNotNull null
                        val fieldValue = choiceValue ?: return@mapNotNull null
                        field to fieldValue
                    }?.toMap()
                    if (playerId != null && choice != null) playerId to choice else null
                }
                ?.toMap()
            onUpdate(
                playersState,
                choices,
                started,
                turn,
                lastTurnPlayers,
                lastTurnChoices,
                snap.getLong("lastTurn"),
                (snap.get("replayReady") as? List<*>)?.filterIsInstance<String>()?.toSet().orEmpty(),
                snap.getBoolean("replayWaiting") ?: false,
                snap.getLong("gameSession") ?: 0L
            )
        }
    }

    private fun resolvePlayersState(snap: com.google.firebase.firestore.DocumentSnapshot): List<Map<String, Any>> {
        val playersRaw = (snap.get("players") as? List<*>)?.mapNotNull { it as? Map<*, *> } ?: emptyList()
        if (playersRaw.isEmpty()) return emptyList()

        val playersStateById = (snap.get("playersState") as? List<*>)
            ?.mapNotNull { it as? Map<String, Any> }
            ?.associateBy { it["id"] as? String }
            ?: emptyMap()

        return playersRaw.mapNotNull { entry ->
            val id = entry["id"] as? String ?: return@mapNotNull null
            val name = entry["name"] as? String ?: ""
            val existingState = playersStateById[id]
            if (existingState != null) {
                existingState + mapOf(
                    "id" to id,
                    "name" to name,
                    "backgroundIndex" to (
                        (existingState["backgroundIndex"] as? Number)?.toInt()
                            ?: (entry["backgroundIndex"] as? Number)?.toInt()
                            ?: 0
                        ),
                    "skinIndex" to (
                        (existingState["skinIndex"] as? Number)?.toInt()
                            ?: (entry["skinIndex"] as? Number)?.toInt()
                            ?: 0
                        ),
                    "clothesIndex" to normalizedClothesIndex(
                        (entry["backgroundIndex"] as? Number)?.toInt() ?: 0,
                        (existingState["clothesIndex"] as? Number)?.toInt()
                            ?: (entry["clothesIndex"] as? Number)?.toInt()
                            ?: 0
                    )
                )
            } else {
                mapOf(
                    "id" to id,
                    "name" to name,
                    "backgroundIndex" to ((entry["backgroundIndex"] as? Number)?.toInt() ?: 0),
                    "skinIndex" to ((entry["skinIndex"] as? Number)?.toInt() ?: 0),
                    "clothesIndex" to normalizedClothesIndex(
                        (entry["backgroundIndex"] as? Number)?.toInt() ?: 0,
                        (entry["clothesIndex"] as? Number)?.toInt() ?: 0
                    ),
                    "lives" to 3,
                    "bullets" to 2,
                    "protectedLastTurn" to false,
                    "usedDoubleShoot" to false,
                    "usedSuperProtection" to false,
                    "usedBomb" to false,
                    "usedBlock" to false
                )
            }
        }
    }

    private fun resolveChoices(snap: com.google.firebase.firestore.DocumentSnapshot): Map<String, Map<String, Any>>? {
        return (snap.get("choices") as? Map<*, *>)?.mapNotNull { (k, v) ->
            val key = k as? String
            val value = v as? Map<String, Any>
            if (key != null && value != null) key to value else null
        }?.toMap()
    }

    suspend fun writeGameState(
        idRaw: String,
        playersState: List<Map<String, Any?>>,
        clearChoices: Boolean = true,
        turn: Long? = null,
        lastTurnPlayers: List<Map<String, Any?>>? = null,
        lastTurnChoices: Map<String, Map<String, Any>>? = null,
        lastTurn: Long? = null
    ): Boolean {
        val id = normalizeId(idRaw)
        val docRef = games.document(id)
        val payload = mutableMapOf<String, Any>("playersState" to playersState)
        if (clearChoices) payload["choices"] = mapOf<String, Any>()
        if (turn != null) payload["turn"] = turn
        if (lastTurnPlayers != null) payload["lastTurnPlayers"] = lastTurnPlayers
        if (lastTurnChoices != null) payload["lastTurnChoices"] = lastTurnChoices
        if (lastTurn != null) payload["lastTurn"] = lastTurn
        return safeFirestoreCall { docRef.update(payload).await(); true } ?: false
    }

    suspend fun resetGameForReplay(
        idRaw: String,
        replayingPlayerId: String,
        fallbackPlayers: List<Map<String, String>>
    ): List<String>? {
        val id = normalizeId(idRaw)
        val docRef = games.document(id)
        return try {
            val finishedPlayerIds = finishedReplayPlayerIds(id)
            db.runTransaction { transaction ->
                val snap = transaction.get(docRef)
                val currentPlayers = (snap.get("players") as? List<*>)
                    ?.mapNotNull { it as? Map<*, *> }
                    ?: emptyList()
                val storedReplayPlayers = (snap.get("replayPlayers") as? List<*>)
                    ?.mapNotNull { it as? Map<*, *> }
                    ?: emptyList()
                val replayPlayers = (storedReplayPlayers + currentPlayers + fallbackPlayers)
                    .mapNotNull { player ->
                        val participantId = player["id"] as? String ?: return@mapNotNull null
                        val participantName = player["name"] as? String ?: return@mapNotNull null
                        val participantBackgroundIndex =
                            (player["backgroundIndex"] as? Number)?.toInt()
                                ?: (player["backgroundIndex"] as? String)?.toIntOrNull()
                                ?: 0
                        val participantSkinIndex =
                            (player["skinIndex"] as? Number)?.toInt()
                                ?: (player["skinIndex"] as? String)?.toIntOrNull()
                                ?: 0
                        val participantClothesIndex =
                            (player["clothesIndex"] as? Number)?.toInt()
                                ?: (player["clothesIndex"] as? String)?.toIntOrNull()
                                ?: 0
                        participantId to mapOf(
                            "id" to participantId,
                            "name" to participantName,
                            "backgroundIndex" to participantBackgroundIndex,
                            "skinIndex" to participantSkinIndex,
                            "clothesIndex" to normalizedClothesIndex(
                                participantBackgroundIndex,
                                participantClothesIndex
                            )
                        )
                    }
                    .toMap()
                    .values
                    .toList()
                if (replayPlayers.none { it["id"] == replayingPlayerId }) {
                    return@runTransaction null
                }

                val lobbyPlayers = replayPlayers.filter { player ->
                    val participantId = player["id"] as? String ?: return@filter false
                    participantId == replayingPlayerId || participantId !in finishedPlayerIds
                }
                val lobbyPlayerIds = lobbyPlayers.mapNotNull { it["id"] as? String }
                val lobbyStates = lobbyPlayers.map { player ->
                    mapOf(
                        "id" to (player["id"] as? String ?: ""),
                        "name" to (player["name"] as? String ?: ""),
                        "backgroundIndex" to ((player["backgroundIndex"] as? Number)?.toInt() ?: 0),
                        "skinIndex" to ((player["skinIndex"] as? Number)?.toInt() ?: 0),
                        "clothesIndex" to normalizedClothesIndex(
                            (player["backgroundIndex"] as? Number)?.toInt() ?: 0,
                            (player["clothesIndex"] as? Number)?.toInt() ?: 0
                        ),
                        "lives" to 3,
                        "bullets" to 2,
                        "protectedLastTurn" to false,
                        "usedDoubleShoot" to false,
                        "usedSuperProtection" to false,
                        "usedBomb" to false,
                        "usedBlock" to false,
                        "eliminatedAtTurn" to null
                    )
                }
                val invitedIds = replayPlayers
                    .mapNotNull { it["id"] as? String }
                    .filter {
                        it.isNotBlank() &&
                            it != replayingPlayerId &&
                            it in finishedPlayerIds
                    }

                val payload = mapOf(
                    "code" to id,
                    "players" to lobbyPlayers,
                    "playersState" to lobbyStates,
                    "started" to false,
                    "choices" to mapOf<String, Any>(),
                    "turn" to 0,
                    "lastTurnPlayers" to emptyList<Map<String, Any>>(),
                    "lastTurnChoices" to emptyMap<String, Any>(),
                    "lastTurn" to -1L,
                    "initialPlayers" to lobbyPlayerIds,
                    "replayPlayers" to replayPlayers
                )
                if (snap.exists()) {
                    transaction.update(docRef, payload)
                } else {
                    transaction.set(docRef, payload)
                }
                invitedIds
            }.await()
        } catch (_: Exception) {
            null
        }
    }

    suspend fun deleteGame(idRaw: String) {
        val id = normalizeId(idRaw)
        safeFirestoreCall { games.document(id).delete().await() }
    }

    suspend fun startGame(idRaw: String): Boolean {
        val id = normalizeId(idRaw)
        val docRef = games.document(id)
        val snap = safeFirestoreCall { docRef.get().await() } ?: return false
        val playersRaw = (snap.get("players") as? List<*>)?.mapNotNull { it as? Map<*, *> } ?: emptyList()
        val players = playersRaw.mapNotNull { (it["id"] as? String) }
        return if (snap.exists() && players.size >= 2) {
            val playersState = playersRaw.map { entry ->
                mapOf(
                    "id" to (entry["id"] as? String ?: ""),
                    "name" to (entry["name"] as? String ?: ""),
                    "backgroundIndex" to ((entry["backgroundIndex"] as? Number)?.toInt() ?: 0),
                    "skinIndex" to ((entry["skinIndex"] as? Number)?.toInt() ?: 0),
                    "clothesIndex" to normalizedClothesIndex(
                        (entry["backgroundIndex"] as? Number)?.toInt() ?: 0,
                        (entry["clothesIndex"] as? Number)?.toInt() ?: 0
                    ),
                    "lives" to 3,
                    "bullets" to 2,
                    "protectedLastTurn" to false,
                    "usedDoubleShoot" to false,
                    "usedSuperProtection" to false,
                    "usedBomb" to false,
                    "usedBlock" to false
                )
            }
            val payload = mapOf(
                "playersState" to playersState,
                "initialPlayers" to players,
                "replayPlayers" to playersRaw,
                "started" to true,
                "gameSession" to ((snap.getLong("gameSession") ?: 0L) + 1L),
                "replayReady" to emptyList<String>(),
                "replayWaiting" to false,
                "replayFinished" to emptyList<String>(),
                "choices" to mapOf<String, Any>(),
                "turn" to 1,
                "lastTurnPlayers" to emptyList<Map<String, Any>>(),
                "lastTurnChoices" to emptyMap<String, Any>(),
                "lastTurn" to -1L
            )
            safeFirestoreCall { docRef.update(payload).await(); true } ?: false
        } else false
    }

    private fun generateId(length: Int = 6): String {
        val src = "0123456789ABCDEFGHIJKLMNOPQRSTUVWXYZ"
        return (1..length).map { src.random() }.joinToString("")
    }
}
