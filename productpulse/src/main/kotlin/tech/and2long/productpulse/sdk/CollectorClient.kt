package tech.and2long.productpulse.sdk

import java.net.HttpURLConnection
import java.net.URI
import org.json.JSONObject

internal class CollectorClient(
    private val sourceKey: String,
    private val commonFields: Map<String, String> = emptyMap()
) {
    fun post(endpoint: String, fields: Map<String, String>) {
        val payload = JSONObject(commonFields + fields)
            .put("source_key", sourceKey)
        val connection = URI("https://productpulse.and2long.tech/api/$endpoint")
            .toURL().openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.instanceFollowRedirects = false
            connection.doOutput = true
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
            connection.outputStream.use { it.write(payload.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }.orEmpty()
            val result = runCatching { JSONObject(body) }.getOrNull()
            if (status !in 200..299) {
                throw ProductPulseException(
                    status,
                    result?.opt("code") as? String ?: "HTTP_ERROR",
                    result?.opt("msg") as? String ?: "Collector request failed"
                )
            }
            if (result?.opt("success") != true) {
                throw ProductPulseException(
                    status,
                    "INVALID_RESPONSE",
                    "Invalid collector response"
                )
            }
        } finally {
            connection.disconnect()
        }
    }
}
