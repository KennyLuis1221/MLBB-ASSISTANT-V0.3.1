package com.mlbb.assistant

import android.content.Context
import android.graphics.Bitmap
import android.os.SystemClock
import com.google.android.gms.tasks.Task
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.util.concurrent.TimeUnit
import kotlin.math.abs

/** The same analyzer accepts live frames and local authorized replay sequences. */
class OfflineTextAnalyzer(context: Context, replay: Boolean = false) {
    private val dataset = CatalogStorage.load(context)
    init {
        // Done once per loaded snapshot, on the analysis worker before acquiring the first image.
        dataset?.knowledge
        dataset?.digest
    }
    private val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
    // A short-lived, exact bitmap comparison. Never reuse text across a changed crop or a reset.
    private var previousImage:Bitmap?=null
    private var previousText:Text?=null
    private var previousAt=0L
    private var previousClock=false
    private var previousSize=0 to 0
    private var textReused=false
    private fun forgetText(){
        previousImage?.recycle()
        previousImage=null
        previousText=null
    }
    private var ocrLimit = 960
    private val memory = SituationCache(java.io.File(context.noBackupFilesDir, "sme20"),
        limit=context.getSharedPreferences("settings", Context.MODE_PRIVATE).getInt("memory_entries",96).coerceIn(8,512))
    private var manualSession:String?=null
    private var session = ""
    private val history = ArrayDeque<String>()
    private var clockOnly=false
    private var lastFull=0L
    private var clockNext=false
    private var offsetX=0
    private var scaleX = 1f
    private var scaleY = 1f

    private fun frameBox(box: android.graphics.Rect?) = box?.let {
        android.graphics.Rect(offsetX+(it.left * scaleX).toInt(), (it.top * scaleY).toInt(),
            offsetX+(it.right * scaleX).toInt(), (it.bottom * scaleY).toInt())
    }

    private data class Pending(val width:Int,val height:Int,val sourceW:Int,val sourceH:Int,
                               val pixels:ByteArray,val started:Long)
    private var pending:Pending?=null
    private var lateLabel:ScreenEvidence?=null
    private var labelAge=0L
    private var ocrTask: Task<Text>? = null
    private val matcher = DetailedMatcher(context)
    private val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val match = if (replay) MatchTracker("replay") else MatchTracker()
    private val boardLayout = BoardCalibration.decode(prefs.getString("board_calibration", null))
    private val levelProfile = boardLayout?.let { Fields15.decode(prefs.getString("levels_calibration", null), it) }
    private val cashProfile = Fields15.decode(prefs.getString("budget_calibration", null))
    private var cash = RepeatedField<Int>(7_000L)
    private var frames = 0
    private var phase = ScreenEvidence.UNKNOWN
    private var cached: Pair<StrategicEngine.State, StrategicEngine.Result>? = null

    internal fun reset() {
        forgetText()
        pending=null
        clockNext=false
        lastFull=0L
        match.reset()
        cash = RepeatedField(7_000L)
        cached = null
        history.clear()
        phase = ScreenEvidence.UNKNOWN
    }

    fun analyze(bitmap: Bitmap, heroHint: String, now: Long = SystemClock.elapsedRealtime()): AnalysisResult {
        frames++
        if (!FrameContent.hasDetail(bitmap)) return failure("Quadro sem detalhes")
        return try { analyzeValid(bitmap, heroHint, now) }
        catch (error: Exception) { failure("Falha de leitura: " + error.javaClass.simpleName) }
    }

