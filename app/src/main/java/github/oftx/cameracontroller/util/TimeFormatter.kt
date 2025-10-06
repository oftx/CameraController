package github.oftx.cameracontroller.util

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimeFormatter {
    private val formatter = DateTimeFormatter.ofPattern("M'月'd'日' HH:mm", Locale.getDefault())
        .withZone(ZoneId.systemDefault())

    fun formatInstant(instant: Instant?): String {
        if (instant == null) return "N/A"
        return try {
            formatter.format(instant)
        } catch (e: Exception) {
            "Invalid Date"
        }
    }
}
