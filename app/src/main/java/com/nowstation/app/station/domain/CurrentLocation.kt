package com.nowstation.app.station.domain

/** 지금 내 위치를 한 번 묻는다. 홈 화면 ViewModel이 Context를 모르게 인터페이스로 둔다. */
interface CurrentLocation {
    suspend fun get(): LocationResult
}

sealed interface LocationResult {
    data class Located(val lat: Double, val lon: Double) : LocationResult
    /** 위치 권한이 없다(거절했거나 아직 안 물음). */
    data object NoPermission : LocationResult
    /** 위치를 끄고 있거나 시간 안에 못 잡음. */
    data object Unavailable : LocationResult
}
