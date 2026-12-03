package com.nowstation.app.station

import com.nowstation.app.core.result.AppError
import com.nowstation.app.core.result.AppResult
import com.nowstation.app.ride.domain.RideTracker
import com.nowstation.app.station.domain.Station
import com.nowstation.app.station.ui.HomeViewModel
import com.nowstation.app.station.ui.PickTarget
import com.nowstation.app.station.domain.RecentRoute
import com.nowstation.app.station.domain.LocationResult
import com.nowstation.app.station.ui.HomeNotice
import com.nowstation.app.testutil.FakeCurrentLocation
import com.nowstation.app.testutil.FakeLauncher
import com.nowstation.app.testutil.FakeRecentRouteStore
import com.nowstation.app.testutil.FakeRideRepository
import com.nowstation.app.testutil.FakeStationRepository
import com.nowstation.app.testutil.MainDispatcherRule
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock

class HomeViewModelTest {
    @get:Rule val main = MainDispatcherRule()

    private val stations = FakeStationRepository(
        listOf(
            Station("태평", listOf("수인분당선"), 37.440019, 127.127709),
            Station("강남", listOf("2호선", "신분당선"), 37.497952, 127.027619),
            Station("홍대입구", listOf("2호선"), 37.55679, 126.923708),
        ),
    )
    private val location = FakeCurrentLocation()
    private val rides = FakeRideRepository()
    private val launcher = FakeLauncher()
    private val recent = FakeRecentRouteStore()
    private val vm by lazy { HomeViewModel(stations, RideTracker(rides, Clock.systemUTC()), launcher, recent, location) }

    private fun pickRoute(origin: Station, destination: Station) {
        vm.edit(PickTarget.ORIGIN)
        vm.pick(origin)
        vm.edit(PickTarget.DESTINATION)
        vm.pick(destination)
    }

    @Test
    fun `입력이 멈추면 한 번만 찾는다`() = runTest(main.dispatcher) {
        vm.onQueryChange("태")
        vm.onQueryChange("태평")
        advanceTimeBy(HomeViewModel.SEARCH_DELAY_MILLIS + 1)

        assertEquals(listOf("", "태평"), stations.queries)
        assertEquals(listOf("태평"), vm.state.value.results.map { it.name })
    }

    @Test
    fun `칸을 누르면 검색이 열리고, 역을 고르면 닫혀 홈으로 돌아간다`() = runTest(main.dispatcher) {
        advanceUntilIdle()
        vm.edit(PickTarget.ORIGIN)
        assertTrue(vm.state.value.searching)

        vm.pick(stations.stations[0])

        assertEquals("태평", vm.state.value.origin?.name)
        assertEquals(false, vm.state.value.searching)
        assertEquals("내릴 역도 골라야 시작", false, vm.state.value.canStart)

        vm.edit(PickTarget.DESTINATION)
        vm.pick(stations.stations[1])
        assertTrue(vm.state.value.canStart)
    }

    @Test
    fun `바꾸기를 누르면 타는 역과 내릴 역이 서로 바뀐다(퇴근길)`() = runTest(main.dispatcher) {
        advanceUntilIdle()
        assertEquals(false, vm.state.value.canSwap)
        vm.edit(PickTarget.ORIGIN)
        vm.pick(stations.stations[0])
        vm.edit(PickTarget.DESTINATION)
        vm.pick(stations.stations[1])

        vm.swap()

        assertEquals("강남", vm.state.value.origin?.name)
        assertEquals("태평", vm.state.value.destination?.name)
    }

    @Test
    fun `내릴 역을 고르지 않으면 시작할 수 없다`() = runTest(main.dispatcher) {
        advanceUntilIdle()
        vm.edit(PickTarget.ORIGIN)
        vm.pick(stations.stations[0])

        assertEquals(false, vm.state.value.canStart)
        vm.start()
        advanceUntilIdle()
        assertEquals(null, rides.lastStart)
    }

    @Test
    fun `내릴 역 없이 저장된 옛 최근 경로는 타는 역만 채운다`() = runTest(main.dispatcher) {
        recent.routes = listOf(RecentRoute(stations.stations[0], null))
        advanceUntilIdle()

        vm.useRecent(vm.state.value.recent[0])
        advanceUntilIdle()

        assertEquals(null, rides.lastStart)
        assertEquals("태평", vm.state.value.origin?.name)
        assertEquals(null, vm.state.value.destination)
        assertEquals(false, vm.state.value.canStart)
    }

