package com.example.util

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.location.Address
import android.location.Geocoder
import android.net.Uri
import android.os.Build
import android.util.Log
import com.example.BuildConfig
import com.example.data.PlaceCategory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

data class PlaceSearchSuggestion(
    val id: String,
    val name: String,
    val address: String,
    val cityCountry: String,
    val latitude: Double,
    val longitude: Double,
    val suggestedCategory: PlaceCategory,
    val rating: Double? = null,
    val typeLabel: String = "",
    val isGooglePlace: Boolean = false
)

object GooglePlacesClient {

    private const val TAG = "GooglePlacesClient"
    private const val PLACES_SEARCH_URL = "https://places.googleapis.com/v1/places:searchText"

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    fun hasConfiguredMapsApiKey(): Boolean {
        val key = BuildConfig.MAPS_API_KEY.trim()
        return key.isNotEmpty() &&
            key != "MY_GOOGLE_MAPS_API_KEY" &&
            !key.startsWith("YOUR_")
    }

    suspend fun searchPlaces(
        context: Context,
        query: String,
        biasLat: Double? = null,
        biasLng: Double? = null,
        includedType: String? = null
    ): List<PlaceSearchSuggestion> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        if (cleanQuery.length < 2) return@withContext emptyList()

        val apiResults = if (hasConfiguredMapsApiKey()) {
            searchWithGooglePlacesNew(
                query = cleanQuery,
                biasLat = biasLat,
                biasLng = biasLng,
                includedType = includedType
            )
        } else {
            emptyList()
        }

        if (apiResults.isNotEmpty()) {
            return@withContext apiResults
        }

        // Graceful fallback via Android Geocoder + popular presets when API key is not configured yet
        val geocoderResults = searchWithGeocoder(context, cleanQuery)
        if (geocoderResults.isNotEmpty()) {
            return@withContext geocoderResults
        }

