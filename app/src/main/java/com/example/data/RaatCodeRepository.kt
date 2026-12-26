package com.example.data

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class RaatCodeRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth
) {
    private fun requireOwner(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before writing.")
        check(uid == expectedUserId) { "Signed-in account changed; refusing cross-user write." }
        return uid
    }

    private fun userDoc(userId: String) = db.collection("users").document(userId)

    private fun handleStreamError(error: Throwable, userId: String, path: String, op: OperationType): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val toLog = firestoreError ?: (error as? Exception)
        if (toLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(toLog, op, path)
        }
        throw error
    }

    fun observePreferences(userId: String): Flow<UserPreferences?> {
        val path = "users/$userId/settings/preferences"
        return userDoc(userId).collection("settings").document("preferences")
            .snapshots()
            .map { snapshot ->
                if (snapshot.exists()) {
                    snapshot.toObject(UserPreferences::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                } else {
                    null
                }
            }
            .catch { error -> handleStreamError(error, userId, path, OperationType.GET) }
    }

    fun observeDailyLogs(userId: String): Flow<List<DailyLog>> {
        val path = "users/$userId/dailyLogs"
        return userDoc(userId).collection("dailyLogs")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(DailyLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error -> handleStreamError(error, userId, path, OperationType.LIST) }
    }

    fun observeCategories(userId: String): Flow<List<StudyCategory>> {
        val path = "users/$userId/categories"
        return userDoc(userId).collection("categories")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(StudyCategory::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.sortOrder }
            }
            .catch { error -> handleStreamError(error, userId, path, OperationType.LIST) }
    }

    fun observeTopics(userId: String): Flow<List<StudyTopic>> {
        val path = "users/$userId/topics"
        return userDoc(userId).collection("topics")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(StudyTopic::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<StudyTopic> { it.sortOrder }.thenBy { it.title })
            }
            .catch { error -> handleStreamError(error, userId, path, OperationType.LIST) }
    }

    fun observeEvents(userId: String): Flow<List<HackathonEvent>> {
        val path = "users/$userId/events"
        return userDoc(userId).collection("events")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(HackathonEvent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.eventDate }
            }
            .catch { error -> handleStreamError(error, userId, path, OperationType.LIST) }
    }

    suspend fun ensureSeeded(userId: String): Result<Unit> {
        val path = "users/$userId/settings/preferences"
        return try {
            val uid = requireOwner(userId)
            val prefsRef = userDoc(uid).collection("settings").document("preferences")
            val prefsSnap = prefsRef.get().await()
            val alreadySeeded = prefsSnap.exists() && (prefsSnap.getBoolean("seeded") == true)
            if (alreadySeeded) return Result.success(Unit)

            val today = DateUtils.todayKey()
            val batch = db.batch()

            // Default categories
            SyllabusSeedData.defaultCategories.forEach { cat ->
                val catRef = userDoc(uid).collection("categories").document(cat.id)
                batch.set(
                    catRef,
                    mapOf(
                        "userId" to uid,
                        "name" to cat.name,
                        "colorHex" to cat.colorHex,
                        "customCategory" to false,
                        "sortOrder" to cat.sortOrder,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            // 60 Python days + Java, HTML, CSS, JS topics (84 docs total, well within 500 batch limit)
            SyllabusSeedData.buildAllSeedTopics().forEach { topic ->
                val topicRef = userDoc(uid).collection("topics").document(topic.id)
                batch.set(
                    topicRef,
                    mapOf(
                        "userId" to uid,
                        "title" to topic.title,
                        "categoryId" to topic.categoryId,
                        "categoryName" to topic.categoryName,
                        "dayNumber" to topic.dayNumber,
                        "notes" to topic.notes,
                        "codeSnippet" to "",
                        "resourceLink" to "",
                        "completed" to false,
                        "quizPassed" to false,
                        "sortOrder" to topic.sortOrder,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            if (prefsSnap.exists()) {
                batch.update(
                    prefsRef,
                    mapOf(
                        "seeded" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    prefsRef,
                    mapOf(
                        "userId" to uid,
                        "alarmHour" to 22L,
                        "alarmMinute" to 0L,
                        "alarmEnabled" to true,
                        "selectedSound" to FunnySound.BOING.name,
                        "penaltyTestOverride" to false,
                        "journeyStartDate" to today,
                        "seeded" to true,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAlarmSettings(
        userId: String,
        hour: Int,
        minute: Int,
        enabled: Boolean
    ): Result<Unit> {
        val path = "users/$userId/settings/preferences"
        return try {
            val uid = requireOwner(userId)
            val safeHour = hour.coerceIn(0, 23).toLong()
            val safeMinute = minute.coerceIn(0, 59).toLong()
            userDoc(uid).collection("settings").document("preferences")
                .update(
                    mapOf(
                        "alarmHour" to safeHour,
                        "alarmMinute" to safeMinute,
                        "alarmEnabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSelectedSound(userId: String, sound: FunnySound): Result<Unit> {
        val path = "users/$userId/settings/preferences"
        return try {
            val uid = requireOwner(userId)
            userDoc(uid).collection("settings").document("preferences")
                .update(
                    mapOf(
                        "selectedSound" to sound.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePenaltyTestOverride(userId: String, enabled: Boolean): Result<Unit> {
        val path = "users/$userId/settings/preferences"
        return try {
            val uid = requireOwner(userId)
            userDoc(uid).collection("settings").document("preferences")
                .update(
                    mapOf(
                        "penaltyTestOverride" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun logStudyMinutes(
        userId: String,
        dateKey: String,
        addMinutes: Int,
        targetMinutes: Int,
        penaltyActive: Boolean
    ): Result<Unit> {
        val path = "users/$userId/dailyLogs/$dateKey"
        return try {
            val uid = requireOwner(userId)
            require(DateUtils.isValidDateKey(dateKey)) { "Invalid dateKey format" }
            val validTarget = if (targetMinutes == 240) 240L else 120L
            val safeAdd = addMinutes.coerceIn(1, 720).toLong()
            val ref = userDoc(uid).collection("dailyLogs").document(dateKey)
            val snap = ref.get().await()
            if (snap.exists()) {
                val currentMinutes = snap.getLong("minutesStudied") ?: 0L
                val currentSessions = snap.getLong("sessionsCount") ?: 0L
                val nextMinutes = (currentMinutes + safeAdd).coerceAtMost(1440L)
                val nextSessions = (currentSessions + 1L).coerceAtMost(200L)
                ref.update(
                    mapOf(
                        "minutesStudied" to nextMinutes,
                        "targetMinutes" to validTarget,
                        "penaltyActive" to penaltyActive,
                        "sessionsCount" to nextSessions,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "dateKey" to dateKey,
                        "minutesStudied" to safeAdd.coerceAtMost(1440L),
                        "targetMinutes" to validTarget,
                        "penaltyActive" to penaltyActive,
                        "sessionsCount" to 1L,
                        "createdAt" to FieldValue.serverTimestamp(),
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

    suspend fun addCustomCategory(
        userId: String,
        name: String,
        colorHex: String,
        sortOrder: Long
    ): Result<Unit> {
        val cleanName = name.trim().take(40)
        val cleanId = "cat_" + UUID.randomUUID().toString().replace("-", "").take(12)
        val path = "users/$userId/categories/$cleanId"
        return try {
            val uid = requireOwner(userId)
            require(cleanName.isNotEmpty()) { "Category name cannot be empty" }
            val safeColor = if (Regex("^#[0-9A-Fa-f]{6}$").matches(colorHex)) colorHex else "#00E5A3"
            userDoc(uid).collection("categories").document(cleanId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "name" to cleanName,
                        "colorHex" to safeColor,
                        "customCategory" to true,
                        "sortOrder" to sortOrder.coerceIn(0L, 1000L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomCategory(
        userId: String,
        categoryId: String,
        topicsInCategory: List<StudyTopic>
    ): Result<Unit> {
        val path = "users/$userId/categories/$categoryId"
        return try {
            val uid = requireOwner(userId)
            val batch = db.batch()
            batch.delete(userDoc(uid).collection("categories").document(categoryId))
            topicsInCategory.take(400).forEach { topic ->
                if (topic.id.isNotBlank()) {
                    batch.delete(userDoc(uid).collection("topics").document(topic.id))
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addTopic(
        userId: String,
        title: String,
        category: StudyCategory,
        dayNumber: Int,
        notes: String,
        sortOrder: Long
    ): Result<Unit> {
        val cleanTitle = title.trim().take(120)
        val cleanNotes = notes.trim().take(400)
        val cleanId = "top_" + UUID.randomUUID().toString().replace("-", "").take(12)
        val path = "users/$userId/topics/$cleanId"
        return try {
            val uid = requireOwner(userId)
            require(cleanTitle.isNotEmpty()) { "Topic title cannot be empty" }
            userDoc(uid).collection("topics").document(cleanId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "title" to cleanTitle,
                        "categoryId" to category.id,
                        "categoryName" to category.name.take(40),
                        "dayNumber" to dayNumber.coerceIn(0, 365).toLong(),
                        "notes" to cleanNotes,
                        "codeSnippet" to "",
                        "resourceLink" to "",
                        "completed" to false,
                        "quizPassed" to false,
                        "sortOrder" to sortOrder.coerceIn(0L, 10000L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun addTopicsBatch(
        userId: String,
        items: List<Pair<String, Int>>,
        category: StudyCategory,
        notes: String,
        startSortOrder: Long
    ): Result<Int> {
        val path = "users/$userId/topics"
        return try {
            val uid = requireOwner(userId)
            val cleanItems = items
                .map { (rawTitle, day) -> rawTitle.trim().take(120) to day.coerceIn(0, 365) }
                .filter { (t, _) -> t.isNotEmpty() }
                .take(100)
            require(cleanItems.isNotEmpty()) { "Kam se kam 1 topic likho!" }

            val cleanNotes = notes.trim().take(400)
            val safeCategoryName = category.name.take(40)
            val collection = userDoc(uid).collection("topics")

            cleanItems.chunked(400).forEachIndexed { chunkIdx, chunk ->
                val batch = db.batch()
                chunk.forEachIndexed { localIdx, (title, day) ->
                    val globalIdx = chunkIdx * 400 + localIdx
                    val cleanId = "top_" + UUID.randomUUID().toString().replace("-", "").take(12)
                    val sortOrder = (startSortOrder + globalIdx.toLong()).coerceIn(0L, 10000L)
                    batch.set(
                        collection.document(cleanId),
                        mapOf(
                            "userId" to uid,
                            "title" to title,
                            "categoryId" to category.id,
                            "categoryName" to safeCategoryName,
                            "dayNumber" to day.toLong(),
                            "notes" to cleanNotes,
                            "codeSnippet" to "",
                            "resourceLink" to "",
                            "completed" to false,
                            "quizPassed" to false,
                            "sortOrder" to sortOrder,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(cleanItems.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun setTopicCompleted(
        userId: String,
        topicId: String,
        completed: Boolean,
        quizPassed: Boolean
    ): Result<Unit> {
        val path = "users/$userId/topics/$topicId"
        return try {
            val uid = requireOwner(userId)
            require(topicId.isNotBlank()) { "Topic ID required" }
            val payload = mutableMapOf<String, Any?>(
                "completed" to completed,
                "quizPassed" to quizPassed,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            payload["completedAt"] = if (completed) FieldValue.serverTimestamp() else null
            userDoc(uid).collection("topics").document(topicId).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteTopic(userId: String, topicId: String): Result<Unit> {
        val path = "users/$userId/topics/$topicId"
        return try {
            val uid = requireOwner(userId)
            require(topicId.isNotBlank()) { "Topic ID required" }
            userDoc(uid).collection("topics").document(topicId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addEvent(
        userId: String,
        name: String,
        eventDate: String,
        eventLink: String,
        imageRef: String,
        notes: String
    ): Result<Unit> {
        val cleanName = name.trim().take(100)
        val cleanDate = eventDate.trim()
        val cleanLink = eventLink.trim().take(500)
        val cleanImage = imageRef.trim().take(200)
        val cleanNotes = notes.trim().take(400)
        val cleanId = "evt_" + UUID.randomUUID().toString().replace("-", "").take(12)
        val path = "users/$userId/events/$cleanId"
        return try {
            val uid = requireOwner(userId)
            require(cleanName.isNotEmpty()) { "Event name is required" }
            require(DateUtils.isValidDateKey(cleanDate)) { "Invalid event date format" }
            userDoc(uid).collection("events").document(cleanId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "name" to cleanName,
                        "eventDate" to cleanDate,
                        "eventLink" to cleanLink,
                        "imageRef" to cleanImage,
                        "notes" to cleanNotes,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteEvent(userId: String, eventId: String): Result<Unit> {
        val path = "users/$userId/events/$eventId"
        return try {
            val uid = requireOwner(userId)
            require(eventId.isNotBlank()) { "Event ID required" }
            userDoc(uid).collection("events").document(eventId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updateTopicDetails(
        userId: String,
        topicId: String,
        notes: String,
        codeSnippet: String,
        resourceLink: String
    ): Result<Unit> {
        val path = "users/$userId/topics/$topicId"
        return try {
            val uid = requireOwner(userId)
            require(topicId.isNotBlank()) { "Topic ID required" }
            userDoc(uid).collection("topics").document(topicId)
                .update(
                    mapOf(
                        "notes" to notes.trim().take(1200),
                        "codeSnippet" to codeSnippet.take(2000),
                        "resourceLink" to resourceLink.trim().take(500),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeQuizHistory(userId: String): Flow<List<QuizHistoryItem>> {
        val path = "users/$userId/quizHistory"
        return userDoc(userId).collection("quizHistory")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    QuizHistoryItem::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                ).sortedByDescending { it.updatedAt?.toDate()?.time ?: 0L }
            }
            .catch { error -> handleStreamError(error, userId, path, OperationType.LIST) }
    }

    suspend fun recordQuizAttempt(
        userId: String,
        quiz: QuizQuestion,
        selectedIndex: Int,
        answeredCorrectly: Boolean,
        source: String
    ): Result<Unit> {
        val safeSource = if (source in setOf("TOPIC", "ALARM", "AI", "REVISION")) source else "TOPIC"
        val cleanId = "qh_" + UUID.randomUUID().toString().replace("-", "").take(12)
        val path = "users/$userId/quizHistory/$cleanId"
        return try {
            val uid = requireOwner(userId)
            val safeOptions = quiz.options.take(6)
            require(safeOptions.size >= 2) { "Quiz must have at least 2 options" }
            val safeCorrect = quiz.correctIndex.coerceIn(0, safeOptions.lastIndex).toLong()
            val safeSelected = selectedIndex.coerceIn(0, safeOptions.lastIndex).toLong()
            userDoc(uid).collection("quizHistory").document(cleanId)
                .set(
                    mapOf(
                        "userId" to uid,
                        "questionId" to quiz.id.take(80).ifBlank { cleanId },
                        "topicHint" to quiz.topicHint.take(80).ifBlank { "Python" },
                        "question" to quiz.question.take(400).ifBlank { "Python Quiz" },
                        "codeSnippet" to quiz.codeSnippet.take(1000),
                        "options" to safeOptions,
                        "correctIndex" to safeCorrect,
                        "explanation" to quiz.explanation.take(600),
                        "selectedIndex" to safeSelected,
                        "answeredCorrectly" to answeredCorrectly,
                        "source" to safeSource,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markQuizHistoryMastered(
        userId: String,
        recordId: String,
        selectedIndex: Int
    ): Result<Unit> {
        val path = "users/$userId/quizHistory/$recordId"
        return try {
            val uid = requireOwner(userId)
            require(recordId.isNotBlank()) { "Record ID required" }
            userDoc(uid).collection("quizHistory").document(recordId)
                .update(
                    mapOf(
                        "selectedIndex" to selectedIndex.coerceAtLeast(0).toLong(),
                        "answeredCorrectly" to true,
                        "source" to "REVISION",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeStudyRooms(userId: String): Flow<List<StudyRoom>> {
        val path = "studyRooms"
        return db.collection("studyRooms")
            .whereArrayContains("memberUids", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    StudyRoom::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
            }
            .catch { error -> handleStreamError(error, userId, path, OperationType.LIST) }
    }

    suspend fun createStudyRoom(
        userId: String,
        name: String,
        entry: StudyRoomMemberEntry
    ): Result<String> {
        val code = generateRoomCode()
        val path = "studyRooms/$code"
        return try {
            val uid = requireOwner(userId)
            val cleanName = name.trim().take(50).ifBlank { "Night Coders" }
            val entryMap = mapOf(
                "displayName" to entry.displayName.trim().take(40).ifBlank { "Coder" },
                "todayMinutes" to entry.todayMinutes.coerceAtLeast(0L),
                "streakDays" to entry.streakDays.coerceAtLeast(0L),
                "pythonDone" to entry.pythonDone.coerceAtLeast(0L),
                "updatedAtMs" to System.currentTimeMillis()
            )
            db.collection("studyRooms").document(code)
                .set(
                    mapOf(
                        "code" to code,
                        "name" to cleanName,
                        "creatorUid" to uid,
                        "memberUids" to listOf(uid),
                        "entries" to mapOf(uid to entryMap),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinStudyRoom(
        userId: String,
        rawCode: String,
        entry: StudyRoomMemberEntry
    ): Result<String> {
        val code = rawCode.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")
        val path = "studyRooms/$code"
        return try {
            val uid = requireOwner(userId)
            require(code.length in 4..12) { "Valid invite code daalo (e.g. A1B2C3)" }
            val ref = db.collection("studyRooms").document(code)
            val snap = ref.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("Room '$code' nahi mila! Code check karo."))
            }
            val currentMembers = (snap.get("memberUids") as? List<*>)
                ?.filterIsInstance<String>()
                .orEmpty()
            val entryMap = mapOf(
                "displayName" to entry.displayName.trim().take(40).ifBlank { "Coder" },
                "todayMinutes" to entry.todayMinutes.coerceAtLeast(0L),
                "streakDays" to entry.streakDays.coerceAtLeast(0L),
                "pythonDone" to entry.pythonDone.coerceAtLeast(0L),
                "updatedAtMs" to System.currentTimeMillis()
            )
            if (uid in currentMembers) {
                ref.update(
                    mapOf(
                        "entries.$uid" to entryMap,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                require(currentMembers.size < 20) { "Room full hai (max 20 members)" }
                ref.update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "entries.$uid" to entryMap,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(snap.getString("name") ?: code)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncMyRoomEntry(
        userId: String,
        roomId: String,
        entry: StudyRoomMemberEntry
    ): Result<Unit> {
        val path = "studyRooms/$roomId"
        return try {
            val uid = requireOwner(userId)
            val entryMap = mapOf(
                "displayName" to entry.displayName.trim().take(40).ifBlank { "Coder" },
                "todayMinutes" to entry.todayMinutes.coerceAtLeast(0L),
                "streakDays" to entry.streakDays.coerceAtLeast(0L),
                "pythonDone" to entry.pythonDone.coerceAtLeast(0L),
                "updatedAtMs" to System.currentTimeMillis()
            )
            db.collection("studyRooms").document(roomId)
                .update(
                    mapOf(
                        "entries.$uid" to entryMap,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendRoomNudge(
        userId: String,
        roomId: String,
        targetUid: String,
        senderName: String,
        sound: FunnySound
    ): Result<Unit> {
        val path = "studyRooms/$roomId"
        return try {
            requireOwner(userId)
            val token = UUID.randomUUID().toString().replace("-", "").take(16)
            db.collection("studyRooms").document(roomId)
                .update(
                    mapOf(
                        "nudgeTargetUid" to targetUid.take(128),
                        "nudgeSenderName" to senderName.trim().take(50).ifBlank { "Friend" },
                        "nudgeSound" to sound.name,
                        "nudgeToken" to token,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun leaveStudyRoom(
        userId: String,
        room: StudyRoom
    ): Result<Unit> {
        val roomId = room.code.ifBlank { room.id }
        val path = "studyRooms/$roomId"
        return try {
            val uid = requireOwner(userId)
            val ref = db.collection("studyRooms").document(roomId)
            if (room.memberUids.size <= 1 && room.creatorUid == uid) {
                ref.delete().await()
            } else {
                ref.update(
                    mapOf(
                        "memberUids" to FieldValue.arrayRemove(uid),
                        "entries.$uid" to FieldValue.delete(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun generateRoomCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (1..6).map { alphabet.random() }.joinToString("")
    }
}
