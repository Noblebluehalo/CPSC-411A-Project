package com.cpsc411a.projectapp.screens

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import com.cpsc411a.projectapp.OpeningSchedule
import com.cpsc411a.projectapp.isOpenAt
import kotlinx.coroutines.delay
import java.time.LocalDateTime

@Composable
fun OpeningStatus(schedule: OpeningSchedule, modifier: Modifier = Modifier) {
    val currentTime = produceState(initialValue = LocalDateTime.now()) {
        while (true) {
            delay(60_000)
            value = LocalDateTime.now()
        }
    }
    val isOpen = schedule.isOpenAt(currentTime.value)
    Text(
        text = if (isOpen) "Sample schedule: Open now" else "Sample schedule: Closed now",
        style = MaterialTheme.typography.labelLarge,
        color = if (isOpen) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        modifier = modifier
    )
}