    @Test
    fun `타는 역과 내릴 역이 같으면 시작할 수 없다`() = runTest(main.dispatcher) {
        advanceUntilIdle()
        vm.edit(PickTarget.ORIGIN)
        vm.pick(stations.stations[1])
        vm.edit(PickTarget.DESTINATION)
        vm.pick(stations.stations[1])

        assertTrue(vm.state.value.sameStation)
        assertEquals(false, vm.state.value.canStart)
        vm.start()
        advanceUntilIdle()
        assertEquals(null, rides.lastStart)
    }

    @Test
    fun `내릴 역만 골랐을 때 바꾸면 타는 역이 된다`() = runTest(main.dispatcher) {
        advanceUntilIdle()
        vm.edit(PickTarget.DESTINATION)
        vm.pick(stations.stations[1])
        assertTrue(vm.state.value.canSwap)

        vm.swap()

        assertEquals("강남", vm.state.value.origin?.name)
        assertEquals(null, vm.state.value.destination)
        assertEquals(false, vm.state.value.canStart)
    }

    @Test
    fun `지원 노선을 받아 온다`() = runTest(main.dispatcher) {
        vm // 만들어질 때 받아 온다
        advanceUntilIdle()
        assertEquals(listOf("2호선", "수인분당선", "신분당선"), vm.state.value.lines)
    }

    @Test
    fun `지원 노선을 못 받아도 오류를 띄우지 않는다`() = runTest(main.dispatcher) {
        stations.linesResult = AppResult.Error(AppError.Network)
        vm
        advanceUntilIdle()
        assertEquals(emptyList<String>(), vm.state.value.lines)
        assertNull(vm.state.value.message)
    }

    @Test
    fun `시작에 성공하면 서비스를 띄우고 홈을 비운다`() = runTest(main.dispatcher) {
        advanceUntilIdle()
        pickRoute(stations.stations[0], stations.stations[1])

        vm.start()
        advanceUntilIdle()

        assertEquals(1, launcher.started)
        assertNull(vm.state.value.origin)
    }

    @Test
    fun `시작에 실패하면 서버가 준 이유를 보여 준다`() = runTest(main.dispatcher) {
        rides.startResult = AppResult.Error(AppError.BadRequest("모르는 역: 태평"))
        advanceUntilIdle()
        pickRoute(stations.stations[0], stations.stations[1])

        vm.start()
        advanceUntilIdle()

        assertEquals(0, launcher.started)
        assertEquals("모르는 역: 태평", vm.state.value.message)
    }

    @Test
    fun `탑승을 시작해 홈을 비워도 역 목록은 다시 보여 준다(탑승을 끝내고 돌아왔을 때)`() = runTest(main.dispatcher) {
        advanceUntilIdle()
        pickRoute(stations.stations[0], stations.stations[1])

        vm.start()
        advanceUntilIdle()

        assertEquals(stations.stations.size, vm.state.value.results.size)
    }

    @Test
    fun `시작에 성공한 경로만 최근 경로 맨 앞에 저장한다`() = runTest(main.dispatcher) {
        recent.routes = listOf(RecentRoute(stations.stations[1], null))
        advanceUntilIdle()
        pickRoute(stations.stations[0], stations.stations[1])
        vm.start()
        advanceUntilIdle()

        assertEquals(listOf("태평", "강남"), recent.routes.map { it.origin.name })
        assertEquals(listOf("태평", "강남"), vm.state.value.recent.map { it.origin.name })

        rides.startResult = AppResult.Error(AppError.Network)
        pickRoute(stations.stations[1], stations.stations[0])
        vm.start()
        advanceUntilIdle()
        assertEquals(listOf("태평", "강남"), recent.routes.map { it.origin.name })
    }

    @Test
    fun `최근 경로를 누르면 칸에만 채우고, 시작은 사용자가 누른다(바꾸기로 귀갓길)`() = runTest(main.dispatcher) {
        recent.routes = listOf(RecentRoute(stations.stations[0], stations.stations[1]))
        advanceUntilIdle()

        vm.useRecent(vm.state.value.recent[0])
        advanceUntilIdle()
        assertEquals(0, launcher.started)
        assertEquals(null, rides.lastStart)
        assertEquals("태평", vm.state.value.origin?.name)
        assertEquals("강남", vm.state.value.destination?.name)

        vm.swap()
        vm.start()
        advanceUntilIdle()
        assertEquals("강남" to "태평", rides.lastStart)
    }

