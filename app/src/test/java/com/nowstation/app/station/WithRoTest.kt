package com.nowstation.app.station

import com.nowstation.app.station.ui.withRo
import org.junit.Assert.assertEquals
import org.junit.Test

class WithRoTest {
    @Test fun `받침이 있으면 으로`() = assertEquals("태평으로", withRo("태평"))
    @Test fun `받침이 없으면 로`() = assertEquals("홍대입구로", withRo("홍대입구"))
    @Test fun `ㄹ 받침이면 로`() = assertEquals("서울로", withRo("서울"))
}
