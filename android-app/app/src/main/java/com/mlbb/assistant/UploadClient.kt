package com.mlbb.assistant

import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.concurrent.atomic.AtomicReference
import org.json.JSONArray

data class ObservedPlayer(
    val hero:String,val team:String,val items:List<String>,
    val gold:String?=null,val kda:String?=null,
    val portrait:android.graphics.Bitmap?=null,
    val itemImages:Map<String,android.graphics.Bitmap> = emptyMap(),val level:Int?=null,
    val visualSlots: List<Evidence14.Slot> = emptyList(),
    val heroDistance: Double? = null, val heroMargin: Double? = null,
    val side: Int? = null, val row: Int? = null,
    val playerId: String? = null, val slots: List<SlotObservation> = emptyList(),
    val rowSeenAt: Long = 0, val heroConfirmedAt: Long? = null, val heroSeenAt: Long? = null,
    val goldSeenAt: Long? = null, val kdaSeenAt: Long? = null, val levelSeenAt: Long? = null
)

data class AnalysisResult(
    val status: String,
    val item: String?,
    val reason: String,
    val detections: Int,
    val source: String,
    val hero: String?,
    val enemies: Int,
    val items: Int,
    val visionStatus: String,
    val players: List<ObservedPlayer> = emptyList(),
    val draftPicks: List<String> = emptyList(),
    val alternatives: List<String> = emptyList(),
    val threatSummary: String = "",
    val matchTime: String? = null,
    val observedAt: Long = 0L,
    val frameCount: Int = 0,
    val buildPlan: List<String> = emptyList(),
    val purchaseDetail: String = "",
    val currentBoard: Boolean = false,
    val ocrSummary: String = "",
    val localError: String? = null,
    val cloudStatus: String = "",
    val supplement: CloudSupplement? = null,
    val matchId: String? = null, val stateVersion: Long = 0, val ownPlayerId: String? = null,
    val clockEstimated: Boolean = false, val inventoryComplete: Boolean = false,
    val frameValid: Boolean = true, val recommendation: StrategicEngine.Recommendation? = null,
    val futureAlternatives: List<String> = emptyList()
)

internal class CloudHttpError(val code: Int) : Exception()

/** Sends only structured observations, using the user's configured HTTPS server. */
object UploadClient {
    private val currentRequest = AtomicReference<HttpURLConnection?>()

    fun cancelPending() {
        currentRequest.getAndSet(null)?.disconnect()
    }

    internal fun supplement(baseUrl: String, token: String, evidence: CloudEvidence): CloudSupplement? {
        require(baseUrl.startsWith("https://"))
        val players = JSONArray()
        for (player in evidence.players) {
            players.put(JSONObject().put("hero", player.hero).put("team", player.team)
                .put("items", JSONArray(player.items)).put("gold", player.gold ?: JSONObject.NULL)
                .put("level", player.level ?: JSONObject.NULL)
                .put("player_id", player.id ?: JSONObject.NULL).put("slot_states", JSONArray(player.slots)))
        }
        val body = JSONObject().put("hero", evidence.hero).put("players", players)
            .put("candidates", JSONArray(evidence.candidates)).put("minute", evidence.minute ?: JSONObject.NULL)
            .put("contract_version", 1).put("match_id", evidence.matchId ?: JSONObject.NULL)
            .put("state_version", evidence.stateVersion).put("age_ms", evidence.ageMs)
            .put("own_player_id", evidence.ownPlayerId ?: JSONObject.NULL)
            .put("inventory_complete", evidence.inventoryComplete)
            .toString().toByteArray(StandardCharsets.UTF_8)
        val conn = URL(baseUrl.trimEnd('/') + "/strategy").openConnection() as HttpURLConnection
        check(currentRequest.compareAndSet(null, conn))
        try {
            conn.instanceFollowRedirects = false
            conn.requestMethod = "POST"
            conn.connectTimeout = 5_000
            conn.readTimeout = 16_000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("Accept", "application/json")
            conn.setRequestProperty("Authorization", "Bearer $token")
            conn.setFixedLengthStreamingMode(body.size)
            conn.outputStream.use { it.write(body) }
            val code = conn.responseCode
            if (code !in 200..299) throw CloudHttpError(code)
            val payload = conn.inputStream.bufferedReader().use { reader ->
                val buffer = CharArray(4097)
                val size = reader.readFullyInto(buffer)
                require(size < buffer.size)
                JSONObject(String(buffer, 0, size))
            }
            require(payload.getInt("contract_version") == 1 && payload.getLong("state_version") == evidence.stateVersion)
            require(payload.optString("match_id").takeIf { !payload.isNull("match_id") } == evidence.matchId)
            val item = payload.optString("item").takeIf { !payload.isNull("item") }
            require(item == null || item in evidence.candidates)
            val facts = payload.getJSONArray("facts")
            require(facts.length() in 0..3)
            if (facts.length() == 0) {
                require(item == null)
                return null
            }
            val seen = mutableSetOf<String>()
            val cited = mutableSetOf<String>()
            val advice = (0 until facts.length()).map { index ->
                val fact = facts.getJSONObject(index)
                val key = fact.getString("evidence_id")
                require(seen.add(key))
                val hero = fact.getString("hero")
                val playerIndex = key.substringBefore(':').removePrefix("p").toIntOrNull()
                val player = playerIndex?.let(evidence.players::getOrNull)
                require(player != null && player.hero == hero && player.team == "enemy")
                cited.add(hero)
                when (fact.getString("kind")) {
                    "item_observed" -> {
                        val value = fact.getString("value")
                        val slot = key.substringAfterLast(':').toIntOrNull()
                        require(slot != null && player.items.getOrNull(slot) == value)
                        "$hero tem $value no placar."
                    }
                    "gold_observed" -> {
                        val value = fact.getInt("value")
                        require(player.gold == value)
                        "$hero aparece com $value de ouro total."
                    }
                    "level_observed" -> {
                        val value = fact.getInt("value")
                        require(player.level == value)
                        "$hero aparece no nível $value."
                    }
                    "enemy_present" -> "$hero aparece do lado inimigo."
                    else -> error("Tipo de fato indisponível")
                }
            }.joinToString(" ")
            return CloudSupplement(item, advice, cited.toList())
        } finally {
            currentRequest.compareAndSet(conn, null)
            conn.disconnect()
        }
    }

    private fun java.io.Reader.readFullyInto(buffer: CharArray): Int {
        var size = 0
        while (size < buffer.size) {
            val n = read(buffer, size, buffer.size - size)
            if (n < 0) break
            size += n
        }
        return size
    }
}
