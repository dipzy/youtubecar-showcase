package pt.personal.youtubeparado.domain.model

/** Parado = vídeo permitido no ecrã do carro; em movimento = só áudio/controlos. */
enum class DrivingMode {
    Parked,
    Driving,
    UnknownBlocked,
}

fun DrivingMode.mayShowVideoOnCar(): Boolean = this == DrivingMode.Parked