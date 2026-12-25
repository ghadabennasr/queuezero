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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FavoriteButtonTest {

    private val api = FakeLocationApi()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun openOffice() = LocationDetailViewModel(
        LocationRepository(api, Json),
        AlertRepository(FakeAlertApi(), Json),
        locationId = 1
    )

    @Test
    fun aSavedOfficeOpensAsSaved() {
        api.favoriteIds += 1
        assertEquals(true, openOffice().state.value.isFavorite)
    }

    @Test
    fun tappingSavesAndTappingAgainRemoves() {
        val viewModel = openOffice()
        assertEquals(false, viewModel.state.value.isFavorite)

        viewModel.toggleFavorite()
        assertEquals(true, viewModel.state.value.isFavorite)
        assertEquals(setOf(1L), api.favoriteIds)

        viewModel.toggleFavorite()
        assertEquals(false, viewModel.state.value.isFavorite)
        assertEquals(emptySet<Long>(), api.favoriteIds)
    }

    @Test
    fun aFailedSaveKeepsTheOldStateAndShowsWhy() {
        val viewModel = openOffice()
        api.failing = true
        viewModel.toggleFavorite()
        assertEquals(false, viewModel.state.value.isFavorite)
        assertEquals(false, viewModel.state.value.isSavingFavorite)
        assertNotNull(viewModel.state.value.favoriteError)
    }

    @Test
    fun theButtonStaysHiddenWhenFavoritesCannotBeLoaded() {
        api.failing = true
        assertNull(openOffice().state.value.isFavorite)
    }
}