    private fun analyzeValid(b: Bitmap, heroHint: String, now: Long): AnalysisResult {
        val startNs = System.nanoTime()
        var visualNs=0L
        fun inspectBoard(score:Boolean,anchors:List<DetailedMatcher.Anchor>):DetailedMatcher.Board{
            val t=System.nanoTime()
            return matcher.board(b,score,anchors).also{visualNs+=System.nanoTime()-t}
        }
        textReused=false
        val busy = ocrTask?.isComplete == false
        // Portraits and slots run on the existing analysis worker while ML Kit owns its copy.
        var visual:DetailedMatcher.Board?=null
        clockOnly=false
        if(!busy && clockNext && pending==null && b.width>b.height){
            visual=inspectBoard(false,emptyList())
            clockOnly=visual?.rows?.isNotEmpty()==true && now-lastFull in 0..2400L
            clockNext=false
        }
        if(!busy && !clockOnly)lastFull=now
        val recognized = runCatching {
            if (busy) null else readText(b) {
                if (visual==null && b.width>b.height) visual=inspectBoard(false,emptyList())
            }
        }
        val ocrNs = System.nanoTime()
        val rawLines = recognized.getOrNull()?.textBlocks.orEmpty().flatMap { it.lines }
        val lines = if(clockOnly)emptyList() else rawLines
        val tokens = lines.flatMap { it.elements }
        val ocrError = recognized.exceptionOrNull()?.javaClass?.simpleName
        if (busy) lateLabel = null
        val summary = if(textReused) "OCR • região inalterada" else if(clockOnly) "Relógio • região superior" else if (busy) "OCR em processamento" else if(lateLabel!=null) "Rótulo reconferido no quadro • OCR anterior ${labelAge}ms"
            else if (ocrError == null) "${lines.size} linhas • ${tokens.size} elementos" else "Falha OCR ($ocrError)"
        val screen = lateLabel ?: ScreenEvidence.classify(lines.map { it.text })
        val boundary = screen in setOf(ScreenEvidence.POST_MATCH, ScreenEvidence.DRAFT, ScreenEvidence.LOADING)
        if (boundary && screen != phase) reset()
        if (screen != ScreenEvidence.UNKNOWN) phase = screen
        if (boundary) {
            val picks = if (phase == ScreenEvidence.DRAFT) {
                val names = lines.mapNotNull { line ->
                    val x = frameBox(line.boundingBox)?.centerX() ?: return@mapNotNull null
                    HeroCatalog.find(line.text.trim())?.takeIf { x < b.width * .28 || x > b.width * .72 }
                }.distinct()
                Strategy13.draft(prefs.getString("lane_hint", "Selva") ?: "Selva", "", "",
                    prefs.getString("draft_favorites", "").orEmpty(), names.joinToString(","),
                    prefs.getString("strategy_rank", "all") ?: "all").take(3)
            } else emptyList()
            return AnalysisResult(when (phase) {
                ScreenEvidence.DRAFT -> "Seleção de personagens"
                ScreenEvidence.LOADING -> "Carregamento da partida"
                else -> "Resultado final"
            }, null, if (picks.isEmpty()) "Aguardando estado da partida" else "Sugestões preliminares de seleção",
                0, "OCR local", null, 0, 0, summary, draftPicks = picks.map { it.hero },
                alternatives = picks.map { it.reason }, frameCount = frames, ocrSummary = summary)
        }

        val timer = rawLines.flatMap{it.elements}.mapNotNull { token ->
            val bounds = frameBox(token.boundingBox) ?: return@mapNotNull null
            ObservationParser.clockSeconds(token.text)?.takeIf {
                bounds.centerY() < b.height * .24 && bounds.centerX() in (b.width / 4)..(b.width * 3 / 4)
            }
        }.distinct().singleOrNull()
        if (timer != null && screen !in setOf(ScreenEvidence.SHOP, ScreenEvidence.INVENTORY)) match.observeClock(timer, now)

        val anchors = tokens.mapNotNull { token ->
            val bounds = frameBox(token.boundingBox) ?: return@mapNotNull null
            if (ObservationParser.kda(listOf(token.text)) != null)
                DetailedMatcher.Anchor(bounds.centerX(), bounds.centerY()) else null
        }
        val board = if (b.width > b.height && screen !in setOf(ScreenEvidence.SHOP, ScreenEvidence.INVENTORY, ScreenEvidence.DEATH))
            visual?.takeIf { it.rows.isNotEmpty() || anchors.isEmpty() && screen!=ScreenEvidence.SCOREBOARD }
                ?: inspectBoard(screen == ScreenEvidence.SCOREBOARD, anchors) else DetailedMatcher.Board(emptyList(), 0)
        if (!busy && board.rows.isNotEmpty()) {
            val stable=match.snapshot(now).players
            clockNext=!clockOnly || (stable.size==10 && stable.all{it.level!=null&&it.gold!=null&&it.kda!=null})
        }
        fun inBox(box: Fields15.Box) = tokens.filter { el -> frameBox(el.boundingBox)?.let { q ->
            box.contains(q.centerX().toDouble() / b.width, q.centerY().toDouble() / b.height)
        } == true }.sortedBy { frameBox(it.boundingBox)?.left ?: 0 }.map { it.text }

        val bySide = board.rows.groupBy { it.side }.mapValues { (_, rows) -> rows.sortedBy { it.index }.map { it.centerY } }
        val readings = board.rows.map { row ->
            val region = tokens.filter { el ->
                val q = frameBox(el.boundingBox) ?: return@filter false
                (q.centerX() < b.width / 2) == (row.side == 0) &&
                    RowBounds.includes(bySide.getValue(row.side), row.index, q.centerY(), (b.height * .05).toInt())
            }.map { it.text }
            val level = if (board.layout == "layout calibrado" && boardLayout != null &&
                levelProfile?.compatible(b.width, b.height) == true)
                levelProfile.levelBox(boardLayout, row.side, row.index)?.let { Fields15.level(inBox(it)) } else null
            val named = lines.mapNotNull { line ->
                val q = frameBox(line.boundingBox) ?: return@mapNotNull null
                if ((q.centerX() < b.width / 2) == (row.side == 0) &&
                    abs(q.centerX() - row.centerX) < b.width * .10 &&
                    RowBounds.includes(bySide.getValue(row.side), row.index, q.centerY(), (b.height * .05).toInt()))
                    HeroCatalog.find(line.text.trim()) else null
            }.distinct().singleOrNull()
            val hero = when {
                row.hero == null -> named
                named == null || named == row.hero.name -> row.hero.name
                else -> null
            }
            RowReading(row.side, row.index, hero, row.slots, ObservationParser.gold(region),
                ObservationParser.kda(region), level, row.hero?.distance, row.hero?.margin)
        }
        val highlight = matcher.highlight(b, board.rows)?.let { it.side to it.index }
        val manual=HeroCatalog.find(heroHint)?.takeIf{manualSession==null || manualSession==match.snapshot(now).matchId}
        if(manual!=null && manualSession==null)manualSession=match.snapshot(now).matchId
        val state = match.observe(readings, highlight, manual, now)
        if (state.matchId != session) {
            session = state.matchId
            cached = null
            history.clear()
            cash = RepeatedField(7_000L)
        }
        val own = state.own
        val players = state.players.map { row ->
            val confirmedItems = row.slots.filter { it.state == SlotState.ITEM_CONFIRMED && it.item != null }
            val current = board.rows.takeIf { row.observedAt == now }?.firstOrNull { it.side == row.side && it.index == row.row }
            val hero = row.hero?.value.orEmpty()
            val side = if (own == null) "Lado ${row.side + 1}" else if (own.side == row.side) "Aliado" else "Inimigo"
            ObservedPlayer(hero, side, confirmedItems.mapNotNull { it.item },
                row.gold?.value, row.kda?.value, current?.hero?.takeIf { it.name == hero }?.let { matcher.thumbnail(b, it) },
                current?.items.orEmpty().mapNotNull { hit ->
                    if (confirmedItems.any { it.index == hit.slot && it.item == hit.name }) matcher.thumbnail(b, hit)?.let { hit.name to it } else null
                }.toMap(), row.level?.value,
                confirmedItems.map { Evidence14.Slot(it.index, it.item, it.distance, it.margin) },
                row.distance, row.margin, row.side, row.row, row.id, row.slots, row.observedAt,
                row.hero?.confirmedAt, row.hero?.lastSeenAt, row.gold?.lastSeenAt, row.kda?.lastSeenAt, row.level?.lastSeenAt)
        }

        val budget = if (screen == ScreenEvidence.SHOP && own != null && cashProfile?.compatible(b.width, b.height) == true)
            cashProfile.boxes.singleOrNull()?.let { Fields15.budget(inBox(it)) } else null
        cash.observe(budget, now)
        val confirmedCash = cash.current(now)?.takeIf { it.lastSeenAt == now && screen == ScreenEvidence.SHOP }?.value
        val ownPlayer = players.singleOrNull { it.playerId == own?.id }
        val coverage=Coverage22.assess(players,own?.id,now,ownPlayer?.slots?.let{it.size==6&&it.all{s->Coverage22.state(s,now) in setOf("Confirmado","Anteriormente observado")}}==true)
        val recent=players.filter{p->p.heroSeenAt?.let{now-it in 0..8000L}==true}
        val rivals = recent.filter { it.team == "Inimigo" && it.hero.isNotBlank() }
        fun strategic(p: ObservedPlayer): StrategicEngine.Player {
            val kda = p.kda?.split("/")?.mapNotNull { it.toIntOrNull() }.orEmpty()
            return StrategicEngine.Player(p.hero, p.items, p.gold?.toIntOrNull(), kda.getOrNull(0), kda.getOrNull(1), kda.getOrNull(2), p.level)
        }
        val complete = ownPlayer?.slots?.let { slots -> slots.size == 6 && slots.all {
            it.state in setOf(SlotState.ITEM_CONFIRMED, SlotState.EMPTY_CONFIRMED) && now - it.observedAt in 0..8_000L && it.candidate==null
        } } == true
        val visionNs = System.nanoTime()
        val strategy = StrategicEngine.State(own?.hero?.value, ownPlayer?.items.orEmpty(),
            rivals.map(::strategic), recent.filter { it.team == "Aliado" && it.playerId != own?.id && it.hero.isNotBlank() }.map(::strategic),
            ownGold = ownPlayer?.gold?.toIntOrNull(), ownLevel = ownPlayer?.level, budget = confirmedCash,
            minute = state.clock?.substringBefore(":")?.toIntOrNull(), inventoryKnown = complete,
            lane = prefs.getString("build_lane", null)?.takeUnless { it == "Automática" },
            rank = prefs.getString("strategy_rank", "all") ?: "all",
            confidence = state.players.map { row ->
                row.hero?.value.orEmpty() + "/" + row.slots.count {
                    it.state == SlotState.ITEM_CONFIRMED || it.state == SlotState.EMPTY_CONFIRMED
                }
            }.sorted().joinToString())
        val old = cached
        val reused = old?.first == strategy
        val ready = coverage.allow
        val advice = when {
            !ready -> Strategy13.waiting("Confirme seu herói, adversários e inventários no placar")
            old != null && reused -> old.second
            else -> {
                val incumbent = old?.takeIf { it.first.hero==strategy.hero && it.first.owned==strategy.owned &&
                    it.first.enemies.map { p -> p.hero to p.items }==strategy.enemies.map { p -> p.hero to p.items } }?.second?.next
                Strategy13.recommend(strategy,memory,incumbent).also { cached = strategy to it }
            }
        }
        if (!ready) cached = null
        if (state.boardAt==now && state.changes.isNotEmpty()) history.addLast("$now • "+state.changes.joinToString())
        if (advice.next != old?.second?.next) history.addLast("$now • "+(advice.next?:"aguardando")+" • "+advice.threat)
        while (history.size>12) history.removeFirst()
        val calculated = ready && !reused
        val metrics = mutableMapOf("placar_us" to visualNs/1000,"ocr_us" to (ocrNs-startNs)/1000,
            "visao_estado_us" to (visionNs-ocrNs)/1000, "decisao_total_us" to (System.nanoTime()-visionNs)/1000)
        if (calculated) metrics.putAll(mapOf("consulta_us" to memory.lookupUs,
            "equipe_us" to memory.teamUs,"simulacao_ranking_us" to memory.simulationUs))
        if (ready && advice.next!=null && state.boardAt==now && !reused)
            metrics["quadro_com_decisao_us"]=(System.nanoTime()-startNs)/1000
        val currentBoard = state.boardAt == now && state.players.any { it.observedAt == now }
        val status = when {
            currentBoard && advice.next==null && advice.reason.startsWith("Avaliar troca") -> advice.reason
            currentBoard && !ready -> advice.reason
            currentBoard && own != null -> "Placar • estado atualizado"
            currentBoard -> "Placar • confirme seu herói se ele não estiver destacado"
            screen == ScreenEvidence.SCOREBOARD -> "Placar sem estrutura confirmada • confira a calibração"
            screen == ScreenEvidence.SHOP -> "Loja • " + (confirmedCash?.let { "saldo confirmado $it" } ?: "saldo desconhecido")
            screen == ScreenEvidence.INVENTORY -> "Inventário"
            screen == ScreenEvidence.DEATH -> "Tela de morte"
            else -> "Abra o placar para atualizar jogadores e itens"
        }
        val details = listOf(summary, "${matcher.count} referências", "${board.support} retratos", board.layout,
            state.changes.take(3).joinToString(" • ")).filter { it.isNotBlank() }.joinToString(" • ")
        val observations = players.sumOf { (if (it.hero.isBlank()) 0 else 1) + it.items.size }
        return AnalysisResult(status, advice.next, advice.reason, observations,
            if (own == null) "Herói próprio desconhecido" else if (state.manualOwn) "Seleção manual • linha associada" else "Destaque visual confirmado",
            own?.hero?.value, rivals.size, rivals.sumOf { it.items.size }, details,
            players = players, threatSummary = advice.threat,
            stages = metrics, scoreTrace = advice.trace, events = history.toList(),
            memorySource = when { !ready -> "aguardando"; reused -> "RAM"; memory.hit -> "disco"; else -> "cálculo" },
            matchTime = state.clock, observedAt = state.boardAt.coerceAtLeast(0), frameCount = frames,
            purchaseDetail = advice.purchase.orEmpty(), currentBoard = currentBoard,
            ocrSummary = summary, localError = ocrError ?: if (dataset == null) "Banco indisponível" else matcher.referenceError,
            matchId = state.matchId, stateVersion = state.version, ownPlayerId = own?.id,
            clockEstimated = state.estimatedClock, inventoryComplete = complete,
            recommendation = advice.recommendation, coverage=coverage.text,boardComplete=coverage.complete,identified=coverage.enemies)
    }

