package com.queuezero.app.ui.details

import com.queuezero.app.FakeAlertApi
import com.queuezero.app.FakeLocationApi
import com.queuezero.app.data.repository.AlertRepository
import com.queuezero.app.data.repository.LocationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AlertCardTest {

    private val api = FakeAlertApi()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun openOffice() = LocationDetailViewModel(
        LocationRepository(FakeLocationApi(), Json),
        AlertRepository(api, Json),
        locationId = 1
    )

    @Test
    fun settingAndRemovingAnAlert() {
        val viewModel = openOffice()
        viewModel.setAlert(10)
        assertEquals(10, viewModel.state.value.alert.minutes)
        assertEquals(10, openOffice().state.value.alert.minutes)

        viewModel.setAlert(null)
        assertNull(viewModel.state.value.alert.minutes)
        assertEquals(emptyMap<Long, Int>(), api.limits)
    }

    @Test
    fun aWaitThatIsAlreadyShortSaysSo() {
        api.currentWait = 3
        val viewModel = openOffice()
        viewModel.setAlert(10)
        assertNull(viewModel.state.value.alert.minutes)
        assertNotNull(viewModel.state.value.alert.message)
    }

    @Test
    fun aFailureKeepsTheOldAlertAndShowsWhy() {
        api.limits[1] = 20
        val viewModel = openOffice()
        api.failing = true
        viewModel.setAlert(5)
        assertEquals(20, viewModel.state.value.alert.minutes)
        assertFalse(viewModel.state.value.alert.isSaving)
        assertNotNull(viewModel.state.value.alert.error)
    }
}
