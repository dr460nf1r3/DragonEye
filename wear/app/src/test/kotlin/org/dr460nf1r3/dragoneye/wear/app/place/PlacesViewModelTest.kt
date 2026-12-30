package org.dr460nf1r3.dragoneye.wear.app.place

import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.wear.PhoneTarget
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERT
import org.junit.Assert.assertEquals
import org.junit.Test

class PlacesViewModelTest {
    private val viewModel = PlacesViewModel()
    private val alert = WatchPlace.Alert(PhoneTarget(SAMPLE_PROFILE.id, SAMPLE_WATCH_ALERT.fingerprint))
    private val next = WatchPlace.Alert(alert.target.copy(profile = ProfileId("work")))

    @Test
    fun `a second tap while the screen opens does not open it again`() {
        viewModel.open(alert)
        viewModel.open(alert)

        assertEquals(listOf(WatchPlace.Alerts, alert), viewModel.places.value)
    }

    @Test
    fun `only the screen on top can close, and the list stays`() {
        viewModel.open(alert)
        viewModel.open(next)

        viewModel.leave(alert)
        assertEquals(listOf(WatchPlace.Alerts, alert, next), viewModel.places.value)

        viewModel.leave(next)
        viewModel.leave(alert)
        viewModel.leave(WatchPlace.Alerts)
        assertEquals(listOf(WatchPlace.Alerts), viewModel.places.value)
    }
}
