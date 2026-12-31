package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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
import java.security.SecureRandom

class AlwaysUsRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Debes iniciar sesión con Google antes de continuar.")
    }

    private fun generateInviteCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val random = SecureRandom()
        return buildString(6) {
            repeat(6) {
                append(alphabet[random.nextInt(alphabet.length)])
            }
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeCouple(userId: String): Flow<CoupleSpace?> = flow {
        require(userId.isNotBlank()) { "userId must not be blank" }
        val path = "couples"
        emitAll(
            db.collection("couples")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CoupleSpace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .firstOrNull()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePhotos(coupleId: String, userId: String): Flow<List<CouplePhoto>> = flow {
        require(coupleId.isNotBlank() && userId.isNotBlank())
        val path = "photos"
        emitAll(
            db.collection("photos")
                .whereEqualTo("coupleId", coupleId)
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(CouplePhoto::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observeLetters(coupleId: String, userId: String): Flow<List<LoveLetter>> = flow {
        require(coupleId.isNotBlank() && userId.isNotBlank())
        val path = "letters"
        emitAll(
            db.collection("letters")
                .whereEqualTo("coupleId", coupleId)
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LoveLetter::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    fun observePlaces(coupleId: String, userId: String): Flow<List<VisitedPlace>> = flow {
        require(coupleId.isNotBlank() && userId.isNotBlank())
        val path = "places"
        emitAll(
            db.collection("places")
                .whereEqualTo("coupleId", coupleId)
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(VisitedPlace::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(displayName: String, email: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            docPath = ref.path
            val snapshot = ref.get().await()
            val safeName = displayName.trim().ifBlank { "Mi amor" }.take(60)
            val safeEmail = email.trim().take(120)
            if (!snapshot.exists()) {
                val payload = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeName)
                    if (safeEmail.isNotEmpty()) put("email", safeEmail)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun createCoupleSpace(
        coupleName: String,
        partner1Name: String,
        partner2Name: String,
        startEpochMillis: Long
    ): Result<String> {
        var docPath = "couples"
        return try {
            val uid = requireUserId()
            val safeCoupleName = coupleName.trim().ifBlank { "Gabi & Jair" }.take(60)
            val safeP1 = partner1Name.trim().ifBlank { "Jair" }.take(40)
            val safeP2 = partner2Name.trim().ifBlank { "Gabi" }.take(40)
            val safeStart = startEpochMillis.coerceIn(1L, 4102444800000L)
            val inviteCode = generateInviteCode()

            val coupleRef = db.collection("couples").document()
            docPath = coupleRef.path
            val couplePayload = mapOf(
                "ownerUid" to uid,
                "memberUids" to listOf(uid),
                "coupleName" to safeCoupleName,
                "partner1Name" to safeP1,
                "partner2Name" to safeP2,
                "inviteCode" to inviteCode,
                "startEpochMillis" to safeStart,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            coupleRef.set(couplePayload).await()

            val inviteRef = db.collection("couple_invites").document(inviteCode)
            docPath = inviteRef.path
            inviteRef.set(
                mapOf(
                    "coupleId" to coupleRef.id,
                    "ownerUid" to uid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.update(
                mapOf(
                    "coupleId" to coupleRef.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(coupleRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun joinCoupleSpaceByCode(code: String, myName: String): Result<String> {
        val cleanCode = code.trim().uppercase()
        var docPath = "couple_invites/$cleanCode"
        return try {
            val uid = requireUserId()
            require(cleanCode.matches(Regex("^[A-Z0-9]{6}$"))) {
                "El código debe tener 6 letras o números."
            }
            val inviteSnap = db.collection("couple_invites").document(cleanCode).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalArgumentException("No encontramos ningún espacio con ese código."))
            }
            val coupleId = inviteSnap.getString("coupleId")
                ?: return Result.failure(IllegalStateException("Código de invitación inválido."))

            val coupleRef = db.collection("couples").document(coupleId)
            docPath = coupleRef.path
            val safeMyName = myName.trim().ifBlank { "Mi amor" }.take(40)
            coupleRef.update(
                mapOf(
                    "memberUids" to FieldValue.arrayUnion(uid),
                    "partner2Name" to safeMyName,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            val userRef = db.collection("users").document(uid)
            docPath = userRef.path
            userRef.update(
                mapOf(
                    "coupleId" to coupleId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()

            Result.success(coupleId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCoupleStartDate(coupleId: String, startEpochMillis: Long): Result<Unit> {
        var docPath = "couples/$coupleId"
        return try {
            requireUserId()
            require(coupleId.isNotBlank())
            val safeStart = startEpochMillis.coerceIn(1L, 4102444800000L)
            val ref = db.collection("couples").document(coupleId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "startEpochMillis" to safeStart,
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

    suspend fun updateCoupleDetails(
        coupleId: String,
        coupleName: String,
        partner1Name: String,
        partner2Name: String
    ): Result<Unit> {
        var docPath = "couples/$coupleId"
        return try {
            requireUserId()
            require(coupleId.isNotBlank())
            val safeCouple = coupleName.trim().ifBlank { "AlwaysUs" }.take(60)
            val safeP1 = partner1Name.trim().ifBlank { "Pareja 1" }.take(40)
            val safeP2 = partner2Name.trim().take(40)
            val ref = db.collection("couples").document(coupleId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "coupleName" to safeCouple,
                    "partner1Name" to safeP1,
                    "partner2Name" to safeP2,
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

    suspend fun syncMemberUidsAcrossCollections(couple: CoupleSpace): Result<Unit> {
        if (couple.id.isBlank() || couple.memberUids.size < 2) return Result.success(Unit)
        val uid = auth.currentUser?.uid ?: return Result.success(Unit)
        return try {
            val collections = listOf("photos", "letters", "places")
            for (col in collections) {
                val snap = db.collection(col)
                    .whereEqualTo("coupleId", couple.id)
                    .whereArrayContains("memberUids", uid)
                    .get()
                    .await()
                for (doc in snap.documents) {
                    val existingMembers = (doc.get("memberUids") as? List<*>)?.filterIsInstance<String>() ?: emptyList()
                    if (existingMembers != couple.memberUids) {
                        doc.reference.update(
                            mapOf(
                                "memberUids" to couple.memberUids,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        ).await()
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "couples/${couple.id}")
            Result.failure(e)
        }
    }

    suspend fun addPhoto(
        couple: CoupleSpace,
        authorName: String,
        caption: String,
        locationLabel: String,
        takenDateLabel: String,
        imageBase64: String
    ): Result<Unit> {
        var docPath = "photos"
        return try {
            val uid = requireUserId()
            require(couple.id.isNotBlank()) { "Espacio de pareja inválido." }
            require(imageBase64.length in 10..360000) { "La imagen es demasiado grande." }
            val ref = db.collection("photos").document()
            docPath = ref.path
            val payload = mapOf(
                "coupleId" to couple.id,
                "authorUid" to uid,
                "authorName" to authorName.trim().ifBlank { "Yo" }.take(50),
                "memberUids" to couple.memberUids,
                "caption" to caption.trim().take(300),
                "locationLabel" to locationLabel.trim().take(100),
                "takenDateLabel" to takenDateLabel.trim().take(40),
                "imageBase64" to imageBase64,
                "favorite" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun togglePhotoFavorite(photoId: String, favorite: Boolean): Result<Unit> {
        val docPath = "photos/$photoId"
        return try {
            requireUserId()
            require(photoId.isNotBlank())
            db.collection("photos").document(photoId).update(
                mapOf(
                    "favorite" to favorite,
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

    suspend fun deletePhoto(photoId: String): Result<Unit> {
        val docPath = "photos/$photoId"
        return try {
            requireUserId()
            require(photoId.isNotBlank())
            db.collection("photos").document(photoId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addLetter(
        couple: CoupleSpace,
        authorName: String,
        title: String,
        body: String,
        mood: LetterMood,
        openWhenPrompt: String
    ): Result<Unit> {
        var docPath = "letters"
        return try {
            val uid = requireUserId()
            require(couple.id.isNotBlank())
            val safeTitle = title.trim().take(100)
            val safeBody = body.trim().take(4000)
            require(safeTitle.isNotEmpty() && safeBody.isNotEmpty()) {
                "Escribe un título y un mensaje para tu carta."
            }
            val ref = db.collection("letters").document()
            docPath = ref.path
            val payload = mapOf(
                "coupleId" to couple.id,
                "authorUid" to uid,
                "authorName" to authorName.trim().ifBlank { "Yo" }.take(50),
                "memberUids" to couple.memberUids,
                "title" to safeTitle,
                "body" to safeBody,
                "moodTag" to mood.label,
                "openWhenPrompt" to openWhenPrompt.trim().take(100),
                "favorite" to false,
                "opened" to false,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markLetterOpened(letterId: String): Result<Unit> {
        val docPath = "letters/$letterId"
        return try {
            requireUserId()
            require(letterId.isNotBlank())
            db.collection("letters").document(letterId).update(
                mapOf(
                    "opened" to true,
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

    suspend fun toggleLetterFavorite(letterId: String, favorite: Boolean): Result<Unit> {
        val docPath = "letters/$letterId"
        return try {
            requireUserId()
            require(letterId.isNotBlank())
            db.collection("letters").document(letterId).update(
                mapOf(
                    "favorite" to favorite,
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

    suspend fun deleteLetter(letterId: String): Result<Unit> {
        val docPath = "letters/$letterId"
        return try {
            requireUserId()
            require(letterId.isNotBlank())
            db.collection("letters").document(letterId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addPlace(
        couple: CoupleSpace,
        authorName: String,
        name: String,
        cityCountry: String,
        note: String,
        visitedDateLabel: String,
        category: PlaceCategory,
        latitude: Double,
        longitude: Double,
        googlePlaceId: String = "",
        address: String = ""
    ): Result<Unit> {
        var docPath = "places"
        return try {
            val uid = requireUserId()
            require(couple.id.isNotBlank())
            val safeName = name.trim().take(80)
            val safeCity = cityCountry.trim().take(80)
            require(safeName.isNotEmpty() && safeCity.isNotEmpty()) {
                "Escribe el nombre del lugar y la ciudad."
            }
            val safeLat = latitude.coerceIn(-90.0, 90.0)
            val safeLng = longitude.coerceIn(-180.0, 180.0)
            val ref = db.collection("places").document()
            docPath = ref.path
            val payload = buildMap<String, Any> {
                put("coupleId", couple.id)
                put("authorUid", uid)
                put("authorName", authorName.trim().ifBlank { "Yo" }.take(50))
                put("memberUids", couple.memberUids)
                put("name", safeName)
                put("cityCountry", safeCity)
                put("note", note.trim().take(500))
                put("visitedDateLabel", visitedDateLabel.trim().take(40))
                put("category", category.label)
                put("latitude", safeLat)
                put("longitude", safeLng)
                val safePlaceId = googlePlaceId.trim().take(200)
                if (safePlaceId.isNotEmpty()) put("googlePlaceId", safePlaceId)
                val safeAddress = address.trim().take(200)
                if (safeAddress.isNotEmpty()) put("address", safeAddress)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deletePlace(placeId: String): Result<Unit> {
        val docPath = "places/$placeId"
        return try {
            requireUserId()
            require(placeId.isNotBlank())
            db.collection("places").document(placeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
