package dev.pambudi.sheesh.data

import dev.pambudi.sheesh.BuildConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL

class KhgtApiClient {
    suspend fun fetchMonthlySchedule(
        lat: Double,
        lng: Double,
        dateIso: String,
    ): Result<MonthCache> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = JSONObject()
                .put("lat", lat)
                .put("lng", lng)
                .put("date", dateIso)
                .put("mode", "monthly_masehi")
                .toString()
            val body = postJson(SCHEDULE_URL, payload)
            val root = JSONObject(body)
            if (!root.optBoolean("success", false)) {
                throw IllegalStateException("Respons API KHGT tidak valid")
            }
            val data = root.getJSONObject("data")
            val tz = data.optInt("timezone", 7)
            val elevation = data.optInt("elevation", 0)
            val title = data.optString("title", dateIso.take(7))
            val schedules = data.getJSONArray("schedules")
            val days = buildList(schedules.length()) {
                for (i in 0 until schedules.length()) {
                    val item = schedules.getJSONObject(i)
                    val meta = item.optJSONObject("meta")
                    add(
                        DaySchedule(
                            date = item.getString("date"),
                            dayName = item.optString("day_name", ""),
                            hijri = item.optString("hijri", ""),
                            imsak = item.optString("imsak", "--:--"),
                            subuh = item.optString("subuh", "--:--"),
                            terbit = item.optString("terbit", "--:--"),
                            dhuha = item.optString("dhuha", "--:--"),
                            dzuhur = item.optString("dzuhur", "--:--"),
                            ashar = item.optString("ashar", "--:--"),
                            maghrib = item.optString("maghrib", "--:--"),
                            isya = item.optString("isya", "--:--"),
                            elevation = meta?.optInt("elevation", elevation) ?: elevation,
                            timezone = meta?.optInt("tz", tz) ?: tz,
                        ),
                    )
                }
            }
            if (days.isEmpty()) {
                throw IllegalStateException("Jadwal sholat bulan ini kosong")
            }
            MonthCache(
                yearMonth = days.first().date.take(7),
                title = title,
                lat = lat,
                lng = lng,
                fetchedAtMillis = System.currentTimeMillis(),
                days = days,
            )
        }
    }

    suspend fun searchCity(query: String): Result<List<CitySearchResult>> = withContext(Dispatchers.IO) {
        runCatching {
            val trimmed = query.trim()
            if (trimmed.length < 2) return@runCatching emptyList()
            val payload = JSONObject().put("q", trimmed).toString()
            val body = postJson(SEARCH_URL, payload)
            val root = JSONObject(body)
            if (!root.optBoolean("success", false)) {
                return@runCatching emptyList()
            }
            val arr = root.optJSONArray("data") ?: return@runCatching emptyList()
            buildList(arr.length()) {
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    val fullName = item.optString("name", "").trim()
                    val lat = item.optString("lat").toDoubleOrNull() ?: item.optDouble("lat", Double.NaN)
                    val lng = item.optString("lng").toDoubleOrNull() ?: item.optDouble("lng", Double.NaN)
                    if (fullName.isNotEmpty() && !lat.isNaN() && !lng.isNaN()) {
                        add(
                            CitySearchResult(
                                name = fullName,
                                shortName = extractShortCityName(fullName),
                                lat = lat,
                                lng = lng,
                            ),
                        )
                    }
                }
            }
        }
    }

    private fun postJson(urlString: String, payload: String): String {
        val connection = (URL(urlString).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = CONNECT_TIMEOUT_MS
            readTimeout = READ_TIMEOUT_MS
            doOutput = true
            setRequestProperty("Content-Type", "application/json; charset=utf-8")
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "SheeshAndroid/${BuildConfig.VERSION_NAME}")
        }
        try {
            OutputStreamWriter(connection.outputStream, Charsets.UTF_8).use { writer ->
                writer.write(payload)
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.use { input ->
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).readText()
            }.orEmpty()
            if (code !in 200..299) {
                throw IllegalStateException("Server KHGT mengembalikan status $code")
            }
            return text
        } finally {
            connection.disconnect()
        }
    }

    private fun extractShortCityName(fullName: String): String {
        val parts = fullName.split(",").map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isEmpty()) return fullName
        val first = parts.first()
        return if (parts.size >= 2 && first.length <= 16) {
            first
        } else {
            first.take(24)
        }
    }

    companion object {
        private const val SCHEDULE_URL = "https://api-khgt.muhammadiyah.or.id/api/sholat/schedule"
        private const val SEARCH_URL = "https://api-khgt.muhammadiyah.or.id/api/sholat/search"
        private const val CONNECT_TIMEOUT_MS = 10_000
        private const val READ_TIMEOUT_MS = 15_000
    }
}
