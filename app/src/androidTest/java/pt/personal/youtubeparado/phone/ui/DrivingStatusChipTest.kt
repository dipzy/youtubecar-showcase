package pt.personal.youtubeparado.phone.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import pt.personal.youtubeparado.domain.model.DrivingMode
import pt.personal.youtubeparado.phone.ui.components.DrivingStatusChip
import pt.personal.youtubeparado.phone.ui.theme.YouTubeParadoTheme

@RunWith(AndroidJUnit4::class)
class DrivingStatusChipTest {
    @get:Rule val composeRule = createComposeRule()

    @Test
    fun showsParkedLabel() {
        composeRule.setContent {
            YouTubeParadoTheme {
                DrivingStatusChip(DrivingMode.Parked, carSessionActive = true)
            }
        }
        composeRule.onNodeWithText("Android Auto · Parado", substring = true).assertIsDisplayed()
    }
}