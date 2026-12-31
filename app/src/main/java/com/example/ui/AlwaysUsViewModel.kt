package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AlwaysUsRepository
import com.example.data.CouplePhoto
import com.example.data.CoupleSpace
import com.example.data.LetterMood
import com.example.data.LoveLetter
import com.example.data.PlaceCategory
import com.example.data.UiState
import com.example.data.VisitedPlace
import com.example.util.ImageCompression
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class AlwaysUsViewModel(
    private val repository: AlwaysUsRepository,
    val currentUserId: String,
    val currentUserDisplayName: String,
    val currentUserEmail: String
) : ViewModel() {

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private var lastSyncedMemberKey: String? = null

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserDisplayName, currentUserEmail)
        }
    }

    private fun <T> Flow<T>.asUiStateFlow(
        tag: String,
        fallbackError: String,
        initial: UiState<T> = UiState.Loading
    ): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(tag, fallbackError, rootError)
                emit(UiState.Error(rootError.localizedMessage ?: fallbackError))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = initial
            )

    val coupleState: StateFlow<UiState<CoupleSpace?>> = repository.observeCouple(currentUserId)
        .map { couple ->
            if (couple != null && couple.memberUids.size == 2) {
                val memberKey = "${couple.id}:${couple.memberUids.joinToString(",")}"
                if (lastSyncedMemberKey != memberKey) {
                    lastSyncedMemberKey = memberKey
                    viewModelScope.launch {
                        repository.syncMemberUidsAcrossCollections(couple)
                    }
                }
            }
            couple
        }
        .asUiStateFlow(
            tag = "AlwaysUsCoupleVM",
            fallbackError = "No se pudo cargar tu espacio de pareja."
        )

    private val activeCoupleFlow: Flow<CoupleSpace?> = coupleState
        .map { state -> (state as? UiState.Success)?.data }
        .distinctUntilChanged { old, new -> old?.id == new?.id }

    val photosState: StateFlow<UiState<List<CouplePhoto>>> = activeCoupleFlow
        .flatMapLatest { couple ->
            if (couple == null) flowOf(emptyList())
            else repository.observePhotos(couple.id, currentUserId)
        }
        .asUiStateFlow(
            tag = "AlwaysUsPhotosVM",
            fallbackError = "No se pudo cargar el álbum de fotos."
        )

    val lettersState: StateFlow<UiState<List<LoveLetter>>> = activeCoupleFlow
        .flatMapLatest { couple ->
            if (couple == null) flowOf(emptyList())
            else repository.observeLetters(couple.id, currentUserId)
        }
        .asUiStateFlow(
            tag = "AlwaysUsLettersVM",
            fallbackError = "No se pudieron cargar las cartas."
        )

    val placesState: StateFlow<UiState<List<VisitedPlace>>> = activeCoupleFlow
        .flatMapLatest { couple ->
            if (couple == null) flowOf(emptyList())
            else repository.observePlaces(couple.id, currentUserId)
        }
        .asUiStateFlow(
            tag = "AlwaysUsPlacesVM",
            fallbackError = "No se pudieron cargar los lugares del mapa."
        )

    fun clearMessages() {
        _feedbackMessage.value = null
        _errorMessage.value = null
    }

    fun createCoupleSpace(
        coupleName: String,
        partner1Name: String,
        partner2Name: String,
        startEpochMillis: Long
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.createCoupleSpace(
                coupleName = coupleName,
                partner1Name = partner1Name,
                partner2Name = partner2Name,
                startEpochMillis = startEpochMillis
            )
            _isSubmitting.value = false
            result.onSuccess {
                _feedbackMessage.value = "Espacio AlwaysUs creado con éxito"
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "No se pudo crear el espacio."
            }
        }
    }

    fun joinCoupleSpace(code: String, myName: String) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.joinCoupleSpaceByCode(code, myName)
            _isSubmitting.value = false
            result.onSuccess {
                _feedbackMessage.value = "¡Te uniste al espacio de tu pareja!"
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "No se pudo unir con ese código."
            }
        }
    }

    fun updateStartDate(coupleId: String, newStartEpochMillis: Long) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.updateCoupleStartDate(coupleId, newStartEpochMillis)
            _isSubmitting.value = false
            result.onSuccess {
                _feedbackMessage.value = "Fecha de inicio actualizada"
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "No se pudo actualizar la fecha."
            }
        }
    }

    fun updateCoupleDetails(
        coupleId: String,
        coupleName: String,
        partner1Name: String,
        partner2Name: String
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.updateCoupleDetails(coupleId, coupleName, partner1Name, partner2Name)
            _isSubmitting.value = false
            result.onSuccess {
                _feedbackMessage.value = "Datos de pareja guardados"
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "No se pudieron guardar los cambios."
            }
        }
    }

    fun addPhotoFromUri(
        context: Context,
        couple: CoupleSpace,
        uri: Uri,
        caption: String,
        locationLabel: String,
        takenDateLabel: String,
        onComplete: () -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val base64 = ImageCompression.compressUriToBase64(context.applicationContext, uri)
            if (base64 == null) {
                _isSubmitting.value = false
                _errorMessage.value = "No pudimos procesar esa imagen. Intenta con otra."
                return@launch
            }
            val result = repository.addPhoto(
                couple = couple,
                authorName = resolveAuthorName(couple),
                caption = caption,
                locationLabel = locationLabel,
                takenDateLabel = takenDateLabel,
                imageBase64 = base64
            )
            _isSubmitting.value = false
            result.onSuccess {
                _feedbackMessage.value = "Foto guardada en su álbum"
                onComplete()
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "No se pudo guardar la foto."
            }
        }
    }

    fun togglePhotoFavorite(photo: CouplePhoto) {
        viewModelScope.launch {
            repository.togglePhotoFavorite(photo.id, !photo.favorite)
                .onFailure { err ->
                    _errorMessage.value = err.localizedMessage ?: "No se pudo actualizar favorito."
                }
        }
    }

    fun deletePhoto(photoId: String) {
        viewModelScope.launch {
            repository.deletePhoto(photoId)
                .onSuccess { _feedbackMessage.value = "Foto eliminada" }
                .onFailure { err -> _errorMessage.value = err.localizedMessage ?: "No se pudo eliminar la foto." }
        }
    }

    fun addLetter(
        couple: CoupleSpace,
        title: String,
        body: String,
        mood: LetterMood,
        openWhenPrompt: String,
        onComplete: () -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.addLetter(
                couple = couple,
                authorName = resolveAuthorName(couple),
                title = title,
                body = body,
                mood = mood,
                openWhenPrompt = openWhenPrompt
            )
            _isSubmitting.value = false
            result.onSuccess {
                _feedbackMessage.value = "Carta enviada con cariño"
                onComplete()
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "No se pudo enviar la carta."
            }
        }
    }

    fun markLetterOpened(letter: LoveLetter) {
        if (letter.opened) return
        viewModelScope.launch {
            repository.markLetterOpened(letter.id)
        }
    }

    fun toggleLetterFavorite(letter: LoveLetter) {
        viewModelScope.launch {
            repository.toggleLetterFavorite(letter.id, !letter.favorite)
                .onFailure { err ->
                    _errorMessage.value = err.localizedMessage ?: "No se pudo actualizar favorito."
                }
        }
    }

    fun deleteLetter(letterId: String) {
        viewModelScope.launch {
            repository.deleteLetter(letterId)
                .onSuccess { _feedbackMessage.value = "Carta eliminada" }
                .onFailure { err -> _errorMessage.value = err.localizedMessage ?: "No se pudo eliminar la carta." }
        }
    }

    fun addPlace(
        couple: CoupleSpace,
        name: String,
        cityCountry: String,
        note: String,
        visitedDateLabel: String,
        category: PlaceCategory,
        latitude: Double,
        longitude: Double,
        googlePlaceId: String = "",
        address: String = "",
        onComplete: () -> Unit
    ) {
        if (_isSubmitting.value) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.addPlace(
                couple = couple,
                authorName = resolveAuthorName(couple),
                name = name,
                cityCountry = cityCountry,
                note = note,
                visitedDateLabel = visitedDateLabel,
                category = category,
                latitude = latitude,
                longitude = longitude,
                googlePlaceId = googlePlaceId,
                address = address
            )
            _isSubmitting.value = false
            result.onSuccess {
                _feedbackMessage.value = "Lugar añadido al mapa"
                onComplete()
            }.onFailure { err ->
                _errorMessage.value = err.localizedMessage ?: "No se pudo guardar el lugar."
            }
        }
    }

    fun deletePlace(placeId: String) {
        viewModelScope.launch {
            repository.deletePlace(placeId)
                .onSuccess { _feedbackMessage.value = "Lugar eliminado del mapa" }
                .onFailure { err -> _errorMessage.value = err.localizedMessage ?: "No se pudo eliminar el lugar." }
        }
    }

    private fun resolveAuthorName(couple: CoupleSpace): String {
        return when {
            couple.ownerUid == currentUserId && couple.partner1Name.isNotBlank() -> couple.partner1Name
            couple.ownerUid != currentUserId && couple.partner2Name.isNotBlank() -> couple.partner2Name
            currentUserDisplayName.isNotBlank() -> currentUserDisplayName
            else -> "Yo"
        }
    }
}
