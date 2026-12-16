package com.mlbb.assistant

import android.content.Context
import android.os.SystemClock
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant

/** Stores only selected diagnostic fields. No raw OCR, frame pixels, player IDs or credentials. */
internal class LiveDiagnostics(context: Context) {
    private val app=context.applicationContext
    private var session:String?=null
    private val saved = context.getSharedPreferences("capture_diagnostics", Context.MODE_PRIVATE)
    private var fields = JSONObject()
    private val windows = mutableMapOf<String, LatencyWindow>()

    private fun measure(key: String, ms: Long) {
        val window = windows.getOrPut(key) { LatencyWindow() }
        val (n, median, p95, p99) = window.record(ms)
        fields.put(key, JSONObject().put("n", n).put("p50_ms", median)
            .put("p95_ms", p95).put("p99_ms", p99).put("max_sessao_ms", window.maximum))
    }
    private var sessionStart=0L
    private var lastWrite = 0L
    var mode = "Base"
        private set

    @Synchronized
    fun start(value: String) {
        session=Field22.begin(app)
        fields = JSONObject().put("sessao_campo",session)
        Field22.append(app,session,"inicio",Field22.options(app))
        windows.clear()
        sessionStart=SystemClock.elapsedRealtime()
        mode = value
        fields.put("apk", BuildConfig.VERSION_NAME)
            .put("modo", mode).put("commit", BuildConfig.SOURCE_REVISION)
            .put("captura", "Autorizada pelo Android")
            .put("servico_ativo", true)
            .put("quadros_recebidos", 0)
            .put("quadros_processados", 0)
            .put("quadros_fora_do_prazo", 0)
            .put("prazo_local_ms", FrameBudget.DEADLINE_MS)
            .put("quadros_validos", 0).put("quadros_descartados", 0).put("quadros_duplicados", 0)
            .put("reconhecimentos_completos", 0).put("reconhecimentos_parciais", 0)
            .put("erros", 0).put("invalidacoes", 0)
            .put("catalogo", GameData13.current?.date ?: JSONObject.NULL)
        persist(true)
    }

    @Synchronized
    fun resolution(width: Int, height: Int) {
        fields.put("resolucao", "${width}×${height}")
        persist(true)
    }

    @Synchronized
    fun received(count: Long, now: Long) {
        fields.put("quadros_recebidos", count)
        if (now - lastWrite >= 1_000) {
            fields.put("ultimo_quadro_utc", Instant.now().toString())
            persist()
        }
    }

    @Synchronized
    fun count(key: String) {
        fields.put(key, fields.optLong(key) + 1)
        persist()
    }

    @Synchronized
    fun confirmedFrame(result:AnalysisResult,elapsed:Long) {
        if(!result.currentBoard || result.hero==null || result.item==null ||
            !result.inventoryComplete || result.players.none{it.team=="Inimigo" && it.hero.isNotBlank() && it.rowSeenAt==result.observedAt})return
        measure("decisao_exibida",elapsed)
        if(!fields.has("primeira_decisao_ms"))
            fields.put("primeira_decisao_ms",SystemClock.elapsedRealtime()-sessionStart)
        persist()
    }

    @Synchronized
    fun analyzed(result: AnalysisResult, duration: Long, processing: Long) {
        fields.put("etapas_us", JSONObject(result.stages))
            .put("memoria",result.memorySource).put("utilidade",result.scoreTrace)
            .put("historico",JSONArray(result.events)).put("ameacas",result.threatSummary)
            .put("motor",StrategicMemory.VERSION)
        measure("publicacao", duration)
        measure("processamento", processing)
        if (result.currentBoard) {
            val complete=result.boardComplete
            count(if (complete) "reconhecimentos_completos" else "reconhecimentos_parciais")
        }
        fields.put("captura", "Captura ativa").put("dados_atuais", result.currentBoard)
            .put("quadros_processados", result.frameCount)
            .put("ultima_analise_utc", Instant.now().toString())
            .put("latencia_local_ms", duration).put("processamento_ms", processing)
            .put("estado", result.status)
            .put("ocr", result.ocrSummary)
            .put("base", result.item ?: "Aguardando dados")
            .put("heroi_proprio", result.hero ?: JSONObject.NULL)
            .put("tempo_partida", result.matchTime ?: JSONObject.NULL)
        fields.put("jogadores", playerRows(result)).put("partida",result.matchId)
            .put("cobertura",result.coverage).put("origem",result.source)
            .put("componente",result.recommendation?.componentNow).put("alternativa",result.recommendation?.alternative)
            .put("cotacao",result.purchaseDetail).put("relogio_estado",if(result.clockEstimated)"Estimado" else if(result.matchTime==null)"Desconhecido" else "Confirmado")
            .put("latencia_maxima_ms", maxOf(fields.optLong("latencia_maxima_ms"), duration))
            .put("placar_atual", result.currentBoard)
            .put("justificativa_base", result.reason)
            .put("tempo_estimado", result.clockEstimated)
            .put("estado_versao", result.stateVersion)
            .put("inventario_completo", result.inventoryComplete)
        if (result.observedAt > 0) fields.put("idade_observacao_ms",
            (SystemClock.elapsedRealtime() - result.observedAt).coerceAtLeast(0))
        else fields.remove("idade_observacao_ms")
        fields.remove("ultimo_erro")
        result.localError?.let { fields.put("ultimo_erro", it); count("erros") }
        Field22.append(app,session,"quadro",fields)
        persist(true)
    }

