package com.nowstation.app.station

import com.nowstation.app.station.domain.NearbyStation
import com.nowstation.app.station.domain.Station
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NearbyStationTest {
    // 서버 coords.json과 같은 값(서울시 역사 정보)
    private val taepyeong = Station("태평", listOf("수인분당선"), 37.440019, 127.127709)
    private val moran = Station("모란", listOf("수인분당선"), 37.432052, 127.129087)
    private val hongdae = Station("홍대입구", listOf("2호선"), 37.55679, 126.923708)
    private val noCoords = Station("좌표없음", listOf("2호선"))
    private val all = listOf(noCoords, moran, hongdae, taepyeong)

    @Test
    fun `가장 가까운 역과 거리(미터)를 고른다`() {
        // 태평역 3번 출구 근처
        val found = NearbyStation.find(all, 37.4412, 127.1285)
        assertEquals("태평", found?.station?.name)
        assertEquals(149, found?.meters)
    }

    @Test
    fun `홍대에 오면 홍대입구`() {
        assertEquals("홍대입구", NearbyStation.find(all, 37.5575, 126.9245)?.station?.name)
    }

    @Test
    fun `1km 안에 역이 없으면 없음(좌표 없는 역은 건너뜀)`() {
        assertNull(NearbyStation.find(all, 37.4800, 127.1000))
        assertNull(NearbyStation.find(listOf(noCoords), 37.440019, 127.127709))
    }
}
