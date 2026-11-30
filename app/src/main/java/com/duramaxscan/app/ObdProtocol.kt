package com.duramaxscan.app

data class PidReading(
    val name: String,
    val pid: String,
    val value: String,
    val units: String,
    val raw: String
)

/**
 * Initial SAE J1979 Mode 01 PID decoder.
 * This is deliberately limited to well-defined generic OBD-II PIDs.
 * GM/Allison enhanced PIDs must be validated against correct controller
 * definitions before being enabled.
 */
object ObdProtocol {
    fun cleanHex(response: String): String =
        response.uppercase()
            .replace(Regex("[^0-9A-F]"), "")
            .replace("SEARCHING", "")

    fun decodePid(pid: String, response: String): PidReading? {
        val hex = cleanHex(response)
        val marker = "41${pid.uppercase().padStart(2, '0')}"
        val index = hex.indexOf(marker)
        if (index < 0) return null
        val bytes = hex.substring(index + marker.length)
        fun byteAt(i: Int): Int? {
            val start = i * 2
            if (bytes.length < start + 2) return null
            return bytes.substring(start, start + 2).toIntOrNull(16)
        }
        val a = byteAt(0) ?: return null
        val b = byteAt(1)
        return when (pid.uppercase()) {
            "05" -> PidReading("Coolant temperature", pid, "${a - 40}", "°C", response)
            "0C" -> {
                val bb = b ?: return null
                PidReading("Engine RPM", pid, "%.0f".format((a * 256 + bb) / 4.0), "rpm", response)
            }
            "0D" -> PidReading("Vehicle speed", pid, "$a", "km/h", response)
            "0F" -> PidReading("Intake air temperature", pid, "${a - 40}", "°C", response)
            "11" -> PidReading("Throttle position", pid, "%.1f".format(a * 100.0 / 255.0), "%", response)
            "42" -> {
                val bb = b ?: return null
                PidReading("Control module voltage", pid, "%.2f".format((a * 256 + bb) / 1000.0), "V", response)
            }
            else -> null
        }
    }
}
