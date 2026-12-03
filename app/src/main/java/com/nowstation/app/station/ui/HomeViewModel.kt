package com.nowstation.app.station.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nowstation.app.core.result.AppError
import com.nowstation.app.core.result.AppResult
import com.nowstation.app.ride.domain.RideTracker
import com.nowstation.app.ride.service.RideServiceLauncher
import com.nowstation.app.station.domain.CurrentLocation
import com.nowstation.app.station.domain.LocationResult
import com.nowstation.app.station.domain.NearbyStation
import com.nowstation.app.station.domain.RecentRoute
import com.nowstation.app.station.domain.RecentRouteStore
import com.nowstation.app.station.domain.Station
import com.nowstation.app.station.domain.StationRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** 위치 버튼을 누른 결과. 화면 아래에 잠깐 띄운다(켤 때 자동으로 찾을 때는 띄우지 않음: 집이 역에서 멀면 매번 뜨게 됨). */
sealed interface HomeNotice {
    data class Moved(val station: String) : HomeNotice
    data object NoneNearby : HomeNotice
    data object NeedPermission : HomeNotice
}

/** 지금 고르는 칸: 타는 역 또는 내릴 역(둘 다 골라야 시작). */
enum class PickTarget { ORIGIN, DESTINATION }

data class HomeUiState(
    val target: PickTarget = PickTarget.ORIGIN,
    /** 역 검색 화면이 열려 있나(홈 위에 덮음). */
    val searching: Boolean = false,
    val query: String = "",
    val results: List<Station> = emptyList(),
    val origin: Station? = null,
    val destination: Station? = null,
    val recent: List<RecentRoute> = emptyList(),
    /** 지원 노선. 받아 오지 못하면 비워 두고 홈에서 그 칸을 숨긴다. */
    val lines: List<String> = emptyList(),
    val isStarting: Boolean = false,
    val message: String? = null,
    /** 타는 역을 내 위치로 채웠으면 그 역까지 거리(m). 직접 고르면 지운다. */
    val originMeters: Int? = null,
    /** 위치 버튼으로 찾는 중. */
    val locating: Boolean = false,
    val notice: HomeNotice? = null,
) {
    /** 같은 역을 두 칸에 고름(바꾸기·다시 고르다 생김). 시작하지 않고 카드에 알린다. */
    val sameStation: Boolean get() = origin != null && origin.name == destination?.name
    /** 내릴 역도 필수(사용자 결정: 내릴 역 알림이 이 앱의 목적). */
    val canStart: Boolean get() = origin != null && destination != null && !isStarting && !sameStation
    val canSwap: Boolean get() = (origin != null || destination != null) && !isStarting
}

