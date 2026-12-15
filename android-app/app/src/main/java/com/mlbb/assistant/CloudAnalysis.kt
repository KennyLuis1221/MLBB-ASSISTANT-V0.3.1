package com.mlbb.assistant

internal data class CloudPlayer(
    val hero: String, val team: String, val items: List<String>,
    val gold: Int?, val level: Int?, val id: String? = null, val slots: List<String> = emptyList()
)

internal data class CloudEvidence(
    val hero: String,
    val players: List<CloudPlayer>,
    val candidates: List<String>,
    val minute: Int?, val matchId: String? = null, val stateVersion: Long = 0,
    val ownPlayerId: String? = null, val ageMs: Long = 0, val inventoryComplete: Boolean = false
) {
    // Cache identity changes when the inputs that can materially alter the advice change.
    fun key() = copy(players = players.map { if (it.team == "enemy") it else it.copy(gold = it.gold?.div(1000)) }, minute = minute?.div(3), stateVersion = 0, ageMs = 0)

    companion object {
        fun from(result: AnalysisResult, now: Long): CloudEvidence? {
            if (!result.currentBoard || !Evidence14.pairFresh(now, result.observedAt)) return null
            val hero = result.hero ?: return null
            val players = result.players.mapNotNull {
                if (it.hero.isBlank()) return@mapNotNull null
                val team = when (it.team) {
                    "Aliado" -> "ally"
                    "Inimigo" -> "enemy"
                    else -> return@mapNotNull null
                }
                CloudPlayer(it.hero, team, it.items.sorted(), it.gold?.toIntOrNull(), it.level, it.playerId, it.slots.map { slot -> slot.state.name })
            }.sortedWith(compareBy({ it.hero }, { it.team }, { it.id }))
            if (players.none { it.hero == hero && it.team == "ally" && (result.ownPlayerId == null || it.id == result.ownPlayerId) } || players.none { it.team == "enemy" }) return null
            val ownItems = players.first { it.hero == hero && it.team == "ally" &&
                (result.ownPlayerId == null || it.id == result.ownPlayerId) }.items.map(GameData13::normalizeItem).toSet()
            val candidates = (listOfNotNull(result.item) + result.alternatives)
                .map(GameData13::normalizeItem).filter { it !in ownItems }.distinct().take(8)
            if (candidates.isEmpty()) return null
            return CloudEvidence(hero, players, candidates, result.matchTime?.substringBefore(':')?.toIntOrNull(),
                result.matchId, result.stateVersion, result.ownPlayerId, now - result.observedAt, result.inventoryComplete)
        }
    }
}

data class CloudSupplement(val item: String?, val advice: String, val evidenceHeroes: List<String>)
internal data class CloudOutcome(val supplement: CloudSupplement?, val error: String?)

internal class CloudAnalysis {
    private var requested: CloudEvidence? = null
    private var cached: Pair<CloudEvidence, CloudSupplement>? = null
    private var cachedAt = 0L
    private var nextRequestAt = 0L
    private var inFlight = false
    private var failure: String? = null
    private var failures = 0

    fun start(evidence: CloudEvidence, now: Long): Boolean {
        if (inFlight || now < nextRequestAt || requested == evidence.key() && failure == null && now - cachedAt < 90_000L) return false
        requested = evidence.key()
        inFlight = true
        nextRequestAt = now + 60_000L
        failure = null
        return true
    }

    fun finish(evidence: CloudEvidence, outcome: CloudOutcome, currentSession: Boolean, now: Long) {
        inFlight = false
        if (!currentSession) return
        failure = outcome.error
        if (failure == null) failures = 0 else {
            failures = (failures + 1).coerceAtMost(4)
            nextRequestAt = maxOf(nextRequestAt, now + 30_000L * (1L shl (failures - 1)))
        }
        cached = outcome.supplement?.let { evidence.key() to it }
        cachedAt = now
    }

    fun unavailable(message: String) {
        failure = message
    }

    fun supplement(evidence: CloudEvidence?, now: Long) = cached?.takeIf { it.first == evidence?.key() && now - cachedAt < 90_000L }?.second

    fun status(evidence: CloudEvidence?, now: Long): String = when {
        supplement(evidence, now) != null -> "IA disponível para esta leitura"
        inFlight -> "IA consultando • Base ativa"
        failure != null -> "$failure • Base ativa"
        evidence == null -> "IA aguardando placar confirmado • Base ativa"
        else -> "IA aguardando nova consulta • Base ativa"
    }

    fun clear() {
        requested = null
        cached = null
    }
}
