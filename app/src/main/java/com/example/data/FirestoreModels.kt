package com.example.data

import android.util.Log
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val coupleId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CoupleSpace(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val memberUids: List<String> = emptyList(),
    val coupleName: String = "Gabi & Jair",
    val partner1Name: String = "Jair",
    val partner2Name: String = "Gabi",
    val inviteCode: String = "",
    val startEpochMillis: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CouplePhoto(
    @DocumentId val id: String = "",
    val coupleId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val memberUids: List<String> = emptyList(),
    val caption: String = "",
    val locationLabel: String = "",
    val takenDateLabel: String = "",
    val imageBase64: String = "",
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class LetterMood(val label: String) {
    AMOR("Amor"),
    GRACIAS("Gracias"),
    TE_EXTRANO("Te extraño"),
    ANIVERSARIO("Aniversario"),
    SORPRESA("Sorpresa");

    companion object {
        fun fromRaw(raw: String): LetterMood =
            entries.firstOrNull { it.label == raw } ?: AMOR
    }
}

@Keep
@IgnoreExtraProperties
data class LoveLetter(
    @DocumentId val id: String = "",
    val coupleId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val memberUids: List<String> = emptyList(),
    val title: String = "",
    val body: String = "",
    val moodTag: String = LetterMood.AMOR.label,
    val openWhenPrompt: String = "",
    val favorite: Boolean = false,
    val opened: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class PlaceCategory(val label: String) {
    RESTAURANTE("Restaurante"),
    CAFE("Café"),
    PRIMERA_CITA("Primera cita"),
    VIAJE("Viaje"),
    PLAYA("Playa"),
    CIUDAD("Ciudad"),
    ESPECIAL("Especial");

    companion object {
        fun fromRaw(raw: String): PlaceCategory =
            entries.firstOrNull { it.label == raw } ?: ESPECIAL
    }
}

@Keep
@IgnoreExtraProperties
data class VisitedPlace(
    @DocumentId val id: String = "",
    val coupleId: String = "",
    val authorUid: String = "",
    val authorName: String = "",
    val memberUids: List<String> = emptyList(),
    val name: String = "",
    val cityCountry: String = "",
    val note: String = "",
    val visitedDateLabel: String = "",
    val category: String = PlaceCategory.ESPECIAL.label,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val googlePlaceId: String = "",
    val address: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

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