    // 내 위치로 타는 역 채우기(개발자 요청 2026-12-03): 켤 때는 조용히, 버튼은 결과를 알린다

    private val nearTaepyeong = LocationResult.Located(37.4412, 127.1285)
    private val nearHongdae = LocationResult.Located(37.5575, 126.9245)
    private val farAway = LocationResult.Located(37.4800, 127.1000)

    @Test
    fun `앱을 켜면 가장 가까운 역을 타는 역에 채우고 거리를 보여 준다`() = runTest(main.dispatcher) {
        location.result = nearTaepyeong
        vm
        advanceUntilIdle()
        assertEquals("태평", vm.state.value.origin?.name)
        assertEquals(149, vm.state.value.originMeters)
        assertNull("켤 때는 안내를 띄우지 않는다", vm.state.value.notice)
    }

    @Test
    fun `켤 때 권한이 없거나 1km 안에 역이 없으면 조용히 비워 둔다`() = runTest(main.dispatcher) {
        location.result = LocationResult.NoPermission
        vm
        advanceUntilIdle()
        assertNull(vm.state.value.origin)
        assertNull(vm.state.value.notice)

        val other = HomeViewModel(stations, RideTracker(rides, Clock.systemUTC()), launcher, recent, FakeCurrentLocation(farAway))
        advanceUntilIdle()
        assertNull(other.state.value.origin)
        assertNull(other.state.value.notice)
    }

    @Test
    fun `켤 때 위치를 찾는 사이 사용자가 타는 역을 고르면 덮어쓰지 않는다`() = runTest(main.dispatcher) {
        location.result = nearTaepyeong
        location.gate = kotlinx.coroutines.CompletableDeferred()
        vm
        advanceUntilIdle()
        vm.edit(PickTarget.ORIGIN)
        vm.pick(stations.stations[1])
        location.gate!!.complete(Unit)
        advanceUntilIdle()
        assertEquals("강남", vm.state.value.origin?.name)
        assertNull(vm.state.value.originMeters)
    }

    @Test
    fun `홍대에 와서 위치 버튼을 누르면 타는 역만 홍대입구로 바꾸고 알린다`() = runTest(main.dispatcher) {
        location.result = nearTaepyeong
        vm
        advanceUntilIdle()
        vm.edit(PickTarget.DESTINATION)
        vm.pick(stations.stations[1])

        location.result = nearHongdae
        vm.locate()
        assertTrue("찾는 동안 버튼이 돈다", vm.state.value.locating)
        advanceUntilIdle()
        assertEquals("홍대입구", vm.state.value.origin?.name)
        assertEquals("강남", vm.state.value.destination?.name)
        assertEquals(HomeNotice.Moved("홍대입구"), vm.state.value.notice)
        assertEquals(false, vm.state.value.locating)
        assertEquals("역 목록은 한 번만 받는다", 1, stations.allCalls)
    }

    @Test
    fun `버튼을 눌렀는데 1km 안에 역이 없거나 권한이 없으면 타는 역은 그대로 두고 알린다`() = runTest(main.dispatcher) {
        location.result = nearTaepyeong
        vm
        advanceUntilIdle()

        location.result = farAway
        vm.locate()
        advanceUntilIdle()
        assertEquals("태평", vm.state.value.origin?.name)
        assertEquals(HomeNotice.NoneNearby, vm.state.value.notice)

        vm.dismissNotice()
        location.result = LocationResult.NoPermission
        vm.locate()
        advanceUntilIdle()
        assertEquals(HomeNotice.NeedPermission, vm.state.value.notice)
    }

    @Test
    fun `직접 고르거나 바꾸기를 누르면 위치에서 몇 m 표시는 사라진다`() = runTest(main.dispatcher) {
        location.result = nearTaepyeong
        vm
        advanceUntilIdle()
        vm.swap()
        assertNull(vm.state.value.originMeters)
        vm.swap()
        assertNull("다시 바꿔도 직접 고른 것과 같다", vm.state.value.originMeters)
    }
}
