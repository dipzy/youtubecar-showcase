package pt.personal.youtubeparado.car

import android.content.Intent
import androidx.car.app.Session

class YouTubeCarSession : Session() {
    override fun onCreateScreen(intent: Intent) = CarHomeScreen(carContext)
}