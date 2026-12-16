package com.mlbb.assistant

import android.content.Context
import android.content.res.Configuration
import android.graphics.Point
import android.hardware.display.DisplayManager
import android.os.Build
import android.view.WindowInsets
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Painel inspirado na prévia aprovada: dados reais em cartões separados.
 * Sem imagens fictícias, percentuais inventados nem toques no jogo. */
class OverlayPanel(serviceContext:Context,private val onPause:()->Unit,private val onStop:()->Unit) {
    private val displays = requireNotNull(serviceContext.getSystemService(DisplayManager::class.java))
    private val context = if (Build.VERSION.SDK_INT >= 30) {
        val display = requireNotNull(displays.getDisplay(android.view.Display.DEFAULT_DISPLAY))
        serviceContext.createDisplayContext(display)
            .createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY, null)
    } else serviceContext
    private val options=serviceContext.getSharedPreferences("settings",Context.MODE_PRIVATE)
    private val wm=context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val navy=0xFB030D1C.toInt();private val cyan=0xFF39CFFF.toInt()
    private val gold=0xFFECC16B.toInt();private val white=0xFFF0F6FF.toInt()
    private val muted=0xFFB6C9DE.toInt()
    private var attached=false;private var expanded=false;private var paused=false
    private var minimized = options.getBoolean("panel_mini",false)
    private var lastResult:AnalysisResult?=null
    private val timer=android.os.Handler(android.os.Looper.getMainLooper())
    private var layoutSize = Point()
    private val displayChanges = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == android.view.Display.DEFAULT_DISPLAY && attached && availableSize() != layoutSize) {
                layoutPanel()
            }
        }
    }
    private val tick=object:Runnable{
        override fun run(){
            if(!attached)return
            lastResult?.let { refreshAge(it) }
            timer.postDelayed(this,1000)
        }
    }
    private val surface = object : LinearLayout(context) {
        override fun onConfigurationChanged(newConfig: Configuration) {
            super.onConfigurationChanged(newConfig)
            post { if (attached) layoutPanel() }
        }
    }.apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(7), dp(6), dp(7), dp(6))
        background = bg(navy, gold, 15)
    }
    private val badge=ImageView(context).apply { setImageResource(R.drawable.ic_assistant);visibility=View.GONE }
    private val heading=label("M",18,gold,true)
    private val compactArt = ImageView(context).apply {
        visibility = View.GONE
        scaleType = ImageView.ScaleType.CENTER_CROP
    }
    private val compact = label("Aguardando captura", 11, white).apply {
        setLines(5)
        ellipsize = android.text.TextUtils.TruncateAt.END
    }
    private val header = row().apply {
        gravity = Gravity.CENTER_VERTICAL
        minimumHeight = dp(48)
        isFocusable = true
        addView(badge,LinearLayout.LayoutParams(dp(22),dp(22)))
        addView(heading)
        addView(compactArt, LinearLayout.LayoutParams(dp(26), dp(26)))
        setOnLongClickListener {
            minimized = !minimized
            expanded = false
            updateHeading()
            layoutPanel()
            true
        }
        addView(compact, LinearLayout.LayoutParams(0, -2, 1f))
        setOnClickListener { toggle() }
        setOnTouchListener(Drag())
    }
    private val content=column()
    private val scroll=ScrollView(context).apply { isFillViewport=false;addView(content) }
    private val status=label("Aguardando captura",12,cyan,true)
    private val hero=label(context.getString(R.string.panel_unknown_hero),16,white,true)
    private val heroPortrait=ImageView(context).apply{scaleType=ImageView.ScaleType.CENTER_CROP;background=bg(0xFF172D46.toInt(),cyan,24);clipToOutline=true}
    private val heroSource=label("Sem evidência visual",10,muted)
    private val title=label(context.getString(R.string.panel_next_purchase),11,cyan,true)
    private val item=label("Aguardando informações",19,gold,true)
    private val itemArt=ImageView(context).apply { scaleType=ImageView.ScaleType.CENTER_CROP;background=bg(0xFF132C49.toInt(),gold,9);clipToOutline=true }
    private val reason=label("Abra o placar durante a partida.",12,white)
    private val threats=label("Sem ameaças confirmadas",11,muted)
    private val playerRows=column()
    private val economy=label("",10,muted)
    private val clock=label("Quadros analisados: 0",10,muted)
    private val diagnostic=label("",10,muted)
    private val p=WindowManager.LayoutParams(dp(62),WindowManager.LayoutParams.WRAP_CONTENT,
        WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
        WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or
        WindowManager.LayoutParams.FLAG_SECURE or
        WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
        android.graphics.PixelFormat.TRANSLUCENT).apply { gravity=Gravity.TOP or Gravity.END;x=dp(8);y=dp(70) }

    private val controls=row()
    init {
        surface.addView(header)
        surface.addView(scroll)
        content.addView(card(cyan).apply{addView(status)})
        content.addView(card(0xFF345776.toInt()).apply{
            addView(label("SEU HERÓI",10,muted,true))
            addView(row().apply{gravity=Gravity.CENTER_VERTICAL;addView(heroPortrait,LinearLayout.LayoutParams(dp(42),dp(42)))
                addView(column().apply{setPadding(dp(7),0,0,0);addView(hero);addView(heroSource)},LinearLayout.LayoutParams(0,-2,1f))})
        })
        content.addView(card(cyan).apply{
            addView(title)
            addView(row().apply{gravity=Gravity.CENTER_VERTICAL;addView(itemArt,LinearLayout.LayoutParams(dp(40),dp(40)))
                addView(item,LinearLayout.LayoutParams(0,-2,1f))})
            addView(label("JUSTIFICATIVA ESTRATÉGICA",10,cyan,true));addView(reason)
            addView(economy)
        })
        content.addView(card(0xFF345776.toInt()).apply{
            addView(label("AMEAÇAS DETECTADAS",11,cyan,true));addView(threats)
        })
        content.addView(card(0xFF345776.toInt()).apply{
            addView(label("JOGADORES E EQUIPAMENTOS OBSERVADOS",10,cyan,true));addView(playerRows)
        })
        content.addView(card(0xFF345776.toInt()).apply{
            addView(clock);addView(diagnostic)
        })
        val pause = label("Pausar", 12, white, true)
        styleAction(pause)
        pause.setOnClickListener {
            paused = !paused
            pause.text = if (paused) "Retomar" else "Pausar"
            onPause()
        }
        surface.addView(controls.apply{
            addView(pause,LinearLayout.LayoutParams(0,dp(46),1f))
            addView(action("Encerrar"){onStop()},LinearLayout.LayoutParams(0,dp(46),1f))
        })
        clearResult("Aguardando captura")
    }

    fun show() {
        if (attached) return
        updateHeading()
        p.alpha=options.getInt("panel_opacity",95).coerceIn(55,100)/100f
        if(options.getBoolean("panel_left",false))p.x=availableSize().x
        layoutPanel()
        wm.addView(surface, p)
        attached = true
        displays.registerDisplayListener(displayChanges, timer)
        timer.post(tick)
    }
    private fun updateHeading() {
        val data = lastResult
        val hasEvidence = data != null &&
            (data.hero != null || data.players.isNotEmpty() || data.draftPicks.isNotEmpty() || data.item != null)
        badge.visibility=if(minimized) View.VISIBLE else View.GONE
        heading.text = if (minimized) { if(paused) "Ⅱ" else if(hasEvidence) "●" else "…" } else if (expanded) "Análise da partida  −" else if (hasEvidence) "M •" else "M"
        heading.setTextColor(if (!minimized) gold else if (paused) muted else if (hasEvidence) cyan else gold)
        compactArt.visibility = if (!expanded && !minimized && compactArt.drawable != null) View.VISIBLE else View.GONE
        compact.visibility = if (expanded || minimized) View.GONE else View.VISIBLE
        header.contentDescription = if (minimized) "Restaurar painel compacto" else if (expanded) "Recolher painel" else "Expandir painel"
    }

    private fun toggle() {
        if (minimized) minimized = false else expanded = !expanded
        updateHeading()
        layoutPanel()
        if (expanded) lastResult?.let(::renderExpanded)
    }

    @Suppress("DEPRECATION")
    private fun availableSize(): Point {
        if (Build.VERSION.SDK_INT < 30) return Point().also { wm.defaultDisplay.getSize(it) }
        val metrics = wm.currentWindowMetrics
        val insets = metrics.windowInsets.getInsetsIgnoringVisibility(
            WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
        return Point((metrics.bounds.width() - insets.left - insets.right).coerceAtLeast(1),
            (metrics.bounds.height() - insets.top - insets.bottom).coerceAtLeast(1))
    }

    private fun layoutPanel() {
        val size = availableSize()
        layoutSize = size
        val preferred = if (expanded) (size.x * .44).toInt().coerceIn(dp(220), dp(320)) else if (minimized) dp(62) else dp(options.getInt("panel_dp",202).coerceIn(180,270))
        p.width = minOf(preferred, size.x)
        val headerWidth = (p.width - surface.paddingLeft - surface.paddingRight).coerceAtLeast(0)
        header.measure(View.MeasureSpec.makeMeasureSpec(headerWidth, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.UNSPECIFIED)
        controls.visibility=if(expanded)View.VISIBLE else View.GONE
        val chrome = (if(expanded)dp(46) else 0) + header.measuredHeight + surface.paddingTop + surface.paddingBottom
        val height = if (expanded) minOf(dp(460), (size.y * .75).toInt(), (size.y - chrome).coerceAtLeast(0)) else 0
        scroll.layoutParams = LinearLayout.LayoutParams(-1, height)
        scroll.visibility = if (expanded) View.VISIBLE else View.GONE
        p.height = minOf(chrome + height, size.y)
        clamp(size)
        if (attached) wm.updateViewLayout(surface, p)
    }

    fun showStatus(message: String) {
        status.text = message
        compact.text = message
    }

    fun clearResult(message: String) {
        lastResult = null
        compactArt.setImageDrawable(null)
        updateHeading()
        showStatus(message)
        diagnostic.text = ""
        clock.text = ""
        hero.setText(R.string.panel_unknown_hero)
        heroSource.text = ""
        heroPortrait.setImageDrawable(null)
        heroPortrait.visibility = View.GONE
        title.setText(R.string.panel_next_purchase)
        item.setText(R.string.panel_waiting_reading)
        itemArt.setImageDrawable(null)
        itemArt.visibility = View.GONE
        reason.text = ""
        threats.text = ""
        economy.text = ""
        playerRows.removeAllViews()
    }

    fun showResult(result:AnalysisResult){
        if (result.observedAt > 0 && !Evidence14.fresh(SystemClock.elapsedRealtime(), result.observedAt)) {
            clearResult("Dados antigos • abra o placar")
            return
        }
        lastResult=result
        status.text=result.status
        val art = result.players.asSequence().mapNotNull { it.itemImages[result.item] }.firstOrNull()
        if(art!=null)compactArt.setImageBitmap(art) else if(result.item!=null)compactArt.setImageResource(R.drawable.bm_layers) else compactArt.setImageDrawable(null)
        compactArt.contentDescription = if(art==null)"Símbolo genérico de equipamento" else result.item
        renderCompact(result)
        if (!expanded) {
            updateHeading()
            return
        }
        renderExpanded(result)
    }

    fun afterFrameCommit(callback: () -> Unit): Boolean {
        if (!attached || !surface.isHardwareAccelerated || !surface.viewTreeObserver.isAlive) return false
        surface.viewTreeObserver.registerFrameCommitCallback { timer.post(callback) }
        surface.invalidate()
        return true
    }

    private fun renderExpanded(result: AnalysisResult) {
        hero.text = result.hero ?: context.getString(R.string.panel_unknown_hero)
        heroSource.text=listOf(result.source,result.coverage).filter{it.isNotBlank()}.joinToString("\n")
        val own = result.players.singleOrNull {
            it.team == "Aliado" && (if (result.ownPlayerId != null) it.playerId == result.ownPlayerId
                                    else it.hero.equals(result.hero, true))
        }
        heroPortrait.setImageBitmap(own?.portrait)
        heroPortrait.visibility=if(own?.portrait!=null)View.VISIBLE else View.GONE
        title.text=if(result.draftPicks.isNotEmpty())"SELEÇÃO DE HERÓI" else context.getString(R.string.panel_next_purchase)
        item.text=if(result.draftPicks.isNotEmpty())result.draftPicks.mapIndexed{i,s->"${i+1}. $s"}.joinToString("\n") else result.item?:"Aguardando dados"
        val art=result.players.asSequence().mapNotNull{it.itemImages[result.item]}.firstOrNull()
        if(art!=null)itemArt.setImageBitmap(art) else itemArt.setImageResource(R.drawable.bm_layers)
        itemArt.contentDescription=if(art==null)"Símbolo genérico de equipamento" else result.item
        itemArt.visibility=if(result.item!=null&&result.draftPicks.isEmpty())View.VISIBLE else View.GONE
        reason.text=result.reason + result.recommendation?.alternative?.let { "\nAlternativa • $it" }.orEmpty()
        economy.text=result.purchaseDetail
        threats.text=result.threatSummary.ifBlank{"Sem evidência de ameaças"}
        playerRows.removeAllViews()
        if(result.players.isEmpty())playerRows.addView(label("Nenhum jogador confirmado por leituras repetidas.",11,muted))
        fun asEvidence(v:ObservedPlayer)=Panel16.Row(v.hero,v.team,v.items,v.gold,v.kda,v.level,v.playerId,v.slots)
        val evidence=result.players.take(10).map(::asEvidence)
        val groups=Panel16.groups(evidence,result.hero,result.ownPlayerId)
        val ownEvidence=groups.first().rows.singleOrNull()
        for(group in groups){
            if(group.rows.isEmpty()&&group.expected==null)continue
            val count=group.expected?.let{"/"+it}?: ""
            playerRows.addView(label(group.label.uppercase(java.util.Locale.ROOT)+" • "+group.rows.size+count+" linhas observadas",11,cyan,true))
            if(group.label=="Inimigos" && group.expected==5){
                val missing=5-group.rows.count{it.hero.isNotBlank()}
                if(missing>0)playerRows.addView(label("Identidade desconhecida • $missing de 5",11,muted))
            }
            if(group.rows.isEmpty())playerRows.addView(label("Sem observação suficiente.",10,muted))
            for(er in group.rows){
            val r=result.players.singleOrNull{if(er.id!=null)it.playerId==er.id else it.hero==er.hero&&it.team==er.side}?:continue
            playerRows.addView(row().apply{
                gravity=Gravity.CENTER_VERTICAL
                val iv=ImageView(context).apply{setImageBitmap(r.portrait);scaleType=ImageView.ScaleType.CENTER_CROP}
                if(r.portrait!=null)addView(iv,LinearLayout.LayoutParams(dp(28),dp(28)))
                addView(column().apply{
                    addView(label(r.hero.ifBlank { "Herói desconhecido" }+" • "+r.team,11,if(r.team=="Inimigo")0xFFFF9A9A.toInt() else white,true))
                    val stats=listOfNotNull(r.gold?.let{"Ouro provável $it"},r.kda?.let{"KDA $it"},r.level?.let{"Nível provável $it"}).joinToString("  |  ")
                    if(stats.isNotBlank())addView(label(stats,10,muted))
                    addView(label(Panel16.coverage(er),9,muted))
                    for(risk in Panel16.threats(GameData13.current,er,ownEvidence))addView(label(risk,10,gold))
                    if(r.items.isNotEmpty()){
                        addView(row().apply{for(name in r.items.take(6)){
                            val art=r.itemImages[name]
                            if(art!=null){
                                val pic=ImageView(context).apply{setImageBitmap(art);contentDescription=name}
                                addView(pic,LinearLayout.LayoutParams(dp(21),dp(21)))
                            }
                        }})
                        addView(label(r.items.joinToString(", "),9,muted))
                    }
                },LinearLayout.LayoutParams(0,-2,1f))
            })
        }
        }
        diagnostic.text=listOf(result.visionStatus,result.memorySource).filter { it.isNotBlank() }.joinToString(" • ")
        refreshAge(result)
    }
    private fun renderCompact(result: AnalysisResult) {
        val seconds = Evidence14.age(SystemClock.elapsedRealtime(), result.observedAt)?.div(1000)
        val age = seconds?.let { " • ${it}s" }.orEmpty()
        val state = when {
            !result.currentBoard && result.players.isNotEmpty() -> "Anterior"
            result.item != null && !result.boardComplete -> "Provisório • ${result.identified}/5"
            else -> "Atual"
        }
        compact.text = if (result.item == null) result.status + age
            else "$state$age\n${result.item}\n" + (result.recommendation?.componentNow?.let { "Agora • $it\n" } ?: result.recommendation?.alternative?.let { "Alternativa • $it\n" }).orEmpty() +
                result.reason.substringBefore('.').take(44)
    }
    private fun refreshAge(result:AnalysisResult) {
        val now = SystemClock.elapsedRealtime()
        if (result.observedAt > 0 && !Evidence14.fresh(now, result.observedAt)) {
            clearResult("Dados antigos • abra o placar")
            return
        }
        if (!expanded) { renderCompact(result); return }
        val age = Evidence14.age(now, result.observedAt)?.let { context.getString(R.string.panel_age_seconds, it / 1000) }
            ?: context.getString(R.string.panel_no_observation)
        val frames = context.getString(R.string.panel_frame_age, result.frameCount, age)
        clock.text = result.matchTime?.let {
            val time = if (result.clockEstimated) context.getString(R.string.panel_estimated_time, it) else it
            context.getString(R.string.panel_match_time, frames, time)
        } ?: frames
    }
    fun remove() {
        if (!attached) return
        attached = false
        timer.removeCallbacks(tick)
        displays.unregisterDisplayListener(displayChanges)
        wm.removeViewImmediate(surface)
    }
    private fun clamp(size: Point) {
        p.x = p.x.coerceIn(0, (size.x - p.width).coerceAtLeast(0))
        p.y = p.y.coerceIn(0, (size.y - p.height).coerceAtLeast(0))
    }
    private inner class Drag:View.OnTouchListener{
        private var size = Point()
        var ix=0;var iy=0;var dx=0f;var dy=0f;var moved=false
        override fun onTouch(v:View,e:MotionEvent):Boolean{
            when(e.actionMasked){
                MotionEvent.ACTION_DOWN->{size=availableSize();ix=p.x;iy=p.y;dx=e.rawX;dy=e.rawY;moved=false;return true}
                MotionEvent.ACTION_MOVE->{
                    val x=(e.rawX-dx).toInt();val y=(e.rawY-dy).toInt()
                    if(kotlin.math.abs(x)>dp(6)||kotlin.math.abs(y)>dp(6))moved=true
                    if(moved){p.x=if(v.layoutDirection==View.LAYOUT_DIRECTION_RTL) ix+x else ix-x;p.y=iy+y;clamp(size);if(attached)wm.updateViewLayout(surface,p)}
                    return true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        if (e.eventTime - e.downTime >= android.view.ViewConfiguration.getLongPressTimeout())
                            v.performLongClick()
                        else v.performClick()
                    }
                    return true
                }
                MotionEvent.ACTION_CANCEL->return true
            };return false
        }
    }
    private fun column()=LinearLayout(context).apply{orientation=LinearLayout.VERTICAL}
    private fun row()=LinearLayout(context).apply{orientation=LinearLayout.HORIZONTAL}
    private fun card(stroke:Int)=column().apply{
        background=bg(0xFF11223B.toInt(),stroke,9);setPadding(dp(6),dp(5),dp(6),dp(5))
        layoutParams=LinearLayout.LayoutParams(-1,-2).apply{topMargin=dp(5)}
    }
    private fun label(s:String,size:Int,color:Int,bold:Boolean=false)=TextView(context).apply{
        text=s;textSize=size.toFloat();setTextColor(color);setPadding(dp(2),dp(2),dp(2),dp(2))
        if(bold)setTypeface(null,Typeface.BOLD)
    }
    private fun styleAction(view: TextView) = with(view) {
        gravity = Gravity.CENTER
        background = bg(0xFF1B3957.toInt(), 0xFF315D83.toInt(), 8)
    }
    private fun action(s:String,click:()->Unit)=label(s,12,white,true).apply{
        styleAction(this)
        setOnClickListener { click() }
    }
    private fun bg(fill:Int,stroke:Int,radius:Int)=GradientDrawable().apply{setColor(fill);setStroke(dp(1),stroke);cornerRadius=dp(radius).toFloat()}
    private fun dp(n:Int)=(n*context.resources.displayMetrics.density).toInt()
}
