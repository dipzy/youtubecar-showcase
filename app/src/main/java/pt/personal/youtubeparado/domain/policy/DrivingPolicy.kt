package pt.personal.youtubeparado.domain.policy

import pt.personal.youtubeparado.domain.model.DrivingMode

object DrivingPolicy {
    private const val MOVING_THRESHOLD_MPS = 1.0f

    fun fromSpeedMps(speedMps: Float?): DrivingMode {
        if (speedMps == null) return DrivingMode.UnknownBlocked
        return if (speedMps < MOVING_THRESHOLD_MPS) DrivingMode.Parked else DrivingMode.Driving
    }
}