        WorldMapData.popularCities.filter {
            it.name.contains(cleanQuery, ignoreCase = true) ||
                it.cityCountry.contains(cleanQuery, ignoreCase = true)
        }.take(6).map { preset ->
            PlaceSearchSuggestion(
                id = "preset_${preset.name}_${preset.cityCountry}",
                name = preset.name,
                address = "${preset.name}, ${preset.cityCountry}",
                cityCountry = "${preset.name}, ${preset.cityCountry}",
                latitude = preset.latitude,
                longitude = preset.longitude,
                suggestedCategory = PlaceCategory.CIUDAD,
                isGooglePlace = false
            )
        }
    }

    private fun searchWithGooglePlacesNew(
        query: String,
        biasLat: Double?,
        biasLng: Double?,
        includedType: String?
    ): List<PlaceSearchSuggestion> {
        return try {
            val jsonBody = JSONObject().apply {
                put("textQuery", query)
                put("languageCode", "es")
                put("maxResultCount", 8)
                if (!includedType.isNullOrBlank()) {
                    put("includedType", includedType)
                }
                if (biasLat != null && biasLng != null) {
                    put(
                        "locationBias",
                        JSONObject().put(
                            "circle",
                            JSONObject()
                                .put(
                                    "center",
                                    JSONObject()
                                        .put("latitude", biasLat)
                                        .put("longitude", biasLng)
                                )
                                .put("radius", 30000.0)
                        )
                    )
                }
            }

            val mediaType = "application/json; charset=utf-8".toMediaType()
            val request = Request.Builder()
                .url(PLACES_SEARCH_URL)
                .post(jsonBody.toString().toRequestBody(mediaType))
                .addHeader("Content-Type", "application/json")
                .addHeader("X-Goog-Api-Key", BuildConfig.MAPS_API_KEY.trim())
                .addHeader(
                    "X-Goog-FieldMask",
                    "places.id,places.displayName,places.formattedAddress,places.shortFormattedAddress,places.location,places.types,places.primaryTypeDisplayName,places.rating"
                )
                .build()

            httpClient.newCall(request).execute().use { response ->
                val rawBody = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    Log.w(TAG, "Places API error ${response.code}: $rawBody")
                    return emptyList()
                }
                val root = JSONObject(rawBody)
                val placesArray = root.optJSONArray("places") ?: return emptyList()
                buildList {
                    for (i in 0 until placesArray.length()) {
                        val item = placesArray.optJSONObject(i) ?: continue
                        val id = item.optString("id", "").trim()
                        val displayName = item.optJSONObject("displayName")?.optString("text", "").orEmpty().trim()
                        val formattedAddress = item.optString("formattedAddress", "").trim()
                        val shortAddress = item.optString("shortFormattedAddress", "").trim()
                        val loc = item.optJSONObject("location") ?: continue
                        val lat = loc.optDouble("latitude", Double.NaN)
                        val lng = loc.optDouble("longitude", Double.NaN)
                        if (displayName.isEmpty() || lat.isNaN() || lng.isNaN()) continue

                        val typesJson = item.optJSONArray("types")
                        val category = inferCategory(typesJson)
                        val typeLabel = item.optJSONObject("primaryTypeDisplayName")?.optString("text", "").orEmpty()
                        val rating = if (item.has("rating") && !item.isNull("rating")) item.optDouble("rating") else null
                        val address = shortAddress.ifBlank { formattedAddress }
                        val cityCountry = extractCityCountry(formattedAddress.ifBlank { address })

                        add(
                            PlaceSearchSuggestion(
                                id = id.ifBlank { "gp_${lat}_${lng}" },
                                name = displayName,
                                address = address,
                                cityCountry = cityCountry.ifBlank { address.take(80) },
                                latitude = lat,
                                longitude = lng,
                                suggestedCategory = category,
                                rating = rating,
                                typeLabel = typeLabel,
                                isGooglePlace = id.isNotBlank()
                            )
                        )
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Places search failed", e)
            emptyList()
        }
    }

    suspend fun reverseGeocode(
        context: Context,
        lat: Double,
        lng: Double
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val addresses = getFromLocationCompat(context, lat, lng)
        val first = addresses.firstOrNull() ?: return@withContext ("" to "")
        val addressLine = first.getAddressLine(0).orEmpty().take(200)
        val city = listOfNotNull(
            first.locality?.takeIf { it.isNotBlank() },
            first.adminArea?.takeIf { it.isNotBlank() },
            first.countryName?.takeIf { it.isNotBlank() }
        ).distinct().take(2).joinToString(", ").take(80)
        addressLine to city.ifBlank { extractCityCountry(addressLine) }
    }

    private suspend fun searchWithGeocoder(
        context: Context,
        query: String
    ): List<PlaceSearchSuggestion> {
        val addresses = getFromLocationNameCompat(context, query)
        return addresses.mapIndexedNotNull { idx, addr ->
            val lat = addr.latitude
            val lng = addr.longitude
            val line = addr.getAddressLine(0).orEmpty()
            val feature = addr.featureName?.takeIf { it.isNotBlank() && !it.all { ch -> ch.isDigit() } }
                ?: addr.thoroughfare?.takeIf { it.isNotBlank() }
                ?: addr.locality?.takeIf { it.isNotBlank() }
                ?: line.substringBefore(",").trim()
            if (feature.isBlank()) return@mapIndexedNotNull null
            val city = listOfNotNull(
                addr.locality?.takeIf { it.isNotBlank() },
                addr.countryName?.takeIf { it.isNotBlank() }
            ).distinct().joinToString(", ").ifBlank { extractCityCountry(line) }
            PlaceSearchSuggestion(
                id = "geo_${idx}_${lat}_${lng}",
                name = feature.take(80),
                address = line.take(200),
                cityCountry = city.ifBlank { feature }.take(80),
                latitude = lat,
                longitude = lng,
                suggestedCategory = inferCategoryFromQuery(query),
                isGooglePlace = false
            )
        }
    }

    private suspend fun getFromLocationNameCompat(context: Context, query: String): List<Address> {
        if (!Geocoder.isPresent()) return emptyList()
        val locale = Locale.Builder().setLanguage("es").setRegion("MX").build()
        val geocoder = Geocoder(context, locale)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                try {
                    geocoder.getFromLocationName(query, 6) { list ->
                        if (cont.isActive) cont.resume(list)
                    }
                } catch (_: Exception) {
                    if (cont.isActive) cont.resume(emptyList())
                }
            }
        } else {
            try {
                @Suppress("DEPRECATION")
                geocoder.getFromLocationName(query, 6).orEmpty()
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    private suspend fun getFromLocationCompat(context: Context, lat: Double, lng: Double): List<Address> {
        if (!Geocoder.isPresent()) return emptyList()
        val locale = Locale.Builder().setLanguage("es").setRegion("MX").build()
        val geocoder = Geocoder(context, locale)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { cont ->
                try {
                    geocoder.getFromLocation(lat, lng, 1) { list ->
                        if (cont.isActive) cont.resume(list)
                    }
                } catch (_: Exception) {
                    if (cont.isActive) cont.resume(emptyList())
                }
            }
        } else {
            try {
                @Suppress("DEPRECATION")
                geocoder.getFromLocation(lat, lng, 1).orEmpty()
            } catch (_: Exception) {
                emptyList()
            }
        }
    }

    private fun inferCategory(typesJson: JSONArray?): PlaceCategory {
        if (typesJson == null) return PlaceCategory.ESPECIAL
        val types = buildSet {
            for (i in 0 until typesJson.length()) {
                add(typesJson.optString(i).lowercase())
            }
        }
        return when {
            types.any { it.contains("cafe") || it.contains("coffee") } -> PlaceCategory.CAFE
            types.any {
                it.contains("restaurant") ||
                    it.contains("bakery") ||
                    it.contains("bar") ||
                    it.contains("food") ||
                    it.contains("steak") ||
                    it.contains("sushi") ||
                    it.contains("pizza") ||
                    it.contains("bistro")
            } -> PlaceCategory.RESTAURANTE
            types.any { it.contains("beach") } -> PlaceCategory.PLAYA
            types.any { it == "locality" || it.startsWith("administrative_area") || it == "country" } -> PlaceCategory.CIUDAD
            types.any { it.contains("lodging") || it.contains("hotel") || it.contains("tourist_attraction") || it.contains("airport") } -> PlaceCategory.VIAJE
            else -> PlaceCategory.ESPECIAL
        }
    }

    private fun inferCategoryFromQuery(query: String): PlaceCategory {
        val q = query.lowercase()
        return when {
            q.contains("café") || q.contains("cafe") || q.contains("coffee") -> PlaceCategory.CAFE
            q.contains("restaur") || q.contains("taco") || q.contains("pizza") || q.contains("sushi") || q.contains("bistro") || q.contains("cenar") -> PlaceCategory.RESTAURANTE
            q.contains("playa") || q.contains("beach") -> PlaceCategory.PLAYA
            else -> PlaceCategory.ESPECIAL
        }
    }

    private fun extractCityCountry(formattedAddress: String): String {
        val parts = formattedAddress.split(",").map { it.trim() }.filter { it.isNotBlank() }
        return when {
            parts.size >= 2 -> parts.takeLast(2).joinToString(", ").take(80)
            parts.size == 1 -> parts[0].take(80)
            else -> ""
        }
    }

    fun openInGoogleMaps(
        context: Context,
        name: String,
        address: String,
        lat: Double,
        lng: Double,
        googlePlaceId: String
    ) {
        val queryText = if (address.isNotBlank()) "$name, $address" else "$lat,$lng"
        val builder = Uri.parse("https://www.google.com/maps/search/?api=1")
            .buildUpon()
            .appendQueryParameter("query", queryText)
        if (googlePlaceId.isNotBlank()) {
            builder.appendQueryParameter("query_place_id", googlePlaceId)
        }
        val uri = builder.build()
        launchMapsIntent(context, uri)
    }

    fun openDirectionsInGoogleMaps(
        context: Context,
        lat: Double,
        lng: Double
    ) {
        val navUri = Uri.parse("google.navigation:q=$lat,$lng")
        try {
            val intent = Intent(Intent.ACTION_VIEW, navUri).apply {
                setPackage("com.google.android.apps.maps")
            }
            context.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            val webUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng")
            launchMapsIntent(context, webUri)
        }
    }

    private fun launchMapsIntent(context: Context, uri: Uri) {
        try {
            val mapsIntent = Intent(Intent.ACTION_VIEW, uri).apply {
                setPackage("com.google.android.apps.maps")
            }
            context.startActivity(mapsIntent)
        } catch (_: ActivityNotFoundException) {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, uri))
            } catch (_: Exception) {
                // No handler available
            }
        }
    }
}