    @Synchronized
    fun started(gap: Long?) {
        fields.put("quadros_analisados_tentativas", fields.optLong("quadros_analisados_tentativas") + 1)
        if (gap != null) {
            measure("intervalos", gap)
            fields.put("ultimo_intervalo_local_ms", gap)
                .put("maior_intervalo_local_ms", maxOf(fields.optLong("maior_intervalo_local_ms"), gap))
        }
        persist()
    }

    @Synchronized
    fun delivery(elapsed: Long,frame:Int=0,render:Long=0) {
        Field22.append(app,session,"exibicao",JSONObject().put("quadro",frame).put("total_ms",elapsed).put("render_ms",render))
        measure("entrega", elapsed)
        fields.put("latencia_entrega_ms", elapsed)
        if (elapsed > FrameBudget.DEADLINE_MS) count("entregas_acima_da_meta")
        persist()
    }

    @Synchronized
    fun deadlineExceeded(duration: Long) {
        measure("expirados", duration)
        count("quadros_descartados")
        fields.put("quadros_fora_do_prazo", fields.optInt("quadros_fora_do_prazo") + 1)
            .put("ultima_latencia_fora_do_prazo_ms", duration)
            .put("ultimo_erro", "Leitura expirada antes da publicação")
        persist(true)
    }

    @Synchronized
    fun state(status: String, error: String? = null) {
        Field22.append(app,session,"estado",JSONObject().put("estado",status).put("erro",error))
        fields.put("captura", status)
        if (error != null) fields.put("ultimo_erro", error)
        persist(true)
    }

    @Synchronized
    fun invalidate(status: String, reason: String?) {
        count("invalidacoes")
        fields.put("placar_atual", false).put("dados_atuais", false)
            .put("jogadores", JSONArray()).put("heroi_proprio", JSONObject.NULL)
            .put("base", JSONObject.NULL).put("tempo_partida", JSONObject.NULL)
        for (key in listOf("cobertura","alternativa","componente","cotacao","origem","relogio_estado","idade_observacao_ms", "justificativa_base", "ocr", "estado_versao",
                "tempo_estimado", "inventario_completo", "historico", "etapas_us", "utilidade", "memoria", "ameacas")) fields.remove(key)
        fields.put("estado", status)
        state(status, reason)
    }

    @Synchronized
    fun error(message: String) {
        Field22.append(app,session,"erro",JSONObject().put("tipo",message))
        fields.put("ultimo_erro", message)
        persist(true)
    }


    @Synchronized
    fun ended() {
        Field22.append(app,session,"fim",JSONObject().put("recebidos",fields.optLong("quadros_recebidos")).put("descartados",fields.optLong("quadros_descartados")).put("erros",fields.optLong("erros")))
        fields.put("servico_ativo", false).put("placar_atual", false).put("dados_atuais", false)
        if (fields.optString("captura").startsWith("Captura ativa") || fields.optString("captura").isBlank())
            fields.put("captura", "Encerrada")
        persist(true)
    }

    companion object {
        fun playerRows(result: AnalysisResult): JSONArray {
            val rows = JSONArray()
            for (player in result.players) {
                val slots = JSONArray()
                for (slot in player.slots) {
                    slots.put(JSONObject().put("slot", slot.index + 1)
                        .put("confiabilidade",Coverage22.state(slot,result.observedAt)).put("estado", slot.state.name).put("item", slot.item ?: JSONObject.NULL)
                        .put("candidato", slot.candidate ?: JSONObject.NULL)
                        .put("origem", slot.origin).put("observado_ms", slot.observedAt)
                        .put("confirmado_ms", slot.confirmedAt ?: JSONObject.NULL)
                        .put("distancia", slot.distance ?: JSONObject.NULL).put("margem", slot.margin ?: JSONObject.NULL))
                }
                rows.put(JSONObject().put("heroi", player.hero.takeIf { it.isNotBlank() } ?: JSONObject.NULL)
                    .put("lado", player.team).put("equipe", player.team).put("jogador_id", player.playerId ?: JSONObject.NULL)
                    .put("ouro", player.gold ?: JSONObject.NULL).put("kda", player.kda ?: JSONObject.NULL)
                    .put("nivel", player.level ?: JSONObject.NULL)
                    .put("lado_indice", player.side ?: JSONObject.NULL).put("linha_indice", player.row ?: JSONObject.NULL)
                    .put("linha_observada_ms", player.rowSeenAt)
                    .put("heroi_confirmado_ms", player.heroConfirmedAt ?: JSONObject.NULL)
                    .put("heroi_observado_ms", player.heroSeenAt ?: JSONObject.NULL)
                    .put("ouro_observado_ms", player.goldSeenAt ?: JSONObject.NULL)
                    .put("kda_observado_ms", player.kdaSeenAt ?: JSONObject.NULL)
                    .put("nivel_observado_ms", player.levelSeenAt ?: JSONObject.NULL)
                    .put("distancia_retrato", player.heroDistance ?: JSONObject.NULL)
                    .put("margem_retrato", player.heroMargin ?: JSONObject.NULL).put("slots", slots))
            }
            return rows
        }
    }

    private fun persist(force: Boolean = false) {
        val now = SystemClock.elapsedRealtime()
        if (!force && now - lastWrite < 1_000) return
        lastWrite = now
        saved.edit().putString("ultimo", fields.toString()).apply()
    }
}
