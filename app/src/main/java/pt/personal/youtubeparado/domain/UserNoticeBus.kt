package pt.personal.youtubeparado.domain

import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Mensagens one-shot para o ecrã Início (ex. partilha do YouTube). */
@Singleton
class UserNoticeBus
@Inject
constructor() {
    private val _notices = MutableSharedFlow<String>(extraBufferCapacity = 4)

    val notices = _notices.asSharedFlow()

    fun post(message: String) {
        _notices.tryEmit(message)
    }
}