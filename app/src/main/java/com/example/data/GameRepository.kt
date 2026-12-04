package com.example.data

import com.example.model.LeaderboardEntry
import com.example.model.LevelProgress
import com.example.model.ProfileCatalog
import com.example.model.SpinHistoryEntry
import com.example.model.SplitScreenMatch
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.abs

class GameRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    suspend fun ensureUserProfile(uid: String, displayName: String?): Result<Unit> {
        val path = "users/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "Signed-in user mismatch" }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = (displayName?.trim()?.take(20)?.takeIf { it.length >= 2 }) ?: "ShadowNinja"
                val codeSuffix = abs(uid.hashCode() % 900000) + 100000
                val initial = UserProfile(
                    userId = uid,
                    username = safeName,
                    playerCode = "FA-$codeSuffix",
                    coins = 1200L,
                    xp = 0L,
                    highestUnlockedLevel = 1L
                )
                docRef.set(initial.toCreateMap()).await()
                syncLeaderboardEntry(initial)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logListenerErrorIfSignedIn(userId, OperationType.GET, path, error)
                    throw error
                }
        )
    }

    fun observeLevelProgress(userId: String): Flow<Map<Int, LevelProgress>> = flow {
        val path = "users/$userId/level_progress"
        emitAll(
            db.collection("users").document(userId).collection("level_progress")
                .snapshots()
                .map { snap ->
                    snap.toObjects(LevelProgress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .associateBy { it.levelNumber.toInt() }
                }
                .catch { error ->
                    logListenerErrorIfSignedIn(userId, OperationType.LIST, path, error)
                    throw error
                }
        )
    }

    fun observeSpinHistory(userId: String): Flow<List<SpinHistoryEntry>> = flow {
        val path = "users/$userId/spin_history"
        emitAll(
            db.collection("users").document(userId).collection("spin_history")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SpinHistoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                        .take(5)
                }
                .catch { error ->
                    logListenerErrorIfSignedIn(userId, OperationType.LIST, path, error)
                    throw error
                }
        )
    }

    fun observeSplitMatches(userId: String): Flow<List<SplitScreenMatch>> = flow {
        val path = "users/$userId/split_matches"
        emitAll(
            db.collection("users").document(userId).collection("split_matches")
                .snapshots()
                .map { snap ->
                    snap.toObjects(SplitScreenMatch::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                        .take(15)
                }
                .catch { error ->
                    logListenerErrorIfSignedIn(userId, OperationType.LIST, path, error)
                    throw error
                }
        )
    }

    fun observeGlobalLeaderboard(userId: String): Flow<List<LeaderboardEntry>> = flow {
        val path = "leaderboard"
        emitAll(
            db.collection("leaderboard")
                .whereEqualTo("visibility", "public")
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.totalScore }
                }
                .catch { error ->
                    logListenerErrorIfSignedIn(userId, OperationType.LIST, path, error)
                    throw error
                }
        )
    }

    suspend fun updateProfileFields(userId: String, updates: Map<String, Any>): Result<Unit> {
        val path = "users/$userId"
        return try {
            val activeUid = requireUserId()
            check(activeUid == userId) { "Signed-in user changed; refusing cross-user write." }
            val payload = updates.toMutableMap().apply {
                this["updatedAt"] = FieldValue.serverTimestamp()
            }
            db.collection("users").document(userId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveLevelProgress(userId: String, levelNumber: Int, stars: Int, score: Int, accuracy: Int): Result<Unit> {
        val key = "level_$levelNumber"
        val path = "users/$userId/level_progress/$key"
        return try {
            val activeUid = requireUserId()
            check(activeUid == userId) { "Signed-in user changed" }
            val docRef = db.collection("users").document(userId).collection("level_progress").document(key)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                docRef.set(
                    mapOf(
                        "levelNumber" to levelNumber.coerceIn(1, 1500).toLong(),
                        "stars" to stars.coerceIn(0, 3).toLong(),
                        "bestScore" to score.coerceAtLeast(0).toLong(),
                        "bestAccuracy" to accuracy.coerceIn(0, 100).toLong(),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val prevStars = (existing.getLong("stars") ?: 0L).toInt()
                val prevBest = (existing.getLong("bestScore") ?: 0L).toInt()
                val prevAcc = (existing.getLong("bestAccuracy") ?: 0L).toInt()
                docRef.update(
                    mapOf(
                        "stars" to maxOf(prevStars, stars).coerceIn(0, 3).toLong(),
                        "bestScore" to maxOf(prevBest, score).coerceAtLeast(0).toLong(),
                        "bestAccuracy" to maxOf(prevAcc, accuracy).coerceIn(0, 100).toLong(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addSpinHistory(userId: String, dateLabel: String, rewardLabel: String, coinsWon: Int, jackpot: Boolean): Result<Unit> {
        val docRef = db.collection("users").document(userId).collection("spin_history").document()
        return try {
            val activeUid = requireUserId()
            check(activeUid == userId) { "Signed-in user changed" }
            docRef.set(
                mapOf(
                    "dateLabel" to dateLabel.take(40),
                    "rewardLabel" to rewardLabel.take(40),
                    "coinsWon" to coinsWon.coerceAtLeast(0).toLong(),
                    "jackpot" to jackpot,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun addSplitMatch(
        userId: String,
        player1Name: String,
        player2Name: String,
        player1Score: Int,
        player2Score: Int,
        player1Combo: Int,
        player2Combo: Int,
        winnerName: String
    ): Result<Unit> {
        val docRef = db.collection("users").document(userId).collection("split_matches").document()
        return try {
            val activeUid = requireUserId()
            check(activeUid == userId) { "Signed-in user changed" }
            docRef.set(
                mapOf(
                    "player1Name" to player1Name.trim().take(24).ifBlank { "Player 1" },
                    "player2Name" to player2Name.trim().take(24).ifBlank { "Player 2" },
                    "player1Score" to player1Score.coerceAtLeast(0).toLong(),
                    "player2Score" to player2Score.coerceAtLeast(0).toLong(),
                    "player1Combo" to player1Combo.coerceIn(0, 500).toLong(),
                    "player2Combo" to player2Combo.coerceIn(0, 500).toLong(),
                    "winnerName" to winnerName.trim().take(30).ifBlank { "Draw" },
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun syncLeaderboardEntry(profile: UserProfile): Result<Unit> {
        val uid = profile.userId
        val path = "leaderboard/$uid"
        return try {
            val activeUid = requireUserId()
            check(activeUid == uid) { "Signed-in user changed" }
            val docRef = db.collection("leaderboard").document(uid)
            val snap = docRef.get().await()
            val rankTitle = ProfileCatalog.rankForXp(profile.xp.toInt()).title
            if (!snap.exists()) {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "username" to profile.username.take(24).ifBlank { "ShadowNinja" },
                        "avatarId" to profile.avatarId,
                        "rankTitle" to rankTitle,
                        "totalScore" to profile.totalScore.coerceAtLeast(0L),
                        "bestScore" to profile.bestScore.coerceAtLeast(0L),
                        "highestUnlockedLevel" to profile.highestUnlockedLevel.coerceIn(1L, 1500L),
                        "equippedBladeId" to profile.equippedBladeId,
                        "visibility" to "public",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.update(
                    mapOf(
                        "username" to profile.username.take(24).ifBlank { "ShadowNinja" },
                        "avatarId" to profile.avatarId,
                        "rankTitle" to rankTitle,
                        "totalScore" to profile.totalScore.coerceAtLeast(0L),
                        "bestScore" to profile.bestScore.coerceAtLeast(0L),
                        "highestUnlockedLevel" to profile.highestUnlockedLevel.coerceIn(1L, 1500L),
                        "equippedBladeId" to profile.equippedBladeId,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private fun logListenerErrorIfSignedIn(userId: String, op: OperationType, path: String, error: Throwable) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(ex, op, path)
        }
    }
}
