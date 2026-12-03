package com.nowstation.app.station.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.core.os.CancellationSignal
import com.nowstation.app.station.domain.CurrentLocation
import com.nowstation.app.station.domain.LocationResult
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.channelFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.Executor
import javax.inject.Inject
import kotlin.coroutines.resume

/**
 * 지금 위치 한 번(가까운 역 고르기용). Google Play 서비스 없이 운영체제 위치로: 새로 한 번 받고(최대 [TIMEOUT_MILLIS]),
 * 못 받으면 2분 안의 마지막 위치. 위치 값은 폰 밖으로 보내지 않는다.
 */
class AndroidCurrentLocation @Inject constructor(@ApplicationContext private val context: Context) : CurrentLocation {
    private val manager = context.getSystemService(LocationManager::class.java)

    @SuppressLint("MissingPermission") // 아래에서 권한을 확인한다
    override suspend fun get(): LocationResult {
        val granted = listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            .any { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
        if (!granted) return LocationResult.NoPermission
        if (!LocationManagerCompat.isLocationEnabled(manager)) return LocationResult.Unavailable

        val providers = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && manager.hasProvider(LocationManager.FUSED_PROVIDER)) add(LocationManager.FUSED_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.GPS_PROVIDER)
        }.filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
        if (providers.isEmpty()) return LocationResult.Unavailable

        // 출처를 모두 한꺼번에 묻고 먼저 온 값을 쓴다: 통합 위치는 값 없이 끝나거나 시간 안에 안 오기도 한다(에뮬레이터 실측: GPS만 답함)
        val fresh = withTimeoutOrNull(TIMEOUT_MILLIS) {
            channelFlow { providers.forEach { p -> launch { current(p)?.let { send(it) } } } }.firstOrNull()
        }
        if (fresh != null) return LocationResult.Located(fresh.latitude, fresh.longitude)
        // 새 값을 못 받았을 때만 최근 값. 먼저 쓰면 홍대에 와서 눌러도 2분 전 집 근처 역이 다시 잡힌다(에뮬레이터 실측)
        val now = System.currentTimeMillis()
        return providers.mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
            .filter { now - it.time < FRESH_MILLIS && it.accuracy <= GOOD_ACCURACY_METERS }
            .minByOrNull { it.accuracy }
            ?.let { LocationResult.Located(it.latitude, it.longitude) }
            ?: LocationResult.Unavailable
    }

    @SuppressLint("MissingPermission")
    private suspend fun current(provider: String): Location? = suspendCancellableCoroutine { cont ->
        val cancel = CancellationSignal()
        cont.invokeOnCancellation { cancel.cancel() }
        val direct = Executor { it.run() }
        LocationManagerCompat.getCurrentLocation(manager, provider, cancel, direct) { location ->
            if (cont.isActive) cont.resume(location)
        }
    }

    private companion object {
        const val FRESH_MILLIS = 2 * 60 * 1000L
        const val GOOD_ACCURACY_METERS = 200f
        const val TIMEOUT_MILLIS = 10_000L
    }
}
