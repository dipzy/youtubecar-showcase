package pt.personal.youtubeparado.domain.playback

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import pt.personal.youtubeparado.domain.model.DrivingMode
import pt.personal.youtubeparado.domain.model.mayShowVideoOnCar

class PlaybackCoordinatorTest {
    @Test
    fun `driving mode gates video surface`() {
        assertTrue(DrivingMode.Parked.mayShowVideoOnCar())
        assertFalse(DrivingMode.Driving.mayShowVideoOnCar())
        assertFalse(DrivingMode.UnknownBlocked.mayShowVideoOnCar())
    }
}