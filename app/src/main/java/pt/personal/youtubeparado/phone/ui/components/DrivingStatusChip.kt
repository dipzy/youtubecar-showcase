package pt.personal.youtubeparado.phone.ui.components

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GpsOff
import androidx.compose.material.icons.filled.PauseCircle
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import pt.personal.youtubeparado.domain.model.DrivingMode

@Composable
fun DrivingStatusChip(
    mode: DrivingMode,
    carSessionActive: Boolean,
    modifier: Modifier = Modifier,
) {
    val (icon, color) =
        when (mode) {
            DrivingMode.Parked -> Icons.Default.PlayCircle to MaterialTheme.colorScheme.primaryContainer
            DrivingMode.Driving -> Icons.Default.PauseCircle to MaterialTheme.colorScheme.errorContainer
            DrivingMode.UnknownBlocked -> Icons.Default.GpsOff to MaterialTheme.colorScheme.surfaceVariant
        }
    FilterChip(
        selected = true,
        onClick = {},
        enabled = false,
        modifier = modifier,
        label = { Text(mode.shortChipLabel(carSessionActive)) },
        leadingIcon = {
            Icon(
                icon,
                contentDescription = null,
                modifier = Modifier,
            )
        },
        colors =
            FilterChipDefaults.filterChipColors(
                disabledContainerColor = color,
                disabledLabelColor = MaterialTheme.colorScheme.onSurface,
                disabledLeadingIconColor = MaterialTheme.colorScheme.primary,
            ),
    )
}