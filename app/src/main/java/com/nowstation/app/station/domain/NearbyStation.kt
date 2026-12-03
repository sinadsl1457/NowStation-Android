package com.nowstation.app.station.domain

import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * 내 위치에서 가장 가까운 역(폰 안에서만 고른다. 위치는 서버로 보내지 않음).
 * [MAX_METERS]보다 멀면 없음: 엉뚱한 역을 타는 역에 채우지 않게(개발자 결정: 1km, 걸어서 15분 안쪽).
 */
data class NearbyStation(val station: Station, val meters: Int) {
    companion object {
        const val MAX_METERS = 1_000

        fun find(stations: List<Station>, lat: Double, lon: Double): NearbyStation? =
            stations.mapNotNull { s ->
                val sLat = s.lat ?: return@mapNotNull null
                val sLon = s.lon ?: return@mapNotNull null
                NearbyStation(s, distanceMeters(lat, lon, sLat, sLon).roundToInt())
            }.minByOrNull { it.meters }?.takeIf { it.meters <= MAX_METERS }

        /** 두 점 사이 거리(하버사인, 지구 반지름 6,371km). */
        private fun distanceMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2).let { it * it } +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).let { it * it }
            return 2 * 6_371_000.0 * asin(sqrt(a))
        }
    }
}
