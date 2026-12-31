package com.example.util

data class CityPreset(
    val name: String,
    val cityCountry: String,
    val latitude: Double,
    val longitude: Double
)

object WorldMapData {

    // Simplified continent polygons in (longitude, latitude) degrees for stylized vector world map
    val continentPolygons: List<List<Pair<Float, Float>>> = listOf(
        // North America & Central America
        listOf(
            -168f to 65f, -162f to 70f, -140f to 70f, -125f to 72f, -95f to 70f,
            -80f to 63f, -64f to 60f, -55f to 52f, -65f to 44f, -75f to 36f,
            -81f to 25f, -83f to 30f, -90f to 29f, -97f to 26f, -96f to 19f,
            -87f to 21f, -88f to 16f, -83f to 14f, -83f to 9f, -78f to 8f,
            -85f to 10f, -92f to 15f, -105f to 20f, -110f to 24f, -114f to 31f,
            -117f to 32f, -123f to 38f, -125f to 48f, -135f to 57f, -152f to 60f,
            -162f to 56f
        ),
        // Greenland
        listOf(
            -52f to 60f, -43f to 60f, -35f to 68f, -20f to 76f, -25f to 82f,
            -50f to 82f, -68f to 77f, -55f to 69f
        ),
        // South America
        listOf(
            -78f to 9f, -72f to 12f, -62f to 10f, -50f to 1f, -35f to -6f,
            -38f to -14f, -42f to -23f, -48f to -28f, -53f to -34f, -62f to -40f,
            -67f to -50f, -68f to -55f, -74f to -53f, -74f to -43f, -71f to -30f,
            -70f to -18f, -77f to -12f, -81f to -5f, -79f to 2f
        ),
        // Europe
        listOf(
            -9f to 37f, -9f to 43f, -2f to 44f, -4f to 48f, 2f to 51f,
            8f to 54f, 8f to 58f, 5f to 61f, 15f to 69f, 28f to 71f,
            40f to 68f, 58f to 69f, 60f to 55f, 45f to 47f, 38f to 45f,
            29f to 41f, 23f to 37f, 18f to 40f, 15f to 38f, 12f to 42f,
            7f to 44f, 3f to 42f, -5f to 36f
        ),
        // Great Britain & Ireland
        listOf(
            -6f to 50f, 1f to 51f, -1f to 55f, -5f to 58f, -7f to 56f, -5f to 52f
        ),
        // Africa
        listOf(
            -17f to 15f, -13f to 28f, -6f to 36f, 10f to 37f, 20f to 32f,
            32f to 31f, 42f to 12f, 51f to 12f, 45f to 2f, 40f to -10f,
            35f to -24f, 28f to -33f, 18f to -35f, 14f to -22f, 12f to -6f,
            9f to 4f, 2f to 6f, -8f to 5f, -16f to 11f
        ),
        // Madagascar
        listOf(
            49f to -12f, 50f to -18f, 47f to -25f, 44f to -24f, 45f to -16f
        ),
        // Asia (mainland)
        listOf(
            29f to 41f, 42f to 42f, 52f to 40f, 58f to 55f, 70f to 72f,
            105f to 77f, 140f to 73f, 175f to 66f, 162f to 59f, 142f to 54f,
            135f to 44f, 129f to 35f, 121f to 39f, 121f to 30f, 114f to 22f,
            108f to 16f, 104f to 10f, 100f to 13f, 103f to 2f, 98f to 8f,
            92f to 21f, 82f to 15f, 77f to 8f, 72f to 20f, 66f to 25f,
            56f to 26f, 50f to 29f, 59f to 22f, 52f to 15f, 44f to 13f,
            35f to 28f, 36f to 37f
        ),
        // Japan
        listOf(
            130f to 32f, 136f to 34f, 141f to 39f, 145f to 44f, 140f to 42f, 133f to 35f
        ),
        // Indonesia / Maritime SE Asia
        listOf(
            96f to 5f, 105f to -6f, 114f to -8f, 118f to -4f, 116f to 4f, 104f to 0f
        ),
        // Australia
        listOf(
            114f to -22f, 129f to -14f, 136f to -12f, 142f to -11f, 149f to -20f,
            153f to -28f, 150f to -37f, 140f to -38f, 131f to -32f, 122f to -34f,
            115f to -34f, 113f to -26f
        ),
        // New Zealand
        listOf(
            167f to -46f, 173f to -41f, 178f to -37f, 175f to -41f, 170f to -46f
        )
    )

