package com.cc.SmartTraffic.data.api

import com.cc.SmartTraffic.data.model.LocationCoordinates
import com.google.gson.annotations.SerializedName
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

/**
 * OSRM Routing API Service
 * Free and open-source routing service
 */
interface OSRMRoutingApi {

    @GET("route/v1/driving/{coordinates}")
    suspend fun getRoute(
        @Path("coordinates") coordinates: String,
        @Query("overview") overview: String = "full",
        @Query("geometries") geometries: String = "geojson",
        @Query("steps") steps: Boolean = true
    ): Response<OSRMRouteResponse>
}

/**
 * OSRM API Response Models
 */
data class OSRMRouteResponse(
    @SerializedName("code") val code: String,
    @SerializedName("routes") val routes: List<OSRMRoute>,
    @SerializedName("waypoints") val waypoints: List<OSRMWaypoint>
)

data class OSRMRoute(
    @SerializedName("geometry") val geometry: OSRMGeometry,
    @SerializedName("legs") val legs: List<OSRMLeg>,
    @SerializedName("distance") val distance: Double, // in meters
    @SerializedName("duration") val duration: Double  // in seconds
)

data class OSRMGeometry(
    @SerializedName("coordinates") val coordinates: List<List<Double>>,
    @SerializedName("type") val type: String
)

data class OSRMLeg(
    @SerializedName("steps") val steps: List<OSRMStep>,
    @SerializedName("distance") val distance: Double,
    @SerializedName("duration") val duration: Double
)

data class OSRMStep(
    @SerializedName("geometry") val geometry: OSRMGeometry,
    @SerializedName("maneuver") val maneuver: OSRMManeuver,
    @SerializedName("name") val name: String?,
    @SerializedName("distance") val distance: Double,
    @SerializedName("duration") val duration: Double
)

data class OSRMManeuver(
    @SerializedName("location") val location: List<Double>,
    @SerializedName("type") val type: String,
    @SerializedName("instruction") val instruction: String?
)

data class OSRMWaypoint(
    @SerializedName("location") val location: List<Double>,
    @SerializedName("name") val name: String?
)

/**
 * Routing Service that uses OSRM
 */
object RoutingService {

    private const val OSRM_BASE_URL = "https://router.project-osrm.org/"

    private val retrofit = Retrofit.Builder()
        .baseUrl(OSRM_BASE_URL)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    private val api = retrofit.create(OSRMRoutingApi::class.java)

    /**
     * Get route between two points
     * Returns actual road coordinates
     */
    suspend fun getRoute(
        start: LocationCoordinates,
        destination: LocationCoordinates
    ): Result<List<LocationCoordinates>> {
        return try {
            // Format: longitude,latitude;longitude,latitude
            val coordinates =
                "${start.longitude},${start.latitude};${destination.longitude},${destination.latitude}"

            val response = api.getRoute(coordinates)

            if (response.isSuccessful && response.body() != null) {
                val route = response.body()!!

                if (route.code == "Ok" && route.routes.isNotEmpty()) {
                    // Convert GeoJSON coordinates to LocationCoordinates
                    val routeCoordinates = route.routes[0].geometry.coordinates.map { coord ->
                        // OSRM returns [longitude, latitude]
                        LocationCoordinates(
                            latitude = coord[1],
                            longitude = coord[0]
                        )
                    }
                    Result.success(routeCoordinates)
                } else {
                    Result.failure(Exception("No route found: ${route.code}"))
                }
            } else {
                Result.failure(Exception("Routing API error: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Get route with detailed steps
     */
    suspend fun getDetailedRoute(
        start: LocationCoordinates,
        destination: LocationCoordinates
    ): Result<RouteDetails> {
        return try {
            val coordinates =
                "${start.longitude},${start.latitude};${destination.longitude},${destination.latitude}"

            val response = api.getRoute(coordinates)

            if (response.isSuccessful && response.body() != null) {
                val route = response.body()!!

                if (route.code == "Ok" && route.routes.isNotEmpty()) {
                    val osrmRoute = route.routes[0]

                    // Extract all coordinates from geometry
                    val pathCoordinates = osrmRoute.geometry.coordinates.map { coord ->
                        LocationCoordinates(
                            latitude = coord[1],
                            longitude = coord[0]
                        )
                    }

                    // Extract turn-by-turn instructions
                    val instructions = mutableListOf<String>()
                    osrmRoute.legs.forEach { leg ->
                        leg.steps.forEach { step ->
                            step.maneuver.instruction?.let { instructions.add(it) }
                        }
                    }

                    val routeDetails = RouteDetails(
                        path = pathCoordinates,
                        distanceMeters = osrmRoute.distance,
                        durationSeconds = osrmRoute.duration,
                        instructions = instructions
                    )

                    Result.success(routeDetails)
                } else {
                    Result.failure(Exception("No route found: ${route.code}"))
                }
            } else {
                Result.failure(Exception("Routing API error: ${response.code()}"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

/**
 * Detailed route information
 */
data class RouteDetails(
    val path: List<LocationCoordinates>,
    val distanceMeters: Double,
    val durationSeconds: Double,
    val instructions: List<String>
) {
    val distanceKm: Double get() = distanceMeters / 1000.0
    val durationMinutes: Double get() = durationSeconds / 60.0
}