    private fun gray(b:Bitmap):ByteArray {
        val row=IntArray(b.width)
        val result=ByteArray(b.width*b.height)
        for(y in 0 until b.height){
            b.getPixels(row,0,b.width,0,y,b.width,1)
            for(x in row.indices){
                val rgb=row[x]
                result[y*b.width+x]=(((rgb shr 16 and 255)*3+(rgb shr 8 and 255)*6+(rgb and 255))/10).toByte()
            }
        }
        return result
    }

    private fun recheck(frame:Bitmap, task:Task<Text>, old:Pending):ScreenEvidence? {
        if(!task.isSuccessful || frame.width!=old.sourceW || frame.height!=old.sourceH) return null
        labelAge=SystemClock.elapsedRealtime()-old.started
        val labels=task.result.textBlocks.flatMap { it.lines }.mapNotNull { line ->
            val type=ScreenEvidence.classify(listOf(line.text))
            val bounds=line.boundingBox ?: return@mapNotNull null
            if(type in StableLabel.accepted) type to bounds else null
        }
        if(labels.isEmpty())return null
        val scaled=Bitmap.createScaledBitmap(frame,old.width,old.height,true)
        val current=try { gray(scaled) } finally { if(scaled!==frame)scaled.recycle() }
        return labels.filter { (_,r) ->
            StableLabel.matches(old.pixels,current,old.width,r.left,r.top,r.right,r.bottom)
        }.map{it.first}.distinct().singleOrNull()
    }

