package com.mlbb.assistant

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

internal class CloudConfigurationError(val detail: String) : Exception()

/** Obtains only a short-lived application token. Provider credentials stay on the server. */
object CloudSession {
    @Volatile var backendVersion: String? = null
        private set

    internal fun connect(base: String): String {
        require(base.startsWith("https://"))
        val url = base.trimEnd('/')
        val health = call("$url/health", "GET")
        backendVersion = health.optString("version").takeIf { it.matches(Regex("[0-9.]{1,25}")) }
        when (health.optString("strategy")) {
            "available" -> if (health.optInt("strategy_contract") != 1) throw CloudConfigurationError("Contrato IA incompatível")
            "disabled" -> throw CloudConfigurationError("Provedor IA desativado")
            else -> throw CloudConfigurationError("Servidor ainda sem estratégia estruturada")
        }
        return call("$url/session", "POST").optString("token").takeIf { it.isNotBlank() }
            ?: throw CloudConfigurationError("Sessão IA indisponível")
    }

    private fun call(url: String, method: String): JSONObject {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.requestMethod = method
            connection.connectTimeout = 5_000
            connection.readTimeout = 5_000
            connection.setRequestProperty("Accept", "application/json")
            if (method == "POST") {
                connection.doOutput = true
                connection.setFixedLengthStreamingMode(0)
                connection.outputStream.close()
            }
            val code = connection.responseCode
            if (code !in 200..299) throw CloudHttpError(code)
            val buffer = CharArray(4_097)
            return connection.inputStream.bufferedReader().use { reader ->
                var size = 0
                while (size < buffer.size) {
                    val count = reader.read(buffer, size, buffer.size - size)
                    if (count < 0) break
                    size += count
                }
                require(size < buffer.size)
                JSONObject(String(buffer, 0, size))
            }
        } finally {
            connection.disconnect()
        }
    }
}
