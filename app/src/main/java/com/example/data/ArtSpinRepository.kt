package com.example.data

import android.content.Context
import com.example.R
import com.example.model.ArtistWheel
import com.example.model.PracticeEntry
import com.example.model.StarterArtistDecks
import com.example.model.WheelCategory
import com.example.model.WheelPalette
import com.example.model.toHexRgb
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.Firebase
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

class ArtSpinRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) : ArtSpinDataSource {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Debes iniciar sesión con Google antes de usar Firestore.")
    }

    override fun observeWheels(userId: String): Flow<List<ArtistWheel>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/wheels"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("wheels")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ArtistWheel::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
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

    override fun observePractices(userId: String): Flow<List<PracticeEntry>> = flow {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank() || uid != userId) {
            emit(emptyList())
            return@flow
        }
        val path = "users/$uid/practices"
        emitAll(
            db.collection("users")
                .document(uid)
                .collection("practices")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        PracticeEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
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

    override suspend fun seedStarterWheels(userId: String): Result<Unit> {
        val path = "users/$userId/wheels"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesión incompatible." }
            val collectionRef = db.collection("users").document(uid).collection("wheels")
            val existingSnapshot = collectionRef.limit(1).get().await()
            if (!existingSnapshot.isEmpty) {
                return Result.success(Unit)
            }
            val batch = db.batch()
            StarterArtistDecks.defaults.forEach { template ->
                val docRef = collectionRef.document(template.id)
                val defaultColors = template.words.indices.map { idx ->
                    template.palette.sliceColors[idx % template.palette.sliceColors.size].toHexRgb()
                }
                val payload = mapOf(
                    "userId" to uid,
                    "title" to template.title.take(50),
                    "category" to template.category.name,
                    "words" to template.words.take(40),
                    "wordColors" to defaultColors,
                    "paletteKey" to template.palette.name,
                    "spinCount" to 0L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                batch.set(docRef, payload)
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

    override suspend fun restoreStarterWheels(userId: String): Result<Unit> {
        val path = "users/$userId/wheels"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Sesión incompatible." }
            val collectionRef = db.collection("users").document(uid).collection("wheels")
            val existingDocs = collectionRef.get().await()
            val existingIds = existingDocs.documents.map { it.id }.toSet()
            val batch = db.batch()
            var hasWrites = false
            StarterArtistDecks.defaults.forEach { template ->
                if (template.id !in existingIds) {
                    val docRef = collectionRef.document(template.id)
                    val defaultColors = template.words.indices.map { idx ->
                        template.palette.sliceColors[idx % template.palette.sliceColors.size].toHexRgb()
                    }
                    val payload = mapOf(
                        "userId" to uid,
                        "title" to template.title.take(50),
                        "category" to template.category.name,
                        "words" to template.words.take(40),
                        "wordColors" to defaultColors,
                        "paletteKey" to template.palette.name,
                        "spinCount" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(docRef, payload)
                    hasWrites = true
                }
            }
            if (hasWrites) {
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    override suspend fun createWheel(
        title: String,
        category: WheelCategory,
        words: List<String>,
        wordColors: List<String>,
        palette: WheelPalette
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/wheels"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(50)
            require(cleanTitle.isNotEmpty()) { "El nombre de la ruleta no puede estar vacío." }
            val paired = words.mapIndexed { idx, raw ->
                raw.trim().take(40) to (wordColors.getOrNull(idx)?.trim()?.take(9)
                    ?: palette.sliceColors[idx % palette.sliceColors.size].toHexRgb())
            }.filter { it.first.isNotEmpty() }.distinctBy { it.first }.take(40)
            require(paired.isNotEmpty()) { "Agrega al menos una palabra." }

            val docRef = db.collection("users").document(uid).collection("wheels").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to cleanTitle,
                "category" to category.name,
                "words" to paired.map { it.first },
                "wordColors" to paired.map { it.second },
                "paletteKey" to palette.name,
                "spinCount" to 0L,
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

    override suspend fun updateWheel(
        wheelId: String,
        title: String,
        category: WheelCategory,
        words: List<String>,
        wordColors: List<String>,
        palette: WheelPalette
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/wheels/$wheelId"
        return try {
            val uid = requireUserId()
            require(wheelId.isNotBlank()) { "ID de ruleta inválido." }
            val cleanTitle = title.trim().take(50)
            require(cleanTitle.isNotEmpty()) { "El nombre de la ruleta no puede estar vacío." }
            val paired = words.mapIndexed { idx, raw ->
                raw.trim().take(40) to (wordColors.getOrNull(idx)?.trim()?.take(9)
                    ?: palette.sliceColors[idx % palette.sliceColors.size].toHexRgb())
            }.filter { it.first.isNotEmpty() }.distinctBy { it.first }.take(40)
            require(paired.isNotEmpty()) { "La ruleta necesita al menos una palabra." }

            val docRef = db.collection("users").document(uid).collection("wheels").document(wheelId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "title" to cleanTitle,
                    "category" to category.name,
                    "words" to paired.map { it.first },
                    "wordColors" to paired.map { it.second },
                    "paletteKey" to palette.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun incrementSpinCount(wheelId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/wheels/$wheelId"
        return try {
            val uid = requireUserId()
            require(wheelId.isNotBlank()) { "ID de ruleta inválido." }
            val docRef = db.collection("users").document(uid).collection("wheels").document(wheelId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "spinCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteWheel(wheelId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/wheels/$wheelId"
        return try {
            val uid = requireUserId()
            require(wheelId.isNotBlank()) { "ID de ruleta inválido." }
            val docRef = db.collection("users").document(uid).collection("wheels").document(wheelId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun logPractice(
        wheelId: String,
        wheelTitle: String,
        promptWord: String,
        durationMinutes: Long,
        completed: Boolean,
        note: String?
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/practices"
        return try {
            val uid = requireUserId()
            require(wheelId.isNotBlank()) { "ID de ruleta inválido." }
            val cleanWheelTitle = wheelTitle.trim().take(50).ifEmpty { "Ruleta" }
            val cleanPrompt = promptWord.trim().take(60)
            require(cleanPrompt.isNotEmpty()) { "La palabra no puede estar vacía." }
            val safeDuration = durationMinutes.coerceIn(0L, 240L)
            val cleanNote = note?.trim()?.take(200)?.takeIf { it.isNotEmpty() }

            val docRef = db.collection("users").document(uid).collection("practices").document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "wheelId" to wheelId,
                "wheelTitle" to cleanWheelTitle,
                "promptWord" to cleanPrompt,
                "durationMinutes" to safeDuration,
                "completed" to completed,
                "note" to cleanNote,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null } as Map<String, Any>
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updatePractice(
        practiceId: String,
        completed: Boolean,
        durationMinutes: Long,
        note: String?
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/practices/$practiceId"
        return try {
            val uid = requireUserId()
            require(practiceId.isNotBlank()) { "ID de práctica inválido." }
            val safeDuration = durationMinutes.coerceIn(0L, 240L)
            val cleanNote = note?.trim()?.take(200) ?: ""

            val docRef = db.collection("users").document(uid).collection("practices").document(practiceId)
            docPath = docRef.path
            val updateMap = mutableMapOf<String, Any>(
                "completed" to completed,
                "durationMinutes" to safeDuration,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (cleanNote.isNotEmpty()) {
                updateMap["note"] = cleanNote
            }
            docRef.update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deletePractice(practiceId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/practices/$practiceId"
        return try {
            val uid = requireUserId()
            require(practiceId.isNotBlank()) { "ID de práctica inválido." }
            val docRef = db.collection("users").document(uid).collection("practices").document(practiceId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
