package com.queuezero.app.ui.map

import com.queuezero.app.FakeLocationApi
import com.queuezero.app.data.repository.LocationRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import kotlinx.serialization.json.Json
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MapViewModelTest {

    private val api = FakeLocationApi()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun openMap() = MapViewModel(LocationRepository(api, Json))

    @Test
    fun tappingAnOfficeSelectsItAndTappingElsewhereClosesIt() {
        val viewModel = openMap()
        viewModel.select(2)
        assertEquals("Office 2", viewModel.state.value.selected?.name)

        viewModel.select(null)
        assertNull(viewModel.state.value.selected)
    }

    @Test
    fun aFailureIsShownAndRetryRecovers() {
        api.failing = true
        val viewModel = openMap()
        assertNotNull(viewModel.state.value.errorMessage)

        api.failing = false
        viewModel.load()
        assertNull(viewModel.state.value.errorMessage)
        assertEquals(2, viewModel.state.value.locations?.size)
    }
}