/** 홈: 역을 검색해 출발역(과 내릴 역)을 고르고 탑승을 시작한다. */
@HiltViewModel
class HomeViewModel @Inject constructor(
    private val stations: StationRepository,
    private val tracker: RideTracker,
    private val launcher: RideServiceLauncher,
    private val recentStore: RecentRouteStore,
    private val location: CurrentLocation,
) : ViewModel() {

    private val _state = MutableStateFlow(HomeUiState())
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private var searchJob: Job? = null

    /** 좌표가 있는 전체 역. 처음 위치를 찾을 때 한 번 받는다. */
    private var allStations: List<Station>? = null

    init {
        _state.update { it.copy(recent = recentStore.load()) }
        search("")
        // 앱을 켜면 내 위치에서 가까운 역을 타는 역으로(개발자 요청)
        fillFromLocation()
        viewModelScope.launch {
            (stations.lines() as? AppResult.Success)?.let { r -> _state.update { it.copy(lines = r.data) } }
        }
    }

    /** 입력이 잠깐 멈추면 찾는다(글자마다 서버를 부르지 않게). */
    fun onQueryChange(query: String) {
        _state.update { it.copy(query = query) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(SEARCH_DELAY_MILLIS)
            search(query)
        }
    }

    /** 고르면 검색을 닫고 홈으로. 내릴 역은 선택이라 자동으로 열지 않는다. */
    fun pick(station: Station) {
        _state.update {
            when (it.target) {
                PickTarget.ORIGIN -> it.copy(origin = station, originMeters = null, query = "", searching = false)
                PickTarget.DESTINATION -> it.copy(destination = station, query = "", searching = false)
            }
        }
        search("")
    }

    fun edit(target: PickTarget) {
        _state.update { it.copy(target = target, query = "", searching = true) }
        search("")
    }

    fun closeSearch() {
        _state.update { it.copy(query = "", searching = false) }
        search("")
    }

    /** 타는 역과 내릴 역을 바꾼다(태평 → 강남으로 출근했으면 퇴근길은 강남 → 태평). */
    fun swap() = _state.update { it.copy(origin = it.destination, destination = it.origin, originMeters = null) }

    fun dismissMessage() = _state.update { it.copy(message = null) }

    fun dismissNotice() = _state.update { it.copy(notice = null) }

    /** 위치 버튼: 지금 있는 곳에서 가장 가까운 역으로 타는 역만 바꾼다(홍대에 와서 누르면 홍대입구, 내릴 역은 그대로). */
    fun locate() {
        if (_state.value.locating || _state.value.isStarting) return
        _state.update { it.copy(locating = true, notice = null) }
        viewModelScope.launch {
            val result = nearby()
            _state.update {
                when (result) {
                    is Found -> it.copy(origin = result.near.station, originMeters = result.near.meters, locating = false, notice = HomeNotice.Moved(result.near.station.name))
                    NotFound.NoPermission -> it.copy(locating = false, notice = HomeNotice.NeedPermission)
                    NotFound.Far -> it.copy(locating = false, notice = HomeNotice.NoneNearby)
                    NotFound.Failed -> it.copy(locating = false, message = "위치를 찾지 못했어요. 잠시 후 다시 눌러 주세요")
                }
            }
        }
    }

    /** 켤 때·가이드에서 위치를 허용한 뒤: 타는 역이 비어 있을 때만 채우고, 못 찾으면 조용히 비워 둔다(집이 역에서 멀면 매번 안내가 뜨게 됨). */
    fun fillFromLocation() {
        viewModelScope.launch {
            val found = nearby() as? Found ?: return@launch
            _state.update { if (it.origin == null) it.copy(origin = found.near.station, originMeters = found.near.meters) else it }
        }
    }

    private sealed interface Nearby
    private data class Found(val near: NearbyStation) : Nearby
    private enum class NotFound : Nearby { NoPermission, Far, Failed }

    private suspend fun nearby(): Nearby {
        val here = when (val r = location.get()) {
            is LocationResult.Located -> r
            LocationResult.NoPermission -> return NotFound.NoPermission
            LocationResult.Unavailable -> return NotFound.Failed
        }
        val list = allStations ?: when (val r = stations.all()) {
            is AppResult.Success -> r.data.also { allStations = it }
            is AppResult.Error -> return NotFound.Failed
        }
        return NearbyStation.find(list, here.lat, here.lon)?.let { Found(it) } ?: NotFound.Far
    }

    /**
     * 최근 경로를 누르면 칸에 채우기만 한다. 시작은 사용자가 누른다(사용자 피드백: 바로 출발하면 예상과 다르고,
     * 귀갓길은 채운 뒤 바꾸기를 누르는 게 자연스럽다).
     */
    fun useRecent(route: RecentRoute) {
        if (_state.value.isStarting) return
        _state.update { it.copy(origin = route.origin, destination = route.destination, originMeters = null) }
    }

    /** 예약 알림의 "탑승 시작": 그 경로를 칸에 채우고 바로 시작한다. */
    fun startRoute(origin: Station, destination: Station) {
        if (_state.value.isStarting) return
        _state.update { it.copy(origin = origin, destination = destination, originMeters = null, searching = false, query = "") }
        start()
    }

    fun start() {
        val current = _state.value
        val origin = current.origin ?: return
        if (!current.canStart) return
        _state.update { it.copy(isStarting = true) }
        viewModelScope.launch {
            when (val result = tracker.start(origin.name, current.destination?.name)) {
                is AppResult.Success -> {
                    launcher.start()
                    val recent = RecentRoute.push(current.recent, RecentRoute(origin, current.destination))
                    recentStore.save(recent)
                    // 탑승을 끝내고 홈으로 돌아왔을 때 빈 목록이 보이지 않게 다시 채운다
                    _state.update { HomeUiState(recent = recent, lines = it.lines) }
                    search("")
                }
                is AppResult.Error -> _state.update { it.copy(isStarting = false, message = messageOf(result.error)) }
            }
        }
    }

    private fun search(query: String) {
        viewModelScope.launch {
            when (val result = stations.search(query.trim())) {
                is AppResult.Success -> _state.update { if (it.query.trim() == query.trim()) it.copy(results = result.data) else it }
                is AppResult.Error -> _state.update { it.copy(message = messageOf(result.error)) }
            }
        }
    }

    private fun messageOf(error: AppError) = when (error) {
        AppError.Network -> "서버에 연결할 수 없어요"
        is AppError.BadRequest -> error.message
        else -> "잠시 후 다시 시도해 주세요"
    }

    companion object {
        const val SEARCH_DELAY_MILLIS = 250L
    }
}