    val popularCities: List<CityPreset> = listOf(
        CityPreset("Ciudad de México", "México", 19.4326, -99.1332),
        CityPreset("Cancún", "México", 21.1619, -86.8515),
        CityPreset("Playa del Carmen", "México", 20.6296, -87.0739),
        CityPreset("Guadalajara", "México", 20.6597, -103.3496),
        CityPreset("Monterrey", "México", 25.6866, -100.3161),
        CityPreset("Oaxaca", "México", 17.0732, -96.7266),
        CityPreset("Puerto Vallarta", "México", 20.6534, -105.2253),
        CityPreset("San Miguel de Allende", "México", 20.9144, -100.7452),
        CityPreset("Bogotá", "Colombia", 4.7110, -74.0721),
        CityPreset("Medellín", "Colombia", 6.2442, -75.5812),
        CityPreset("Cartagena", "Colombia", 10.3910, -75.4794),
        CityPreset("Buenos Aires", "Argentina", -34.6037, -58.3816),
        CityPreset("Bariloche", "Argentina", -41.1335, -71.3103),
        CityPreset("Mendoza", "Argentina", -32.8895, -68.8458),
        CityPreset("Santiago", "Chile", -33.4489, -70.6693),
        CityPreset("Valparaíso", "Chile", -33.0472, -71.6127),
        CityPreset("Lima", "Perú", -12.0464, -77.0428),
        CityPreset("Cusco / Machu Picchu", "Perú", -13.5319, -71.9675),
        CityPreset("Río de Janeiro", "Brasil", -22.9068, -43.1729),
        CityPreset("São Paulo", "Brasil", -23.5505, -46.6333),
        CityPreset("San José", "Costa Rica", 9.9281, -84.0907),
        CityPreset("Panamá", "Panamá", 8.9824, -79.5199),
        CityPreset("Punta Cana", "República Dominicana", 18.5601, -68.3725),
        CityPreset("San Juan", "Puerto Rico", 18.4655, -66.1057),
        CityPreset("Madrid", "España", 40.4168, -3.7038),
        CityPreset("Barcelona", "España", 41.3874, 2.1686),
        CityPreset("Sevilla", "España", 37.3891, -5.9845),
        CityPreset("Valencia", "España", 39.4699, -0.3763),
        CityPreset("París", "Francia", 48.8566, 2.3522),
        CityPreset("Roma", "Italia", 41.9028, 12.4964),
        CityPreset("Venecia", "Italia", 45.4408, 12.3155),
        CityPreset("Florencia", "Italia", 43.7696, 11.2558),
        CityPreset("Londres", "Reino Unido", 51.5072, -0.1276),
        CityPreset("Ámsterdam", "Países Bajos", 52.3676, 4.9041),
        CityPreset("Lisboa", "Portugal", 38.7223, -9.1393),
        CityPreset("Santorini", "Grecia", 36.3932, 25.4615),
        CityPreset("Nueva York", "Estados Unidos", 40.7128, -74.0060),
        CityPreset("Los Ángeles", "Estados Unidos", 34.0522, -118.2437),
        CityPreset("Miami", "Estados Unidos", 25.7617, -80.1918),
        CityPreset("San Francisco", "Estados Unidos", 37.7749, -122.4194),
        CityPreset("Toronto", "Canadá", 43.6532, -79.3832),
        CityPreset("Tokio", "Japón", 35.6762, 139.6503),
        CityPreset("Kioto", "Japón", 35.0116, 135.7681),
        CityPreset("Seúl", "Corea del Sur", 37.5665, 126.9780),
        CityPreset("Bali", "Indonesia", -8.3405, 115.0920),
        CityPreset("Sídney", "Australia", -33.8688, 151.2093)
    )
}
