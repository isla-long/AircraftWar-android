package edu.hitsz.aircraftwar.network

import edu.hitsz.aircraftwar.data.model.GradeRecord
import java.io.IOException
import java.net.HttpURLConnection
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

internal data class CloudSubmission(
    val name: String,
    val score: Int,
    val difficulty: Int,
    val id: String = UUID.randomUUID().toString()
)

internal class CloudRankClient(private val endpoint: NetworkEndpoint) {
    private val timeFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
        .withZone(ZoneId.systemDefault())

    suspend fun ranks(): List<GradeRecord> = withContext(Dispatchers.IO) {
        val rows = JSONArray(request())
        List(rows.length()) { index ->
            val row = rows.getJSONObject(index)
            GradeRecord(
                id = row.getLong("id"),
                name = row.getString("name"),
                score = row.getInt("score"),
                difficulty = row.getInt("difficulty"),
                time = timeFormat.format(Instant.parse(row.getString("time")))
            )
        }
    }

    suspend fun submit(score: CloudSubmission) = withContext(Dispatchers.IO) {
        val data = JSONObject()
            .put("id", score.id)
            .put("name", networkName(score.name))
            .put("score", score.score)
            .put("difficulty", score.difficulty)
        request(data.toString())
        Unit
    }

    private fun request(body: String? = null): String {
        val connection = endpoint.ranksUri().toURL().openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 5_000
            connection.readTimeout = 7_000
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("Accept", "application/json")
            if (body != null) {
                val bytes = body.toByteArray(Charsets.UTF_8)
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.setFixedLengthStreamingMode(bytes.size)
                connection.outputStream.use { it.write(bytes) }
            }
            val status = connection.responseCode
            if (status !in 200..299) throw IOException("HTTP $status")
            return connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
