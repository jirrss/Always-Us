package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Explore
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.data.PlaceCategory
import com.example.data.VisitedPlace
import com.example.util.GooglePlacesClient
import com.example.util.PlaceSearchSuggestion
import com.example.util.TimeTogetherCalculator
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.Dash
import com.google.android.gms.maps.model.Gap
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.PointOfInterest
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.maps.android.compose.rememberUpdatedMarkerState
import kotlinx.coroutines.launch

private data class PlaceDraft(
    val name: String = "",
    val cityCountry: String = "",
    val address: String = "",
    val googlePlaceId: String = "",
    val category: PlaceCategory = PlaceCategory.RESTAURANTE,
    val latitude: Double = 19.4326,
    val longitude: Double = -99.1332,
    val fromMapTap: Boolean = false
)

@Composable
fun MapPlacesScreen(
    places: List<VisitedPlace>,
    isSubmitting: Boolean,
    onAddPlace: (
        name: String,
        cityCountry: String,
        note: String,
        visitedDateLabel: String,
        category: PlaceCategory,
        lat: Double,
        lng: Double,
        googlePlaceId: String,
        address: String,
        onDone: () -> Unit
    ) -> Unit,
    onDeletePlace: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val keyboardController = LocalSoftwareKeyboardController.current

    var showMapView by remember { mutableStateOf(true) }
    var selectedCategoryFilter by remember { mutableStateOf<PlaceCategory?>(null) }
    var selectedPlace by remember { mutableStateOf<VisitedPlace?>(null) }
    var isTapPinMode by remember { mutableStateOf(false) }
    var pendingDraft by remember { mutableStateOf<PlaceDraft?>(null) }

    // Google Maps search bar state
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<PlaceSearchSuggestion>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }
    var hasSearchedOnce by remember { mutableStateOf(false) }

    val filteredPlaces = remember(places, selectedCategoryFilter) {
        if (selectedCategoryFilter == null) places
        else places.filter { it.category == selectedCategoryFilter?.label }
    }

    val initialTarget = remember(places.firstOrNull()?.id) {
        places.firstOrNull()?.let { LatLng(it.latitude, it.longitude) } ?: LatLng(19.4326, -99.1332)
    }
    val initialZoom = remember(places.isEmpty()) {
        if (places.isEmpty()) 11f else 12f
    }
    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(initialTarget, initialZoom)
    }

    var hasLocationPermission by remember {
        mutableStateOf(hasAnyLocationPermission(context))
    }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val granted = perms[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            perms[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        hasLocationPermission = granted
        if (granted) {
            getLastKnownLatLng(context)?.let { latLng ->
                scope.launch {
                    cameraPositionState.animate(CameraUpdateFactory.newLatLngZoom(latLng, 15f))
                }
            }
        }
    }

    val mapsKeyConfigured = remember { GooglePlacesClient.hasConfiguredMapsApiKey() }

    fun executePlaceSearch(includedType: String? = null) {
        val q = searchQuery.trim()
        if (q.length < 2) return
        keyboardController?.hide()
        scope.launch {
            isSearching = true
            hasSearchedOnce = true
            val center = cameraPositionState.position.target
            searchResults = GooglePlacesClient.searchPlaces(
                context = context,
                query = q,
                biasLat = center.latitude,
                biasLng = center.longitude,
                includedType = includedType
            )
            isSearching = false
        }
    }

    fun openDraftFromMapCoordinate(latLng: LatLng, suggestedName: String = "", poiId: String = "", suggestedCat: PlaceCategory = PlaceCategory.ESPECIAL) {
        scope.launch {
            val (address, cityCountry) = GooglePlacesClient.reverseGeocode(context, latLng.latitude, latLng.longitude)
            pendingDraft = PlaceDraft(
                name = suggestedName,
                cityCountry = cityCountry.ifBlank { address.take(60) },
                address = address,
                googlePlaceId = poiId,
                category = suggestedCat,
                latitude = latLng.latitude,
                longitude = latLng.longitude,
                fromMapTap = true
            )
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier.widthIn(max = 720.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Mapa de Gabi & Jair",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "${places.size} ${if (places.size == 1) "lugar guardado" else "lugares guardados"}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    SingleChoiceSegmentedButtonRow {
                        SegmentedButton(
                            selected = showMapView,
                            onClick = { showMapView = true },
                            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                            icon = {
                                Icon(Icons.Filled.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("map_view_toggle")
                        ) {
                            Text("Mapa")
                        }
                        SegmentedButton(
                            selected = !showMapView,
                            onClick = {
                                showMapView = false
                                isTapPinMode = false
                            },
                            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                            icon = {
                                Icon(Icons.AutoMirrored.Filled.FormatListBulleted, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            modifier = Modifier.testTag("list_view_toggle")
                        ) {
                            Text("Lista")
                        }
                    }
                }

                // Google Maps Restaurant & Place Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = {
                        searchQuery = it
                        if (it.isBlank()) {
                            searchResults = emptyList()
                            hasSearchedOnce = false
                        }
                    },
                    placeholder = { Text("Buscar restaurante o lugar en Google Maps...") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Filled.Search,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isSearching) {
                                CircularProgressIndicator(
                                    modifier = Modifier
                                        .padding(end = 8.dp)
                                        .size(18.dp),
                                    strokeWidth = 2.dp
                                )
                            } else if (searchQuery.isNotBlank()) {
                                IconButton(onClick = {
                                    searchQuery = ""
                                    searchResults = emptyList()
                                    hasSearchedOnce = false
                                }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Limpiar búsqueda")
                                }
                            }
                            if (searchQuery.trim().length >= 2 && !isSearching) {
                                TextButton(onClick = { executePlaceSearch() }) {
                                    Text("Buscar")
                                }
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { executePlaceSearch() }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("google_maps_search_input")
                )

                // Search suggestions dropdown panel
                if (searchResults.isNotEmpty() || (hasSearchedOnce && !isSearching && searchQuery.trim().length >= 2)) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                    ) {
                        if (searchResults.isEmpty()) {
                            Text(
                                text = "No encontramos coincidencias. Puedes tocar directamente el mapa o pulsar + para registrarlo.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(14.dp)
                            )
                        } else {
                            LazyColumn {
                                items(searchResults, key = { it.id }) { suggestion ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                scope.launch {
                                                    cameraPositionState.animate(
                                                        CameraUpdateFactory.newLatLngZoom(
                                                            LatLng(suggestion.latitude, suggestion.longitude),
                                                            15.5f
                                                        )
                                                    )
                                                }
                                                pendingDraft = PlaceDraft(
                                                    name = suggestion.name,
                                                    cityCountry = suggestion.cityCountry,
                                                    address = suggestion.address,
                                                    googlePlaceId = if (suggestion.isGooglePlace) suggestion.id else "",
                                                    category = suggestion.suggestedCategory,
                                                    latitude = suggestion.latitude,
                                                    longitude = suggestion.longitude,
                                                    fromMapTap = false
                                                )
                                                searchResults = emptyList()
                                                hasSearchedOnce = false
                                            }
                                            .padding(horizontal = 14.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (suggestion.suggestedCategory == PlaceCategory.RESTAURANTE || suggestion.suggestedCategory == PlaceCategory.CAFE) {
                                                Icons.Filled.Restaurant
                                            } else {
                                                Icons.Filled.Place
                                            },
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = suggestion.name,
                                                style = MaterialTheme.typography.titleSmall,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (suggestion.address.isNotBlank()) {
                                                Text(
                                                    text = suggestion.address,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                        if (suggestion.rating != null) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(
                                                    imageVector = Icons.Filled.Star,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.secondary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                                Spacer(modifier = Modifier.width(2.dp))
                                                Text(
                                                    text = "%.1f".format(suggestion.rating),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                }
                            }
                        }
                    }
                }

                // Category filter chips for saved places
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategoryFilter == null,
                        onClick = { selectedCategoryFilter = null },
                        label = { Text("Todos (${places.size})") }
                    )
                    PlaceCategory.entries.forEach { cat ->
                        val count = places.count { it.category == cat.label }
                        FilterChip(
                            selected = selectedCategoryFilter == cat,
                            onClick = {
                                selectedCategoryFilter = if (selectedCategoryFilter == cat) null else cat
                            },
                            label = {
                                Text(if (count > 0) "${cat.label} ($count)" else cat.label)
                            }
                        )
                    }
                }

                if (!mapsKeyConfigured) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Configura MAPS_API_KEY en el panel Secrets para activar los mosaicos y búsqueda de restaurantes de Google Maps.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }

                if (showMapView) {
                    val activeSelected = selectedPlace?.let { sel ->
                        filteredPlaces.firstOrNull { it.id == sel.id }
                    } ?: filteredPlaces.firstOrNull()

                    LaunchedEffect(activeSelected?.id) {
                        if (activeSelected != null) {
                            cameraPositionState.animate(
                                CameraUpdateFactory.newLatLngZoom(
                                    LatLng(activeSelected.latitude, activeSelected.longitude),
                                    13.5f
                                )
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Card(
                            shape = RoundedCornerShape(24.dp),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                GoogleMap(
                                    modifier = Modifier.fillMaxSize(),
                                    cameraPositionState = cameraPositionState,
                                    properties = MapProperties(
                                        isMyLocationEnabled = hasLocationPermission,
                                        mapType = MapType.NORMAL
                                    ),
                                    uiSettings = MapUiSettings(
                                        zoomControlsEnabled = false,
                                        myLocationButtonEnabled = false,
                                        compassEnabled = true,
                                        mapToolbarEnabled = false
                                    ),
                                    onMapClick = { latLng ->
                                        if (isTapPinMode) {
                                            isTapPinMode = false
                                            openDraftFromMapCoordinate(latLng)
                                        }
                                    },
                                    onMapLongClick = { latLng ->
                                        isTapPinMode = false
                                        openDraftFromMapCoordinate(latLng)
                                    },
                                    onPOIClick = { poi: PointOfInterest ->
                                        isTapPinMode = false
                                        openDraftFromMapCoordinate(
                                            latLng = poi.latLng,
                                            suggestedName = poi.name.replace("\n", " ").trim(),
                                            poiId = poi.placeId,
                                            suggestedCat = PlaceCategory.RESTAURANTE
                                        )
                                    }
                                ) {
                                    // Chronological dashed route between saved places
                                    val ordered = remember(filteredPlaces) { filteredPlaces.reversed() }
                                    if (ordered.size >= 2) {
                                        Polyline(
                                            points = ordered.map { LatLng(it.latitude, it.longitude) },
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
                                            width = 6f,
                                            pattern = listOf(Dash(20f), Gap(12f))
                                        )
                                    }

                                    filteredPlaces.forEach { place ->
                                        val isSelected = activeSelected?.id == place.id
                                        Marker(
                                            state = rememberUpdatedMarkerState(
                                                position = LatLng(place.latitude, place.longitude)
                                            ),
                                            title = place.name,
                                            snippet = "${place.category} • ${place.cityCountry}",
                                            icon = BitmapDescriptorFactory.defaultMarker(
                                                if (isSelected) BitmapDescriptorFactory.HUE_ROSE
                                                else BitmapDescriptorFactory.HUE_RED
                                            ),
                                            onClick = {
                                                selectedPlace = place
                                                false
                                            }
                                        )
                                    }
                                }

                                // Top left pin-mode / POI hint pill
                                Surface(
                                    shape = CircleShape,
                                    color = if (isTapPinMode) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                                    },
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(12.dp)
                                        .clickable { isTapPinMode = !isTapPinMode }
                                        .testTag("toggle_tap_pin_mode_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (isTapPinMode) Icons.Filled.Place else Icons.Filled.Explore,
                                            contentDescription = null,
                                            tint = if (isTapPinMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isTapPinMode) {
                                                "Toca cualquier punto del mapa"
                                            } else {
                                                "Toca un lugar o marca un pin"
                                            },
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isTapPinMode) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }

                                // Top right zoom + My Location controls
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(12.dp)
                                ) {
                                    SmallFloatingActionButton(
                                        onClick = {
                                            scope.launch {
                                                cameraPositionState.animate(CameraUpdateFactory.zoomIn())
                                            }
                                        },
                                        containerColor = MaterialTheme.colorScheme.surface
                                    ) {
                                        Icon(Icons.Filled.Add, contentDescription = "Acercar mapa")
                                    }
                                    SmallFloatingActionButton(
                                        onClick = {
                                            scope.launch {
                                                cameraPositionState.animate(CameraUpdateFactory.zoomOut())
                                            }
                                        },
                                        containerColor = MaterialTheme.colorScheme.surface
                                    ) {
                                        Icon(Icons.Filled.Remove, contentDescription = "Alejar mapa")
                                    }
                                    SmallFloatingActionButton(
                                        onClick = {
                                            if (hasLocationPermission) {
                                                getLastKnownLatLng(context)?.let { latLng ->
                                                    scope.launch {
                                                        cameraPositionState.animate(
                                                            CameraUpdateFactory.newLatLngZoom(latLng, 15f)
                                                        )
                                                    }
                                                }
                                            } else {
                                                locationPermissionLauncher.launch(
                                                    arrayOf(
                                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                                        Manifest.permission.ACCESS_FINE_LOCATION
                                                    )
                                                )
                                            }
                                        },
                                        containerColor = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.testTag("my_location_button")
                                    ) {
                                        Icon(Icons.Filled.MyLocation, contentDescription = "Mi ubicación")
                                    }
                                }
                            }
                        }

                        if (activeSelected != null) {
                            PlaceMemoryCard(
                                place = activeSelected,
                                onClick = {
                                    scope.launch {
                                        cameraPositionState.animate(
                                            CameraUpdateFactory.newLatLngZoom(
                                                LatLng(activeSelected.latitude, activeSelected.longitude),
                                                15.5f
                                            )
                                        )
                                    }
                                },
                                onOpenInGoogleMaps = {
                                    GooglePlacesClient.openInGoogleMaps(
                                        context = context,
                                        name = activeSelected.name,
                                        address = activeSelected.address.ifBlank { activeSelected.cityCountry },
                                        lat = activeSelected.latitude,
                                        lng = activeSelected.longitude,
                                        googlePlaceId = activeSelected.googlePlaceId
                                    )
                                },
                                onDirections = {
                                    GooglePlacesClient.openDirectionsInGoogleMaps(
                                        context = context,
                                        lat = activeSelected.latitude,
                                        lng = activeSelected.longitude
                                    )
                                },
                                onDelete = {
                                    onDeletePlace(activeSelected.id)
                                    if (selectedPlace?.id == activeSelected.id) selectedPlace = null
                                },
                                modifier = Modifier.padding(bottom = 70.dp)
                            )
                        } else {
                            Card(
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 70.dp)
                            ) {
                                Text(
                                    text = "Busca un restaurante arriba, toca cualquier lugar en Google Maps o pulsa + para registrar su primer recuerdo.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(16.dp)
                                )
                            }
                        }
                    }
                } else {
                    if (filteredPlaces.isEmpty()) {
                        EmptyMapCard(
                            onAddClick = {
                                val target = cameraPositionState.position.target
                                pendingDraft = PlaceDraft(
                                    latitude = target.latitude,
                                    longitude = target.longitude
                                )
                            }
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(bottom = 88.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(filteredPlaces, key = { it.id }) { place ->
                                PlaceMemoryCard(
                                    place = place,
                                    onClick = {
                                        selectedPlace = place
                                        showMapView = true
                                    },
                                    onOpenInGoogleMaps = {
                                        GooglePlacesClient.openInGoogleMaps(
                                            context = context,
                                            name = place.name,
                                            address = place.address.ifBlank { place.cityCountry },
                                            lat = place.latitude,
                                            lng = place.longitude,
                                            googlePlaceId = place.googlePlaceId
                                        )
                                    },
                                    onDirections = {
                                        GooglePlacesClient.openDirectionsInGoogleMaps(
                                            context = context,
                                            lat = place.latitude,
                                            lng = place.longitude
                                        )
                                    },
                                    onDelete = { onDeletePlace(place.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                val target = cameraPositionState.position.target
                pendingDraft = PlaceDraft(
                    latitude = target.latitude,
                    longitude = target.longitude
                )
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("fab_add_place")
        ) {
            Icon(
                imageVector = Icons.Filled.AddLocationAlt,
                contentDescription = "Añadir lugar visitado"
            )
        }
    }

    pendingDraft?.let { draft ->
        AddPlaceDialog(
            initialDraft = draft,
            cameraTarget = cameraPositionState.position.target,
            isSubmitting = isSubmitting,
            onDismiss = { pendingDraft = null },
            onSave = { name, cityCountry, note, dateLabel, category, lat, lng, googlePlaceId, address ->
                onAddPlace(name, cityCountry, note, dateLabel, category, lat, lng, googlePlaceId, address) {
                    pendingDraft = null
                }
            }
        )
    }
}

@Composable
private fun PlaceMemoryCard(
    place: VisitedPlace,
    onClick: () -> Unit,
    onOpenInGoogleMaps: () -> Unit,
    onDirections: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("place_card_${place.id}")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = place.category,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (place.visitedDateLabel.isNotBlank()) {
                            Text(
                                text = place.visitedDateLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = place.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = place.address.ifBlank { place.cityCountry },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (place.note.isNotBlank()) {
                        Text(
                            text = place.note,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        imageVector = Icons.Filled.Delete,
                        contentDescription = "Eliminar lugar",
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = onOpenInGoogleMaps,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("open_in_google_maps_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ver en Maps", style = MaterialTheme.typography.labelMedium)
                }
                OutlinedButton(
                    onClick = onDirections,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Directions,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cómo llegar", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}

@Composable
private fun EmptyMapCard(onAddClick: () -> Unit) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(64.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Place,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Aún no hay lugares guardados",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Registra restaurantes, cafés o viajes desde Google Maps para recordar cada momento juntos.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(onClick = onAddClick) {
                Text("Registrar primer lugar")
            }
        }
    }
}

@Composable
private fun AddPlaceDialog(
    initialDraft: PlaceDraft,
    cameraTarget: LatLng,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (
        name: String,
        cityCountry: String,
        note: String,
        visitedDateLabel: String,
        category: PlaceCategory,
        lat: Double,
        lng: Double,
        googlePlaceId: String,
        address: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var dialogResults by remember { mutableStateOf<List<PlaceSearchSuggestion>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    var name by remember { mutableStateOf(initialDraft.name) }
    var cityCountry by remember { mutableStateOf(initialDraft.cityCountry) }
    var address by remember { mutableStateOf(initialDraft.address) }
    var googlePlaceId by remember { mutableStateOf(initialDraft.googlePlaceId) }
    var note by remember { mutableStateOf("") }
    var visitedDateLabel by remember {
        mutableStateOf(TimeTogetherCalculator.formatShortDate(System.currentTimeMillis()))
    }
    var selectedCategory by remember { mutableStateOf(initialDraft.category) }
    var latitude by remember { mutableStateOf(initialDraft.latitude) }
    var longitude by remember { mutableStateOf(initialDraft.longitude) }

    fun runDialogSearch() {
        val q = searchQuery.trim()
        if (q.length < 2) return
        scope.launch {
            isSearching = true
            dialogResults = GooglePlacesClient.searchPlaces(
                context = context,
                query = q,
                biasLat = cameraTarget.latitude,
                biasLng = cameraTarget.longitude
            )
            isSearching = false
        }
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        shape = RoundedCornerShape(28.dp),
        title = {
            Text(
                text = "Registrar restaurante o lugar",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (initialDraft.fromMapTap || googlePlaceId.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = if (googlePlaceId.isNotBlank()) {
                                "Conectado con Google Maps ✓"
                            } else {
                                "Pin en Google Maps: ${"%.4f".format(latitude)}, ${"%.4f".format(longitude)}"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Buscar en Google Maps") },
                        placeholder = { Text("Ej. Tacos Orinoco, Café Nin...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        trailingIcon = {
                            if (isSearching) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            } else if (searchQuery.trim().length >= 2) {
                                TextButton(onClick = { runDialogSearch() }) {
                                    Text("Buscar")
                                }
                            }
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { runDialogSearch() }),
                        modifier = Modifier.fillMaxWidth()
                    )

                    if (dialogResults.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            dialogResults.take(4).forEach { item ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            name = item.name.take(80)
                                            cityCountry = item.cityCountry.ifBlank { item.address }.take(80)
                                            address = item.address.take(200)
                                            googlePlaceId = if (item.isGooglePlace) item.id else ""
                                            selectedCategory = item.suggestedCategory
                                            latitude = item.latitude
                                            longitude = item.longitude
                                            dialogResults = emptyList()
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(
                                            text = item.name,
                                            style = MaterialTheme.typography.labelLarge,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (item.address.isNotBlank()) {
                                            Text(
                                                text = item.address,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 80) name = it },
                    label = { Text("Nombre del restaurante o lugar") },
                    placeholder = { Text("Ej. La Casa de Toño, Mirador...") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("place_name_input")
                )
                OutlinedTextField(
                    value = cityCountry,
                    onValueChange = { if (it.length <= 80) cityCountry = it },
                    label = { Text("Ciudad o zona") },
                    placeholder = { Text("Ej. Roma Norte, CDMX") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("place_city_input")
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { if (it.length <= 200) address = it },
                    label = { Text("Dirección (opcional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Categoría",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PlaceCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }

                OutlinedTextField(
                    value = visitedDateLabel,
                    onValueChange = { if (it.length <= 40) visitedDateLabel = it },
                    label = { Text("Fecha de visita") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { if (it.length <= 500) note = it },
                    label = { Text("Qué comieron o recuerdo (opcional)") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(name, cityCountry, note, visitedDateLabel, selectedCategory, latitude, longitude, googlePlaceId, address)
                },
                enabled = !isSubmitting && name.isNotBlank() && cityCountry.isNotBlank(),
                modifier = Modifier.testTag("save_place_button")
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("Guardar lugar")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !isSubmitting) {
                Text("Cancelar")
            }
        }
    )
}

private fun hasAnyLocationPermission(context: Context): Boolean {
    val fine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

@SuppressLint("MissingPermission")
private fun getLastKnownLatLng(context: Context): LatLng? {
    if (!hasAnyLocationPermission(context)) return null
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
    val providers = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER, LocationManager.PASSIVE_PROVIDER)
    val best = providers.mapNotNull { provider ->
        runCatching { lm.getLastKnownLocation(provider) }.getOrNull()
    }.maxByOrNull { it.time }
    return best?.let { LatLng(it.latitude, it.longitude) }
}
