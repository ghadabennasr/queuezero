package com.queuezero.app.data.remote

import org.junit.Assert.assertEquals
import org.junit.Test

class ApiConfigTest {

    @Test
    fun theEmulatorAndARealPhoneUseDifferentAddresses() {
        assertEquals("http://10.0.2.2:8081/", ApiConfig.baseUrl("ranchu"))
        assertEquals("http://localhost:8081/", ApiConfig.baseUrl("qcom"))
    }
}