    private fun readText(frame: Bitmap, inspect:()->Unit): Text? {
        lateLabel=null
        val last=ocrTask
        val old=pending
        if(last!=null && last.isComplete && old!=null){
            pending=null
            lateLabel=recheck(frame,last,old)
            if(lateLabel!=null)return null
        }
        // Every other independently detected scoreboard can sample just the clock.
        // The crop cannot supply numbers for a player, a purchase or a screen transition.
        offsetX=if(clockOnly)frame.width/4 else 0
        val ratio = (ocrLimit.toFloat() / maxOf(frame.width, frame.height)).coerceAtMost(1f)
        val image = if(clockOnly) Bitmap.createBitmap(frame,offsetX,0,frame.width/2,(frame.height*.24).toInt().coerceAtLeast(1))
            else if (ratio == 1f) checkNotNull(frame.copy(Bitmap.Config.ARGB_8888, false))
            else Bitmap.createScaledBitmap(frame, (frame.width * ratio).toInt().coerceAtLeast(1),
                (frame.height * ratio).toInt().coerceAtLeast(1), true)
        scaleX = if(clockOnly)1f else frame.width.toFloat() / image.width
        scaleY = if(clockOnly)1f else frame.height.toFloat() / image.height
        val started=SystemClock.elapsedRealtime()
        if(previousSize==(frame.width to frame.height) && previousClock==clockOnly && started-previousAt in 0..2200 &&
            previousText!=null && previousImage?.sameAs(image)==true) {
            image.recycle()
            textReused=true
            inspect()
            return previousText
        }
        forgetText()
        val task = try { recognizer.process(InputImage.fromBitmap(image, 0)) }
        catch (error: Exception) { image.recycle(); throw error }
        ocrTask = task

        return try {
            inspect()
            val remaining=(FrameBudget.OCR_MS-(SystemClock.elapsedRealtime()-started)).coerceAtLeast(0)
            Tasks.await(task, remaining, TimeUnit.MILLISECONDS).also { text ->
                if(text.textBlocks.isNotEmpty()){
                    previousImage=image
                    previousText=text
                    previousClock=clockOnly
                    previousSize=frame.width to frame.height
                    previousAt=started
                }
            }
        } catch (timeout: java.util.concurrent.TimeoutException) {
            if(clockOnly) throw timeout
            pending=Pending(image.width,image.height,frame.width,frame.height,gray(image),started)
            ocrLimit = (minOf(ocrLimit, maxOf(frame.width, frame.height)) * 2 / 3).coerceAtLeast(480)
            throw timeout
        } finally {
            if(previousImage!==image) task.addOnCompleteListener({ action -> action.run() }) { image.recycle() }
        }
    }

    private fun failure(message: String) = AnalysisResult(message, null, "Sem leitura suficiente.", 0,
        "Visão local", null, 0, 0, "Verifique o contador de quadros e a permissão de captura.",
        frameCount = frames, localError = message, frameValid = false)

    fun close() { recognizer.close(); reset() }
}
