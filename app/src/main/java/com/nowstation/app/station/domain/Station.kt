package com.nowstation.app.station.domain

import com.nowstation.app.core.result.AppResult

/** 역 이름과 지나는 노선(표시 이름: 2호선, 수인분당선). 좌표는 내 위치에서 가까운 역을 고를 때만 쓴다(최근 경로 등 저장된 역엔 없음). */
data class Station(val name: String, val lines: List<String>, val lat: Double? = null, val lon: Double? = null)

interface StationRepository {
    suspend fun search(query: String): AppResult<List<Station>>
    suspend fun lines(): AppResult<List<String>>
    /** 좌표가 있는 전체 역(가까운 역을 폰 안에서 고르려고). */
    suspend fun all(): AppResult<List<Station>>
}
