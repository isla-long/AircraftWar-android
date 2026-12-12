package edu.hitsz.aircraftwar.network

import android.content.Context
import androidx.core.content.edit
import java.net.URI

internal data class NetworkEndpoint(
    val host: String = "10.0.2.2",
    val battlePort: Int = 8888,
    val httpPort: Int = 8080
) {
    fun ranksUri(): URI = URI("http", null, host, httpPort, "/api/ranks", null, null)

    fun save(context: Context) {
        context.getSharedPreferences("network", Context.MODE_PRIVATE).edit {
            putString("host", host)
            putInt("battle_port", battlePort)
            putInt("http_port", httpPort)
        }
    }

    companion object {
        fun parse(host: String, battlePort: String, httpPort: String): NetworkEndpoint? {
            val hostname = host.trim().removeSurrounding("[", "]")
            val tcp = battlePort.toIntOrNull()?.takeIf { it in 1..65535 } ?: return null
            val http = httpPort.toIntOrNull()?.takeIf { it in 1..65535 } ?: return null
            val endpoint = NetworkEndpoint(hostname, tcp, http)
            val parsedHost = runCatching { endpoint.ranksUri().host }.getOrNull()
            return endpoint.takeIf { !parsedHost.isNullOrEmpty() }
        }

        fun load(context: Context): NetworkEndpoint {
            val settings = context.getSharedPreferences("network", Context.MODE_PRIVATE)
            return parse(
                host = settings.getString("host", "").orEmpty(),
                battlePort = settings.getInt("battle_port", 8888).toString(),
                httpPort = settings.getInt("http_port", 8080).toString()
            ) ?: NetworkEndpoint()
        }
    }
}

internal fun networkName(raw: String): String {
    val name = raw.filterNot { Character.isISOControl(it.code) }.trim().ifBlank { "Player" }
    val size = minOf(32, name.codePointCount(0, name.length))
    return name.substring(0, name.offsetByCodePoints(0, size))
}
