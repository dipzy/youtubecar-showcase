package pt.personal.youtubeparado.phone.ui.components

import org.junit.Assert.assertTrue
import org.junit.Test
import pt.personal.youtubeparado.domain.model.DrivingMode

class DrivingStatusChipTest {
    @Test
    fun `labels mention parked and driving`() {
        assertTrue(DrivingMode.Parked.shortChipLabel(false).contains("Parado"))
        assertTrue(DrivingMode.Driving.shortChipLabel(true).contains("andar"))
        assertTrue(DrivingMode.UnknownBlocked.shortChipLabel(false).contains("GPS"))
    }
}