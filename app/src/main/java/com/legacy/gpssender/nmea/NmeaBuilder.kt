package com.legacy.gpssender.nmea

import android.location.Location
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object NmeaBuilder {
    fun buildRmc(location: Location): String {
        val utcTime = formatUtcTime(System.currentTimeMillis())
        val utcDate = formatUtcDate(System.currentTimeMillis())
        val lat = formatLatitude(location.latitude)
        val lon = formatLongitude(location.longitude)
        val speedKnots = location.speed * 1.943844492
        val speed = String.format(Locale.US, "%.2f", speedKnots)
        val bearing = if (location.hasBearing()) String.format(Locale.US, "%.1f", location.bearing) else ""
        val status = "A"

        val base = "GPRMC,$utcTime,$status,$lat,$lon,$speed,$bearing,$utcDate,,"
        return withChecksum(base)
    }

    fun buildTestRmc(): String {
        val testLocation = Location("test").apply {
            latitude = 25.033964
            longitude = 121.564468
            speed = 5.5f
            bearing = 90f
        }
        return buildRmc(testLocation)
    }

    private fun formatLatitude(latitude: Double): String {
        val direction = if (latitude >= 0) "N" else "S"
        val abs = kotlin.math.abs(latitude)
        val degrees = abs.toInt()
        val minutes = (abs - degrees) * 60.0
        val value = String.format(Locale.US, "%02d%07.4f", degrees, minutes)
        return "$value,$direction"
    }

    private fun formatLongitude(longitude: Double): String {
        val direction = if (longitude >= 0) "E" else "W"
        val abs = kotlin.math.abs(longitude)
        val degrees = abs.toInt()
        val minutes = (abs - degrees) * 60.0
        val value = String.format(Locale.US, "%03d%07.4f", degrees, minutes)
        return "$value,$direction"
    }

    private fun formatUtcTime(timestamp: Long): String {
        val format = SimpleDateFormat("HHmmss.SSS", Locale.US)
        format.timeZone = TimeZone.getTimeZone("UTC")
        return format.format(Date(timestamp))
    }

    private fun formatUtcDate(timestamp: Long): String {
        val format = SimpleDateFormat("ddMMyy", Locale.US)
        format.timeZone = TimeZone.getTimeZone("UTC")
        return format.format(Date(timestamp))
    }

    private fun withChecksum(sentenceBody: String): String {
        var checksum = 0
        for (char in sentenceBody) {
            checksum = checksum xor char.code
        }
        return "\$${sentenceBody}*${String.format(Locale.US, "%02X", checksum)}\r\n"
    }
}
