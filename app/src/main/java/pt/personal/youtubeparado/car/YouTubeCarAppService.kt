package pt.personal.youtubeparado.car

import androidx.car.app.CarAppService
import androidx.car.app.Session
import androidx.car.app.validation.HostValidator
import dagger.hilt.android.AndroidEntryPoint

/**
 * Serviço Car App Library (categoria NAVIGATION) para obter superfície gráfica no Android Auto.
 * Em builds debug aceita qualquer host — adequado a sideload pessoal; ver README.
 */
@AndroidEntryPoint
class YouTubeCarAppService : CarAppService() {
    override fun createHostValidator(): HostValidator {
        // Sideload pessoal: permite DHU e head units não listados (apenas uso próprio).
        return HostValidator.ALLOW_ALL_HOSTS_VALIDATOR
    }

    override fun onCreateSession(): Session = YouTubeCarSession()
}