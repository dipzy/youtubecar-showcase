package pt.personal.youtubeparado.domain.policy

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import pt.personal.youtubeparado.domain.model.DrivingMode

class DrivingPolicyTest {
    @Test
    fun `null speed blocks video`() {
        assertThat(DrivingPolicy.fromSpeedMps(null)).isEqualTo(DrivingMode.UnknownBlocked)
    }

    @Test
    fun `low speed is parked`() {
        assertThat(DrivingPolicy.fromSpeedMps(0.2f)).isEqualTo(DrivingMode.Parked)
        assertThat(DrivingPolicy.fromSpeedMps(0.99f)).isEqualTo(DrivingMode.Parked)
    }

    @Test
    fun `threshold speed is driving`() {
        assertThat(DrivingPolicy.fromSpeedMps(1f)).isEqualTo(DrivingMode.Driving)
    }

    @Test
    fun `high speed is driving`() {
        assertThat(DrivingPolicy.fromSpeedMps(5f)).isEqualTo(DrivingMode.Driving)
    }
}