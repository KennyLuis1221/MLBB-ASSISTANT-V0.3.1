package com.mlbb.assistant

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.AppOpsManager
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Process
import android.provider.Settings
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.ArrayAdapter
import android.widget.AutoCompleteTextView
import android.widget.Button
import android.widget.CheckBox
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast

/** V0.4: home simples, draft e dicas offline multi-heroi.
 */
class MainActivity : Activity() {
    private val requestProjection = 7301
    private val prefs by lazy { getSharedPreferences("settings", MODE_PRIVATE) }
    private var statusLabel: TextView? = null
    private var permissionLabel: TextView? = null
    private var consentBox: CheckBox? = null
    private var page = "home"
    @Volatile private var replayRevision=0
    private var replayExport: String? = null
    private val navy = 0xFF030B17.toInt()
    private val slate = 0xFF0D2036.toInt()
    private val white = 0xFFF3F7FA.toInt()
    private val muted = 0xFF9DB2C7.toInt()
    private val gold = 0xFFE9BF70.toInt()
    private val cyan = 0xFF32C6F7.toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN)
        CatalogStorage.load(this)
        window.statusBarColor = navy
        window.navigationBarColor = navy
        showHome()
    }
    override fun onResume() {
        super.onResume()
        refreshStatus()
    }
    @Deprecated("Back used for small built-in screens")
    override fun onBackPressed() {
        if (page != "home") showHome() else super.onBackPressed()
    }

    private fun root(): LinearLayout {
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(22), dp(22), dp(38))
            setBackgroundColor(navy)
        }
        setContentView(ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(navy)
            addView(content)
            if (Build.VERSION.SDK_INT >= 30) {
                setOnApplyWindowInsetsListener { view, insets ->
                    val bars = insets.getInsets(android.view.WindowInsets.Type.systemBars() or
                        android.view.WindowInsets.Type.displayCutout())
                    view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                    insets
                }
            }
        })
        return content
    }
    override fun onConfigurationChanged(config:android.content.res.Configuration){
        super.onConfigurationChanged(config)
        if(page=="home")showHome()
    }

    private fun showHome() {
        replayRevision++
        page="home"
        consentBox=null
        statusLabel=null
        permissionLabel=null
        BrandHome(this).mount(root(),::showSession){ index ->
            when(index){
                0 -> showDraft()
                1 -> showCombat()
                2 -> showBuildCompare()
                3 -> showDatabase()
                4 -> showDiagnostics()
                5 -> showSettings()
            }
        }
    }

    private fun showSession(){
        page="session"
        val ui=root()
        back(ui,"Painel flutuante")
        val stateCard = card()
        stateCard.addView(label("STATUS DO ASSISTENTE", 12, gold, true))
        statusLabel = label("", 14, white)
        permissionLabel = label("", 12, muted)
        stateCard.addView(space(7))
        stateCard.addView(statusLabel)
        stateCard.addView(space(5))
        stateCard.addView(permissionLabel)
        ui.addView(stateCard)
        refreshStatus()
        ui.addView(space(18))
        ui.addView(label("PRIMEIRO ACESSO", 12, gold, true))
        ui.addView(label("Autorize somente as permissões necessárias para o jogo. A captura de tela sempre exige confirmação do Android.", 12, muted))
        ui.addView(space(7))
        ui.addView(button("Permissões e privacidade") { showPermissions() })
        ui.addView(space(9))
        consentBox = CheckBox(this).apply {
            text = "Autorizo analisar localmente as capturas do MLBB durante esta sessão."
            textSize = 12f
            setTextColor(white)
            buttonTintList = android.content.res.ColorStateList.valueOf(cyan)
            isChecked = false
        }
        ui.addView(consentBox)
        ui.addView(button("▶  INICIAR ANÁLISE OFFLINE", true) { startCapture() })
        ui.addView(button("■  Encerrar assistência") {
            stopService(Intent(this, ProjectionService::class.java))
        })
        ui.addView(label("Mantenha o cabeçalho pressionado para minimizar. Toque para expandir e arraste para mover.",13,muted))
    }

    private fun showSettings(){
        page="settings"
        val ui=root()
        back(ui,"Configurações")
        ui.addView(label("Painel flutuante",16,gold,true))
        PanelSettings(this,prefs).mount(ui)
        ui.addView(button("Validação de campo e relatórios"){showDiagnostics()})
        ui.addView(button("Permissões e privacidade"){showPermissions()})
        ui.addView(label("Calibração e replays",16,gold,true))
        ui.addView(space(12))
        ui.addView(button("TESTAR RECONHECIMENTO COM CAPTURAS") {
            val pick=Intent(Intent.ACTION_OPEN_DOCUMENT).apply{
                addCategory(Intent.CATEGORY_OPENABLE);type="*/*"
                putExtra(Intent.EXTRA_MIME_TYPES, arrayOf("image/*", "video/*"))
                putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
            }
            startActivityForResult(pick,7302)
        })
        ui.addView(button("CALIBRAR PLACAR COM PRINT") {
            val pick=Intent(Intent.ACTION_OPEN_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="image/*"}
            startActivityForResult(pick,7303)
        })
        ui.addView(button("CALIBRAR SLOT VAZIO") {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "image/*"
            }, 7309)
        })
        ui.addView(button("CALIBRAR NÍVEL NO PLACAR"){
            if(BoardCalibration.decode(prefs.getString("board_calibration",null))==null){toast("Calibre primeiro os retratos e itens do placar.");return@button}
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="image/*"},7304)
        })
        ui.addView(button("CALIBRAR SALDO NA LOJA"){
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply{addCategory(Intent.CATEGORY_OPENABLE);type="image/*"},7305)
        })
        ui.addView(button("Configurações avançadas  ⚙") { showAdvanced() })
        ui.addView(space(14))
        ui.addView(label("Versão ${BuildConfig.VERSION_NAME} • catálogo ${GameData13.current?.date ?: "indisponível"}", 11, muted))
    }

    private fun showDraft() {
        page = "draft"
        val ui = root()
        back(ui, "ESCOLHA INTELIGENTE DE HERÓIS")
        ui.addView(label("Escolha por composição", 24, gold, true))
        ui.addView(label("Dados comunitários e regras locais. Ausências de medida não são taxas de vitória.", 12, muted))
        ui.addView(space(15))
        val lanes = arrayOf("Selva", "EXP", "Meio", "Ouro", "Roam")
        val lane = Spinner(this)
        lane.adapter = ArrayAdapter(this, android.R.layout.simple_spinner_dropdown_item, lanes)
        ui.addView(label("Qual posição você vai jogar?", 13, white, true))
        lane.setSelection(listOf("Selva", "EXP", "Meio", "Ouro", "Roam")
            .indexOf(prefs.getString("lane_hint", "Selva") ?: "Selva").coerceAtLeast(0))
        ui.addView(lane)
        val ranks=Spinner(this).apply{adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,listOf("all","epic","legend","mythic","honor","glory"))}
        ui.addView(label("Ranque da referência",12,white));ui.addView(ranks)
        val allies = input("Aliados selecionados (separe por vírgulas)", "")
        val enemies = input("Inimigos revelados (separe por vírgulas)", "")
        val favorites = input("Seus heróis favoritos (opcional)", prefs.getString("draft_favorites","").orEmpty())
        val bans = input("Banidos (separe por vírgulas)", "")
        ui.addView(space(12))
        for (f in listOf(allies, enemies, favorites, bans)) {
            ui.addView(f)
            ui.addView(space(9))
        }
        val result = card()
        result.addView(label("SUGESTÕES INICIAIS POR FUNÇÃO (NÃO SÃO COUNTERS)", 12, cyan, true))
        Strategy13.draft(lane.selectedItem.toString(), "", "", "", "").take(3).forEachIndexed { index, pick ->
            result.addView(label((index + 1).toString() + ". " + pick.hero, 17, gold, true))
            result.addView(label(pick.reason, 12, white))
        }
        ui.addView(button("SUGERIR 3 HERÓIS", true) {
            prefs.edit().putString("lane_hint",lane.selectedItem.toString()).putString("draft_favorites",favorites.text.toString()).putString("strategy_rank",ranks.selectedItem.toString()).apply()
            result.removeAllViews()
            val picks = Strategy13.draft(lane.selectedItem.toString(), allies.text.toString(), enemies.text.toString(), favorites.text.toString(), bans.text.toString(),ranks.selectedItem.toString())
            picks.forEachIndexed { i, pick ->
                result.addView(label((i + 1).toString() + ".  " + pick.hero, 18, gold, true))
                result.addView(label(pick.reason, 12, white))
                result.addView(space(9))
            }
            if (picks.isEmpty()) result.addView(label("Nenhuma escolha válida encontrada.", 13, muted))
            val db=GameData13.current
            if(db!=null){
                fun parse(s:String)=s.split(",",";").map{it.trim()}.filter{it.isNotBlank()}
                val suggestions=Draft14.bans(db,parse(allies.text.toString()),parse(favorites.text.toString()),parse(enemies.text.toString()),parse(bans.text.toString()),ranks.selectedItem.toString())
                result.addView(label("BANIMENTOS SUGERIDOS • CONTRA A COMPOSIÇÃO INFORMADA",12,cyan,true))
                if(suggestions.isEmpty())result.addView(label("Informe aliados ou personagens planejados para avaliar riscos.",12,muted))
                for(v in suggestions){result.addView(label(v.hero,15,gold,true));result.addView(label(v.reason,12,white))}
                val ownNames=parse(allies.text.toString())
                val enemyNames=parse(enemies.text.toString())
                val banned=parse(bans.text.toString())
                val rank=ranks.selectedItem.toString()
                val chosen=picks.firstOrNull()?.hero
                if(chosen!=null){
                    val laneKey=mapOf("Selva" to "Jungle","EXP" to "Exp","Meio" to "Mid","Ouro" to "Gold","Roam" to "Roam")[lane.selectedItem.toString()]
                    val lock=if(laneKey!=null)mapOf(laneKey to chosen)else emptyMap()
                    val scenario=Team15.report(db,ownNames+chosen,enemyNames,rank,lock)
                    if(scenario!=null){
                        result.addView(label("CENÁRIO DE COMPOSIÇÃO COM "+chosen,13,cyan,true))
                        result.addView(label("Posições possíveis: "+scenario.allies.byLane.entries.joinToString(" • "){it.key+": "+it.value},12,white))
                        result.addView(label(scenario.allyConditions.joinToString(" • "),12,white))
                        result.addView(label("Adversário: "+scenario.enemyConditions.joinToString(" • "),12,muted))
                        result.addView(label("Pares de confronto medidos: "+scenario.counters.measured+"; por regra: "+scenario.counters.estimated,12,muted))
                        for(r in scenario.risks)result.addView(label("Risco: "+r.hero+" contra "+r.against+" • "+(r.measured?.let{it.toString()+" p.p. observados"}?:r.reasons.joinToString(", ")),12,white))
                        val responses=Team15.responses(db,ownNames,enemyNames,banned,chosen,rank)
                        if(responses.isNotEmpty()){
                            result.addView(label("RESPOSTAS ADVERSÁRIAS POSSÍVEIS • CENÁRIOS, NÃO PREVISÃO",12,cyan,true))
                            for(r in responses)result.addView(label(r.hero+" pode ameaçar "+r.threatened+" • "+(r.measured?.let{it.toString()+" p.p. observados"}?:"estimativa por características"),12,white))
                        }
                    }
                }

            }
        })
        ui.addView(space(12))
        ui.addView(result)
        ui.addView(space(10))
        ui.addView(label("Catálogo local: " + HeroCatalog.heroes.size + " heróis cadastrados. Se algum nome não for encontrado, confira a grafia. Heróis banidos não devem ser considerados elegíveis.", 11, muted))
    }

    private fun showBuildCompare(){
        page="compare"
        val ui=root();back(ui,"Comparador de builds")
        val db=GameData13.current?:return
        ui.addView(label("Comparação de atributos e eventos modelados. Não considera todos os efeitos condicionais nem afirma melhor build global.",12,muted))
        val hero=input("Seu herói","Layla")
        val level=input("Seu nível","15")
        val targets=input("Alvos: nome|ouro|nível|K/D/A|item+item; próximo","Tigreal||15||Valkyrie's Shield")
        val first=input("Build A: itens separados por vírgula","")
        val second=input("Build B: itens separados por vírgula","")
        val sale=input("Valores de venda reais por slot: 1=ouro,2=ouro (opcional)","")
        val budget=input("Saldo atual real (opcional)","")
        val pool=input("Itens candidatos a troca (opcional)","")
        for(v in listOf(hero,level,targets,first,second,sale,budget,pool)){
            ui.addView(label(v.hint.toString(),12,cyan,true))
            ui.addView(v); ui.addView(space(10))
        }
        val out=card()
        ui.addView(button("COMPARAR"){
            out.removeAllViews()
            val h=db.hero(hero.text.toString());val l=level.text.toString().toIntOrNull()
            val players=Manual131.players(targets.text.toString(),db,5)
            fun list(s:String)=s.split(",",";").map{it.trim()}.filter{it.isNotBlank()}
            if(h==null||l==null||l !in 1..15||players.errors.isNotEmpty()||players.players.any{it.level==null}){out.addView(label("Confira herói, nível e alvos com nível informado.",12,muted));return@button}
            val a=list(first.text.toString());val b=list(second.text.toString())
            val results=BuildCompare14.rank(db,h.name,l,listOf(a,b),players.players)
            fun fmt(v:Double?)=v?.let{String.format(java.util.Locale.US,"%.1f",it)}?:"indisponível"
            if(results.size!=listOf(a,b).distinct().size)out.addView(label("Build inválida ou com conflito de equipamento.",12,muted))
            for(r in results){
                val m=r.metrics
                m.warnings.distinct().forEach { out.addView(label(it,12,gold)) }
                out.addView(label(if(r.items==a)"Cenário A" else "Cenário B",14,gold,true))
                out.addView(label("Preço de referência: "+m.price+" • Pontuação do modelo: "+fmt(r.score)+" • Hit básico "+fmt(m.basicHit)+" • média de eventos "+fmt(m.sampleSkillDamage)+" ("+m.skillSamples+" amostras) • HP efetivo físico "+fmt(m.physicalEhp)+" • mágico "+fmt(m.magicEhp),12,white))
            }
            val pairs=sale.text.toString().split(",",";").mapNotNull{v->v.split("=",limit=2).takeIf{it.size==2}?.let{parts->val idx=parts[0].trim().toIntOrNull();val value=parts[1].trim().toIntOrNull();if(idx!=null&&value!=null)(idx-1) to value else null}}.toMap()
            if(pairs.isNotEmpty()){
                val swaps=BuildCompare14.swaps(db,h.name,l,a,list(pool.text.toString()),pairs,budget.text.toString().toIntOrNull(),players.players)
                out.addView(label("TROCAS CONDICIONAIS (1 OU 2 SLOTS)",12,cyan,true))
                if(swaps.isEmpty())out.addView(label("Nenhuma troca positiva e acessível no modelo. Informe seis itens e valores reais.",12,muted))
                for(s in swaps.take(1))out.addView(label(s.oldItems.joinToString(" + ")+" → "+s.newItems.joinToString(" + ")+" • custo líquido "+s.netCost+" ouro • ganho "+fmt(s.score),12,white))
            }
        })
        ui.addView(out)
    }

    private fun showCombat() {
        page="combat"
        val ui=root();back(ui,"Simulador de dano")
        val db=GameData13.current?:return
        ui.addView(label("Modelo parcial: nível interpolado, atributos estáticos e eventos explícitos. Não simula automaticamente todas as passivas, ranks de skill ou combos.",12,muted))
        val hero=input("Herói atacante","Eudora");val enemy=input("Alvo","Tigreal")
        val level=input("Nível atacante","15");val enemyLevel=input("Nível alvo","15")
        val items=input("Itens atacante, separados por vírgula","Holy Crystal, Divine Glaive")
        val enemyItems=input("Itens alvo, separados por vírgula","Valkyrie's Shield")
        val physical=input("Dano físico bruto por hit (opcional)","")
        val magic=input("Dano mágico bruto por hit (opcional)","1000")
        val trueDmg=input("Dano verdadeiro bruto (opcional)","")
        val hits=input("Número de hits de cada tipo","1")
        val sequence=input("Combo de eventos: índices separados por vírgula (opcional)","")
        val stacks=input("Stacks Soul Steal (Aldous, opcional)","")
        val targetHp=input("HP do alvo exigido pela fórmula (opcional)","")
        val targetLost=input("HP perdido do alvo (opcional)","")
        val crystal=input("Holy Crystal: bônus percentual conhecido (21–35, opcional)","")
        val axe=input("War Axe: stacks conhecidas (0–6, opcional)","")
        val wings=check("Blood Wings: escudo ativo no atacante")
        val emblem=input("Emblema atacante (opcional, nível 60)","")
        val talents=input("Três talentos, separados por vírgula (opcional)","")
        val spell=input("Feitiço atacante (opcional)","")
        val magicGuard=check("Ativar redução mágica temporária de Valkyrie's Shield no alvo")
        val shield=input("Escudo inicial do alvo","0")
        val radiant=input("Cargas atuais de Radiant Armor no alvo (0–6)","")
        val nearby=input("Inimigos a até 5 unidades de Dominance Ice no alvo (0–5)","")
        val scorch=input("Segundos completos de queimadura de Glowing Wand (1–3)","")
        val rate=input("Ataques por segundo conhecidos (opcional)","")
        val heal=input("Cura bruta recebida (opcional)","")
        val anti=check("Lifebane ativo no alvo")
        val echo=check("Lightning Truncheon pronto • incluir uma ativação em habilidade")
        val ambush=check("Heptaseas pronto • ataque básico após 5 s sem troca")
        for(v in listOf(hero,enemy,level,enemyLevel,items,enemyItems,physical,magic,trueDmg,hits,sequence,stacks,targetHp,targetLost,crystal,axe,emblem,talents,spell,shield,radiant,nearby,scorch,rate,heal)){
            ui.addView(label(v.hint.toString(),12,cyan,true))
            ui.addView(v); ui.addView(space(10))
        }
        ui.addView(echo);ui.addView(ambush);ui.addView(anti);ui.addView(magicGuard);ui.addView(wings)
        val out=card()
        ui.addView(button("CALCULAR"){
            out.removeAllViews()
            fun list(s:String)=s.split(",",";").map{it.trim()}.filter{it.isNotBlank()}
            val h=db.hero(hero.text.toString());val e=db.hero(enemy.text.toString())
            val setup=if(listOf(emblem,talents,spell).any{it.text.toString().isNotBlank()})Loadout14.Selection(emblem.text.toString(),60,list(talents.text.toString()),spell.text.toString()) else null
            val base=h?.let{Combat132.stats(db,it.name,level.text.toString().toIntOrNull()?:0,list(items.text.toString()),setup)}
            val crystalText=crystal.text.toString().trim();val axeText=axe.text.toString().trim()
            val crystalPct=crystalText.toDoubleOrNull();val axeCount=axeText.toIntOrNull()
            if(crystalText.isNotEmpty()&&crystalPct==null||axeText.isNotEmpty()&&axeCount==null){out.addView(label("Parâmetros de passiva inválidos.",12,muted));return@button}
            val effects=if(base!=null&&h!=null)Effects16.apply(db,h.name,base,Effects16.Inputs(crystalPct,axeCount,wings.isChecked))else null
            val a=effects?.stats
            val defender=e?.let{Combat132.stats(db,it.name,enemyLevel.text.toString().toIntOrNull()?:0,list(enemyItems.text.toString()))}
            val n=hits.text.toString().toIntOrNull()
            val sh=shield.text.toString().toDoubleOrNull()
            if(a==null||defender==null||n==null||n !in 1..100||sh==null||!sh.isFinite()||sh<0){
                out.addView(label("Confira heróis, níveis, nomes e quantidade de itens.",13,muted));return@button
            }
            val events=mutableListOf<Combat132.Hit>()
            fun extra(field:EditText,effect:Collective20.Effect):Double?{
                if(field.text.isBlank())return 0.0
                if(defender.items.none{effect in db.knowledge.effects[it].orEmpty()})return null
                return Effect22.evaluate(effect,true,count=field.text.toString().toIntOrNull(),level=enemyLevel.text.toString().toIntOrNull())
            }
            val defense=extra(radiant,Collective20.Effect.REPEATED)
            val hybrid=extra(nearby,Collective20.Effect.FORTRESS)
            if(defense==null||hybrid==null){out.addView(label("Confira cargas e equipamentos defensivos do alvo.",13,gold));return@button}
            val d=defender.copy(mdef=defender.mdef?.plus(defense+hybrid),pdef=defender.pdef?.plus(hybrid))
            if(scorch.text.isNotBlank()){
                val ticks=scorch.text.toString().toIntOrNull()
                val burn=Effect22.evaluate(Collective20.Effect.BURN,true,d.hp,ticks)
                if(burn==null||ticks==null||ticks<1||a.items.none{Collective20.Effect.BURN in db.knowledge.effects[it].orEmpty()}){
                    out.addView(label("Equipe Glowing Wand e confirme 1 a 3 segundos de queimadura.",13,gold));return@button
                }
                events.add(Combat132.Hit(burn/ticks,Combat132.Damage.MAGIC,ticks))
            }
            for((v,t) in listOf(physical to Combat132.Damage.PHYSICAL,magic to Combat132.Damage.MAGIC,trueDmg to Combat132.Damage.TRUE)){
                val text=v.text.toString().trim()
                if(text.isNotEmpty()){
                    val x=text.toDoubleOrNull()
                    if(x==null||!x.isFinite()||x<0){out.addView(label("Dano bruto inválido.",12,muted));return@button}
                    events.add(Combat132.Hit(x,t,n))
                }
            }
            fun fmt(v:Double?)=v?.let{String.format(java.util.Locale.US,"%.1f",it)}?:"não disponível"
            if(echo.isChecked || ambush.isChecked){
                val basic=ambush.isChecked
                val item=if(basic)"Blade of the Heptaseas" else "Lightning Truncheon"
                if(echo.isChecked && basic || item !in a.items || basic && a.physical==null || events.isEmpty()){
                    out.addView(label("Selecione um gatilho por vez, equipe o item e informe o dano do golpe.",13,muted))
                    return@button
                }
                val value=Knowledge21.proc(if(basic)Collective20.Effect.AMBUSH else Collective20.Effect.ECHO,
                    Knowledge21.Window(a.physical?:0.0,a.magic,0.0,null,basic,true,if(basic)5.0 else 0.0))
                if(value==null){out.addView(label("Atributos insuficientes para esta passiva.",13,muted));return@button}
                events.add(Combat132.Hit(value,if(basic)Combat132.Damage.PHYSICAL else Combat132.Damage.MAGIC))
                out.addView(label("$item • +${fmt(value)} bruto uma vez no alvo",13,gold))
            }
            val extracted=Combat132.events(db,h!!.name)
            out.addView(label("COMBOS DE REFERÊNCIA • NÃO SÃO SIMULAÇÕES COMPLETAS",12,cyan,true))
            for(c in db.combos[h.name].orEmpty()){
                val skills=db.skills[h.name].orEmpty().map{it.name}.toSet()
                out.addView(label(c.type+": "+c.steps.joinToString(" → "){step->when(step){"@BASIC"->"Ataque básico";"@UNKNOWN"->"etapa desconhecida";else->step+if(step !in skills)" (forma ausente)" else if(db.skills[h.name].orEmpty().any{it.name==step && "forma referenciada" in it.tags})" (sem fórmula)" else ""}},12,white))
            }
            val soul=stacks.text.toString().toIntOrNull()?.takeIf{it in 0..1000}
            val hpInput=targetHp.text.toString().trim().toDoubleOrNull()?.takeIf{it.isFinite()&&it>=0}
            val lostInput=targetLost.text.toString().trim().toDoubleOrNull()?.takeIf{it.isFinite()&&it>=0}
            if(targetHp.text.toString().isNotBlank()&&hpInput==null||targetLost.text.toString().isNotBlank()&&lostInput==null){
                out.addView(label("HP informado inválido.",12,muted));return@button
            }
            effects?.shield?.let{out.addView(label("Escudo condicional Blood Wings: "+fmt(it),12,white))}
            effects?.warAxeTrueFraction?.let{out.addView(label("War Axe: fração de dano verdadeiro condicional "+fmt(it*100)+"% (não adicionada automaticamente)",12,white))}
            effects?.warnings?.forEach{out.addView(label(it,11,muted))}
            val sequenceText=sequence.text.toString().trim()
            if(sequenceText.isNotBlank()){
                val indices=sequenceText.split(",",";").map{it.trim().toIntOrNull()}
                if(indices.size>30||indices.any{it==null||it !in 1..extracted.size}){
                    out.addView(label("Confira os índices da lista de eventos; máximo 30.",12,muted))
                }else{
                    val chosen=indices.map{extracted[it!!-1]}
                    val rawEvents=chosen.map{ev->Combat132.raw(ev,a,soul,hpInput,lostInput)?.let{Combat132.Hit(it,ev.type)}}
                    if(rawEvents.any{it==null})out.addView(label("Combo indisponível: atributo de escalamento ausente.",12,muted))
                    else {
                        val combo=Combat132.combo(rawEvents.filterNotNull(),a,d,sh,magicGuard.isChecked)
                        out.addView(label("Sequência condicional informada: "+fmt(combo?.damage)+" de dano • "+chosen.joinToString(" → "){it.skill},13,cyan,true))
                    }
                }
            }
            val result=Combat132.combo(events,a,d,sh,magicGuard.isChecked)
            out.addView(label("Dano total: "+fmt(result?.damage)+" • HP retirado: "+fmt(result?.healthDamage)+" • HP restante: "+fmt(result?.hpLeft),17,gold,true))
            out.addView(label("Ataque físico "+fmt(a.physical)+" • poder mágico "+fmt(a.magic)+" • crítico "+fmt(a.crit)+"% • CDR "+fmt(a.cooldown)+"%",13,white))
            out.addView(label("HP alvo "+fmt(d.hp)+" • defesa física "+fmt(d.pdef)+" • defesa mágica "+fmt(d.mdef),13,white))
            out.addView(label("HP efetivo físico "+fmt(Combat132.effectiveHP(d,Combat132.Damage.PHYSICAL))+" • mágico "+fmt(Combat132.effectiveHP(d,Combat132.Damage.MAGIC)),13,white))
            rate.text.toString().toDoubleOrNull()?.takeIf{it in 0.0..10.0}?.let{r->
                a.physical?.let{out.addView(label("DPS físico básico hipotético (taxa informada): "+fmt(Combat132.dps(it,r,a,d,Combat132.Damage.PHYSICAL)),13,white))}
            }
            heal.text.toString().toDoubleOrNull()?.takeIf{it.isFinite()&&it>=0}?.let{out.addView(label("Cura recebida no cenário: "+fmt(Combat132.shieldOrHeal(it,d,anti.isChecked)),13,white))}
            out.addView(label("EVENTOS DE HABILIDADE EXTRAÍDOS • valores da descrição, não ranks calculados",12,cyan,true))
            for((idx,ev) in extracted.withIndex()){
                val raw=Combat132.raw(ev,a,soul,hpInput,lostInput)
                out.addView(label((idx+1).toString()+". "+ev.skill+" • "+ev.type+" • bruto "+fmt(raw)+" • mitigado "+fmt(raw?.let{Combat132.hit(Combat132.Hit(it,ev.type),a,d)})+(if(ev.conditional)" • condicional" else " • evento isolado"),11,white))
            }
            out.addView(label("Efeitos não simulados: "+(a.unmodeled+d.unmodeled).distinct().joinToString("; "),11,muted))
        })
        ui.addView(out)
    }

    private fun showDatabase() {
        page="database"
        val ui=root()
        back(ui,"Biblioteca")
        val db=GameData13.current
        if(db==null){ui.addView(label("Banco indisponível; modo anterior ativo.",14,muted));return}
        ui.addView(label("Snapshot comunitário "+db.date,17,gold,true))
        ui.addView(label(db.heroes.size.toString()+" heróis • "+db.items.size+" equipamentos • "+db.skills.values.sumOf{it.size}+" habilidades registradas",13,white))
        ui.addView(label("Confrontos e sinergias: medidas parciais; ausências são estimativas por características, não taxas de vitória.",12,muted))
        ui.addView(button("Dicas de build para meu herói"){showBuild()})
        Library21(this,db).mount(ui)
        val a=input("Seu herói","Hanzo")
        val e=input("Outro herói","Tigreal")
        val rank=Spinner(this).apply{adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,listOf("all","epic","legend","mythic","honor","glory"))}
        ui.addView(rank)
        ui.addView(a);ui.addView(e)
        val out=card()
        ui.addView(button("ANALISAR CONFRONTO") {
            out.removeAllViews()
            val hero=db.hero(a.text.toString())
            val rival=db.hero(e.text.toString())
            if(hero==null||rival==null||hero.name==rival.name){out.addView(label("Informe dois heróis distintos do catálogo.",12,muted));return@button}
            out.addView(label(hero.name+" • "+hero.damage+" • "+hero.lanes.joinToString(", "),16,gold,true))
            out.addView(label("Atributos de referência: "+hero.stats.entries.joinToString(" • "){it.key+"="+it.value},11,white))
            for(skill in db.skills[hero.name].orEmpty()){
                out.addView(label(skill.name,13,cyan,true))
                out.addView(label(skill.description,12,white))
                out.addView(label("CD: "+skill.cooldown.joinToString("/")+" • custo: "+skill.cost.joinToString("/")+" • efeitos detectados: "+skill.tags.joinToString(", ")+" • escalamentos: "+skill.scaling.joinToString(", "),11,muted))
            }
            val counter=Strategy13.matchup(db,hero.name,rival.name,rank=rank.selectedItem.toString())
            val synergy=Strategy13.matchup(db,hero.name,rival.name,true,rank.selectedItem.toString())
            out.addView(label("Confronto: "+(counter.measured?.let{it.toString()+" p.p. observados"}?:"sem medida; hipótese "+counter.estimate),14,cyan,true))
            out.addView(label(counter.reasons.joinToString(" • "),12,white))
            out.addView(label("Sinergia: "+(synergy.measured?.let{it.toString()+" p.p. observados"}?:"sem medida; hipótese "+synergy.estimate),14,cyan,true))
            out.addView(label(synergy.reasons.joinToString(" • "),12,white))
        })
        ui.addView(out)
        val itemName=input("Nome do equipamento","Malefic Roar")
        val itemCard=card()
        ui.addView(itemName)
        ui.addView(button("CONSULTAR EQUIPAMENTO"){
            itemCard.removeAllViews()
            val v=db.canonicalItem(itemName.text.toString())?.let{db.items[it]}
            itemCard.addView(label(v?.name?:"Não identificado",16,gold,true))
            if(v!=null){
                v.rule?.let { r -> itemCard.addView(label(r.event+" • "+r.revision+"\n"+r.formula,13,cyan)) }
                itemCard.addView(label("Preço referência: "+v.price+" • "+v.category+" • "+v.bonus,12,white))
                itemCard.addView(label("Receita: "+v.recipe.joinToString(" + ")+" • passiva/ativa: "+v.passive+" "+v.active,12,muted))
                itemCard.addView(label(listOf(v.unique,v.passiveText,v.activeText).filter{it.isNotBlank()}.joinToString("\n"),12,white))
                itemCard.addView(label(if(Strategy13.eligible(db,v))"Candidato final" else "Componente, especial ou histórico; não candidato final",11,muted))
            }
        })
        ui.addView(itemCard)
        ui.addView(label("Fonte: wiki Mobile Legends / achedon12/mlbb / arena.rone.dev. Consulte DATA_ATTRIBUTION no código. Não é dado oficial do patch.",11,muted))
    }

    private fun showBuild() {
        page = "build"
        val ui = root()
        back(ui, "DICAS DE EQUIPAMENTOS")
        ui.addView(label("Meu herói e minha build", 23, gold, true))
        ui.addView(label("Simulador do motor local. Informe apenas dados conhecidos; ouro total não é orçamento de compra.", 12, muted))
        ui.addView(space(14))
        val choice = AutoCompleteTextView(this).apply {
            setText(prefs.getString("hero_hint", "") ?: "")
            hint = "Digite ou selecione seu herói"
            threshold = 1
            setAdapter(ArrayAdapter(this@MainActivity, android.R.layout.simple_dropdown_item_1line, HeroCatalog.heroes))
            setSingleLine(true)
            setTextColor(white)
            setHintTextColor(muted)
            setPadding(dp(14), dp(15), dp(14), dp(15))
            background = background(slate, slate, 12)
        }
        ui.addView(choice)
        ui.addView(space(13))
        val armor = check("Inimigos com defesa física elevada")
        val healing = check("Inimigos com muita cura")
        val magic = check("Ameaça de dano mágico explosivo")
        for (c in listOf(armor, healing, magic)) ui.addView(c)
        val rivals=input("Inimigos: nome|ouro total|nível|K/D/A|item+item; próximo herói","")
        val team=input("Aliados: mesmo formato; separe com ponto e vírgula","")
        val total=input("Meu ouro total (opcional)","")
        val ownLevel=input("Meu nível (1–15)","")
        val complete=check("Confirme que todos os itens próprios foram informados (ou inventário vazio)")
        ui.addView(complete)
        val pos=Spinner(this).apply{adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,listOf("Automática","Selva","EXP","Meio","Ouro","Roam"))}
        val ranks=Spinner(this).apply{adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,listOf("all","epic","legend","mythic","honor","glory"))}
        ui.addView(pos);ui.addView(ranks)
        val enemyItems=input("Itens adversários agregados (nomes, vírgula)","")
        val owned=input("Itens já comprados (nomes, vírgula)","")
        val minute=input("Minuto da partida (opcional)","")
        val budget=input("Ouro disponível (opcional)","")
        val knownPrice=input("Preço restante (opcional: nome=valor)","")
        for(f in listOf(rivals,team,total,ownLevel,enemyItems,owned,minute,budget,knownPrice)){ui.addView(f);ui.addView(space(6))}
        ui.addView(space(9))
        val result = card()
        result.addView(label("Selecione um herói para consultar dicas.", 13, muted))
        ui.addView(button("ANALISAR OPÇÕES", true) {
            val hero = HeroCatalog.find(choice.text.toString())
            if (hero == null) {
                toast("Herói não encontrado no catálogo")
                return@button
            }
            result.removeAllViews()
            result.addView(label(hero + "  •  " + HeroCatalog.rolesOf(hero).joinToString(" / "), 17, gold, true))
            result.addView(space(7))
            val db=GameData13.current?:run{toast("Banco indisponível");return@button}
            fun playerText(s:String)=if("|" !in s)s.replace(",",";") else s
            val foes=Manual131.players(playerText(rivals.text.toString()),db,5)
            val allies=Manual131.players(playerText(team.text.toString()),db,4)
            val rawItems=enemyItems.text.toString().split(",",";").map{it.trim()}.filter{it.isNotBlank()}
            val items=rawItems.mapNotNull(db::canonicalItem)
            if(foes.errors.isNotEmpty()||allies.errors.isNotEmpty()||items.size!=rawItems.size||
                (foes.players+allies.players).map{it.hero}.let{it.size!=it.distinct().size||hero in it}){
                result.addView(label("Confira os nomes e campos: "+(foes.errors+allies.errors).joinToString("; "),12,muted));return@button
            }
            // Manual items are aggregate observations, not assigned to invented owners.
            prefs.edit().putString("build_lane",pos.selectedItem.toString()).putString("strategy_rank",ranks.selectedItem.toString()).apply()
            val advice=Strategy13.recommend(StrategicEngine.State(hero,
                owned.text.toString().split(",",";").map{it.trim()}.filter{it.isNotBlank()},
                foes.players,allies.players,ownGold=total.text.toString().toIntOrNull()?.takeIf{it>=0},
                ownLevel=ownLevel.text.toString().toIntOrNull()?.takeIf{it in 1..15},
                minute=minute.text.toString().toIntOrNull()?.takeIf{it in 0..99},
                lane=pos.selectedItem.toString().takeUnless{it=="Automática"},rank=ranks.selectedItem.toString(),
                budget=budget.text.toString().toIntOrNull()?.takeIf{it>=0},
                prices=knownPrice.text.toString().split("=",limit=2).let{v->
                    val name=db.canonicalItem(v.firstOrNull().orEmpty())
                    val value=v.getOrNull(1)?.trim()?.toIntOrNull()
                    if(name!=null&&value!=null&&value>=0)mapOf(name to value)else emptyMap()},
                inventoryKnown=complete.isChecked,enemyItemsAggregate=items,
                armorHint=armor.isChecked||items.any{it in setOf("Blade Armor","Antique Cuirass","Dominance Ice")},
                healingHint=healing.isChecked,magicHint=magic.isChecked))
            result.addView(label("PRÓXIMO: "+(advice.next?:"Aguardando"),18,cyan,true))
            result.addView(label(advice.reason,12,white))
            result.addView(label(advice.profile,12,muted))
            for(loadout in Tactics132.loadouts(db,hero,pos.selectedItem.toString().takeUnless{it=="Automática"},ranks.selectedItem.toString())){
                result.addView(label("CONFIGURAÇÃO DE REFERÊNCIA • "+loadout.source,12,cyan,true))
                result.addView(label(loadout.emblem+" • "+loadout.talents.joinToString(", ")+" • "+loadout.spell+" • "+loadout.support+" registros (não partidas)",12,white))
            }
            result.addView(label(advice.threat,12,muted))
            result.addView(label(advice.purchase.orEmpty(),12,muted))
            result.addView(label("Combinações avaliadas: "+advice.evaluated,12,muted))
            result.addView(label("Dicas experimentais. Confirme os efeitos dos itens no patch atual antes de comprar.", 11, muted))
        })
        ui.addView(space(12))
        ui.addView(result)
    }

    private fun showPermissions() {
        page = "permissions"
        val ui = root()
        back(ui, "PERMISSÕES E PRIVACIDADE")
        ui.addView(label("Você controla o acesso", 23, gold, true))
        ui.addView(space(15))
        ui.addView(button("1  Permitir painel flutuante") {
            startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:" + packageName)))
        })
        ui.addView(space(10))
        ui.addView(button("2  Permitir identificar MLBB aberto") {
            startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
        })
        if (Build.VERSION.SDK_INT >= 33) {
            ui.addView(space(10))
            ui.addView(button("3  Autorizar notificações") {
                if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED)
                    requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
                else toast("Notificações já permitidas")
            })
        }
        ui.addView(space(15))
        ui.addView(button("Continuar para o consentimento"){showSession()})
        ui.addView(label("A captura requer autorização. Imagens e análises permanecem no aparelho.",12,muted))
    }

    private fun showAdvanced() {
        page = "advanced"
        val ui = root()
        back(ui, "CONFIGURAÇÕES AVANÇADAS")
        val game = input("Pacote MLBB", prefs.getString("game_package", "com.mobile.legends").orEmpty())
        val hero = input("Confirmar seu herói na próxima captura", prefs.getString("live_hero_hint", "").orEmpty())
        val inputs = listOf(game, hero)
        for (field in inputs) {
            ui.addView(field)
            ui.addView(space(9))
        }
        ui.addView(button("SALVAR CONFIGURAÇÃO", true) {
            val chosen = HeroCatalog.find(hero.text.toString())
            if (hero.text.isNotBlank() && chosen == null) return@button toast("Confira o nome do herói")
            val editor = prefs.edit().putString("game_package", game.text.toString().trim())
                .putString("live_hero_hint", chosen.orEmpty())
            editor.apply()
            showHome()
        })
        ui.addView(button("IMPORTAR CATÁLOGO TSV") {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE)
                type = "*/*"
            }, 7307)
        })
        ui.addView(button("RESTAURAR CATÁLOGO ANTERIOR") {
            AlertDialog.Builder(this).setTitle("Restaurar o catálogo anterior?")
                .setMessage("O catálogo restaurado será usado depois de encerrar e reabrir o aplicativo.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Restaurar") { _, _ ->
                    Thread {
                        val restored = runCatching { CatalogStorage.restorePrevious(this) }
                        runOnUiThread {
                            restored.onSuccess { toast("Catálogo $it restaurado. Force a parada e abra novamente.") }
                                .onFailure { toast("Cópia anterior inválida ou indisponível") }
                        }
                    }.start()
                }.show()
        })
    }

    private fun refreshStatus() {
        statusLabel?.text = "Strategic Memory Engine • offline"
        permissionLabel?.text = "Painel: " + if (Settings.canDrawOverlays(this)) "permitido" else "aguarda permissão"
        permissionLabel?.append("   •   Acesso de uso: " + if (hasUsageAccess()) "permitido" else "aguarda permissão")
    }

    private fun hasUsageAccess(): Boolean {
        val appOps = getSystemService(APP_OPS_SERVICE) as AppOpsManager
        return appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName) ==
            AppOpsManager.MODE_ALLOWED
    }

    private fun startCapture() {
        if(GameData13.current==null){toast("Banco offline inválido. Reinstale o APK.");return}
        if (consentBox?.isChecked != true) return toast("Autorize a captura para esta sessão")
        if (!Settings.canDrawOverlays(this)) return toast("Autorize o painel flutuante nas permissões")
        if (!hasUsageAccess()) return toast("Autorize o acesso de uso nas permissões")
        val gamePackage = prefs.getString("game_package", "com.mobile.legends") ?: "com.mobile.legends"
        if (!gamePackage.contains('.')) return toast("Pacote do jogo inválido nas configurações")
        val mgr = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        if (Build.VERSION.SDK_INT >= 34) toast("No seletor do Android, escolha somente o aplicativo MLBB")
        startActivityForResult(mgr.createScreenCaptureIntent(), requestProjection)
    }

    @Deprecated("Activity result retained to keep this APK dependency-free")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if(requestCode==7322){
            val files=pendingReport
            pendingReport=null
            val uri=data?.data
            if(resultCode==RESULT_OK && uri!=null){
                if(files==null){toast("Reabra a prévia para exportar novamente");return}
                Thread{
                    val ok=runCatching { Field22.write(checkNotNull(contentResolver.openOutputStream(uri,"wt")),files) }.isSuccess
                    runOnUiThread{if(!isDestroyed)toast(if(ok)"Relatório salvo" else "Falha ao gravar o relatório")}
                }.start()
            }
            return
        }
        if(requestCode in 7304..7305){
            if(resultCode==RESULT_OK)data?.data?.let{showFieldCalibration(it,requestCode==7304)}
            return
        }
        if (requestCode == 7309) {
            if (resultCode == RESULT_OK) data?.data?.let(::showEmptySlotCalibration)
            return
        }
        if(requestCode==7303){
            if(resultCode==RESULT_OK)data?.data?.let{showCalibration(it)}
            return
        }
        if(requestCode==7302){
            if (resultCode == RESULT_OK && data != null) {
                val selections = data.clipData?.let { clip -> (0 until clip.itemCount).map { clip.getItemAt(it).uri } }
                    ?: listOfNotNull(data.data)
                val replayUris = selections
                if (replayUris.isNotEmpty()) showReplay(replayUris)
            }
            return
        }
        if (requestCode == 7306 || requestCode == 7308) {
            if (resultCode == RESULT_OK) data?.data?.let { uri ->
                runCatching { requireNotNull(contentResolver.openOutputStream(uri)).use {
                    val report = if (requestCode == 7306) diagnosticText() else checkNotNull(replayExport)
                    it.write(report.toByteArray(Charsets.UTF_8))
                } }.onSuccess { toast("Diagnóstico exportado") }
                    .onFailure { toast("Falha ao exportar: " + it.javaClass.simpleName) }
            }
            return
        }
        if (requestCode == 7307) {
            if (resultCode == RESULT_OK) data?.data?.let { uri ->
                Thread {
                    val imported = runCatching {
                        requireNotNull(contentResolver.openInputStream(uri)).use { CatalogStorage.update(this, it) }
                    }
                    runOnUiThread {
                        imported.onSuccess { toast("Catálogo $it salvo. Force a parada do aplicativo nas configurações do Android e abra novamente.") }
                            .onFailure { toast("Catálogo rejeitado: " + it.javaClass.simpleName) }
                    }
                }.start()
            }
            return
        }
        if (requestCode == requestProjection && resultCode == RESULT_OK && data != null) {
            val intent = Intent(this, ProjectionService::class.java)
                .setAction(ProjectionService.ACTION_START)
                .putExtra(ProjectionService.EXTRA_RESULT_CODE, resultCode)
                .putExtra(ProjectionService.EXTRA_RESULT_DATA, data)
            startForegroundService(intent)
            val pkg=prefs.getString("game_package","com.mobile.legends")?:"com.mobile.legends"
            // The foreground application can itself be the authorized projection source.
            if (pkg == packageName) return
            toast("Captura autorizada. Iniciando MLBB.")
            val launch=packageManager.getLaunchIntentForPackage(pkg)
            if(launch!=null)startActivity(launch) else toast("Abra o MLBB manualmente.")
        } else if (requestCode == requestProjection) {
            getSharedPreferences("capture_diagnostics", MODE_PRIVATE).edit()
                .putString("ultimo", org.json.JSONObject().put("captura", "Permissão negada pelo Android")
                    .put("servico_ativo", false).toString()).apply()
            toast("Captura não autorizada")
        }
    }

    private fun showEmptySlotCalibration(uri: Uri) {
        page = "empty-setup"
        val ui = root()
        back(ui, "CALIBRAÇÃO DE SLOT VAZIO")
        ui.addView(label("Marque os cantos do interior de um slot comprovadamente vazio no placar. Use o mesmo tema e resolução da captura ao vivo.", 12, muted))
        val status = label("Abrindo imagem", 14, cyan, true)
        ui.addView(status)
        Thread {
            val image = runCatching {
                var saved: android.graphics.Bitmap? = null
                ReplaySequence(contentResolver).read(listOf(uri)) { frame ->
                    saved = frame.bitmap.copy(android.graphics.Bitmap.Config.ARGB_8888, false)
                }
                checkNotNull(saved)
            }
            runOnUiThread {
                image.onFailure { status.text = "Não foi possível abrir a imagem" }
                val bitmap = image.getOrNull() ?: return@runOnUiThread
                if (page != "empty-setup" || isDestroyed || isFinishing) {
                    bitmap.recycle()
                    return@runOnUiThread
                }
                var reference: EmptySlotReference? = null
                status.text = "Marque dois cantos opostos"
                val view = CalibrationView(this, bitmap, 2) { points ->
                    reference = points.takeIf { it.size == 2 }?.let { EmptySlotReference.create(bitmap, it[0], it[1]) }
                    status.text = if (reference != null) "Referência selecionada" else "Marque o interior de um slot"
                }
                ui.addView(view, LinearLayout.LayoutParams(-1, dp(280)))
                ui.addView(button("REFAZER MARCAS") { view.reset() })
                ui.addView(button("SALVAR REFERÊNCIA", true) {
                    val selected = reference ?: return@button toast("Marque um slot vazio válido")
                    prefs.edit().putString("empty_slot_calibration", selected.encode()).apply()
                    toast("Referência salva. Encerre e reinicie a captura.")
                    showHome()
                })
                ui.addView(button("REMOVER REFERÊNCIA") {
                    prefs.edit().remove("empty_slot_calibration").apply()
                    showHome()
                })
            }
        }.start()
    }

    private fun showCalibration(uri:Uri){
        page="calibration"
        val ui=root()
        back(ui,"CALIBRAÇÃO DO PLACAR")
        ui.addView(label("Selecione um print do placar aberto, sem o painel por cima. Marque o centro dos retratos e slots (mesmo vazios). A imagem não será armazenada.",13,white))
        val hint=label("Carregando imagem...",15,cyan,true)
        ui.addView(hint)
        ui.addView(button("APAGAR CALIBRAÇÃO SALVA"){
            prefs.edit().remove("board_calibration").apply()
            toast("Calibração apagada; reinicie a assistência.")
        })
        Thread{
            try{
                val opts=android.graphics.BitmapFactory.Options().apply{inJustDecodeBounds=true}
                contentResolver.openInputStream(uri)?.use{android.graphics.BitmapFactory.decodeStream(it,null,opts)}
                require(opts.outWidth>opts.outHeight&&opts.outHeight>0){"Escolha um print horizontal"}
                var sample=1
                while(maxOf(opts.outWidth,opts.outHeight)/sample>2200)sample*=2
                val bmp=contentResolver.openInputStream(uri)?.use{
                    android.graphics.BitmapFactory.decodeStream(it,null,android.graphics.BitmapFactory.Options().apply{inSampleSize=sample})
                }?:error("Imagem inválida")
                runOnUiThread{
                    if(page!="calibration"||isFinishing||isDestroyed){bmp.recycle();return@runOnUiThread}
                    var layout:BoardCalibration.Layout?=null
                    val aspect=bmp.width.toDouble()/bmp.height
                    hint.text="1/10 • "+BoardCalibration.instructions[0]
                    val marker=CalibrationView(this,bmp){points->
                        layout=BoardCalibration.create(aspect,points)
                        hint.text=if(points.size<10)(points.size+1).toString()+"/10 • "+BoardCalibration.instructions[points.size]
                            else if(layout!=null)"Confira as caixas azuis nos 10 jogadores e nos slots." else "Marcas incoerentes. Desfaça ou refaça."
                    }
                    ui.addView(marker,LinearLayout.LayoutParams(-1,dp(260)))
                    ui.addView(button("DESFAZER ÚLTIMA MARCA"){marker.undo()})
                    ui.addView(button("REFAZER MARCAÇÕES"){marker.reset()})
                    ui.addView(button("SALVAR CALIBRAÇÃO",true){
                        val x=layout
                        if(x==null){toast("Complete as 10 marcas válidas.");return@button}
                        prefs.edit().putString("board_calibration",x.encode()).apply()
                        toast("Calibração salva. Reinicie assistência e teste com print.")
                        showHome()
                    })
                    ui.addView(label("A calibração só define regiões. Não garante a identificação correta. Se o placar mudar, refaça.",11,muted))
                }
            }catch(e:Exception){runOnUiThread{hint.text="Não foi possível ler print horizontal: "+e.javaClass.simpleName}}
        }.start()
    }

    private fun showFieldCalibration(uri:Uri,levels:Boolean){
        page="fields";val ui=root();back(ui,if(levels)"NÍVEL NO PLACAR" else "SALDO NA LOJA")
        val board=if(levels)BoardCalibration.decode(prefs.getString("board_calibration",null))else null
        if(levels&&board==null){ui.addView(label("Calibre o placar primeiro.",14,muted));return}
        val key=if(levels)"levels_calibration" else "budget_calibration"
        val instructions=if(levels)listOf("Canto superior esquerdo do número de nível da primeira linha esquerda","Canto inferior direito do mesmo número","Canto superior esquerdo do nível da primeira linha direita","Canto inferior direito do mesmo número")
          else listOf("Canto superior esquerdo do SALDO disponível na loja, não o preço de item","Canto inferior direito do SALDO")
        val hint=label("Carregando captura...",14,cyan,true)
        ui.addView(label("Use um print verdadeiro da tela correspondente, na mesma resolução da captura. Delimite apenas o número. A imagem não será armazenada. Resultado precisa repetir em dois quadros.",12,muted))
        ui.addView(hint)
        ui.addView(button("APAGAR CALIBRAÇÃO DESTE CAMPO"){prefs.edit().remove(key).apply();toast("Calibração removida; reinicie assistência.")})
        Thread{
            try{
                val opts=android.graphics.BitmapFactory.Options().apply{inJustDecodeBounds=true}
                contentResolver.openInputStream(uri)?.use{android.graphics.BitmapFactory.decodeStream(it,null,opts)}
                require(opts.outWidth>opts.outHeight&&opts.outHeight>0)
                var sample=1
                while(maxOf(opts.outWidth,opts.outHeight)/sample>2200)sample*=2
                val bmp=contentResolver.openInputStream(uri)?.use{android.graphics.BitmapFactory.decodeStream(it,null,android.graphics.BitmapFactory.Options().apply{inSampleSize=sample})}?:error("Print inválido")
                runOnUiThread{
                    if(page!="fields"||isFinishing||isDestroyed){bmp.recycle();return@runOnUiThread}
                    var profile:Fields15.Profile?=null
                    hint.text=instructions.first()
                    val marker=CalibrationView(this,bmp,instructions.size){points->
                        profile=Fields15.create(bmp.width.toDouble()/bmp.height,points,board)
                        hint.text=if(points.size<instructions.size)instructions[points.size] else if(profile!=null)"Confira a região marcada." else "Região inválida; refaça as marcas."
                    }
                    ui.addView(marker,LinearLayout.LayoutParams(-1,dp(280)))
                    ui.addView(button("DESFAZER"){marker.undo()})
                    ui.addView(button("REFAZER"){marker.reset()})
                    ui.addView(button("SALVAR",true){
                        val p=profile
                        if(p==null){toast("Marque as regiões válidas.");return@button}
                        prefs.edit().putString(key,p.encode()).apply();toast("Salvo. Reinicie a assistência.");showHome()
                    })
                }
            }catch(e:Exception){runOnUiThread{hint.text="Não foi possível abrir a captura horizontal."}}
        }.start()
    }

    private fun diagnosticText(): String {
        val saved = getSharedPreferences("capture_diagnostics", MODE_PRIVATE).getString("ultimo", null)
        val data = saved?.let { runCatching { org.json.JSONObject(it) }.getOrNull() } ?: org.json.JSONObject()
        return data.put("apk", BuildConfig.VERSION_NAME)
            .put("android_api", Build.VERSION.SDK_INT)
            .put("permissao_painel", Settings.canDrawOverlays(this))
            .put("permissao_acesso_uso", hasUsageAccess())
            .put("permissao_notificacao", Build.VERSION.SDK_INT < 33 ||
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED)
            .toString(2)
    }

    private var pendingReport:Map<String,String>?=null
    private fun showDiagnostics() {
        page="diagnostics"
        val ui=root()
        back(ui,"Diagnósticos")
        val raw=diagnosticText()
        val snapshot=org.json.JSONObject(raw)
        fun value(key:String)=snapshot.optString(key,"—").takeUnless{it=="null"}?:"—"
        fun section(name:String,vararg rows:String){
            val box=card()
            box.addView(label(name,15,gold,true))
            box.addView(label(rows.joinToString("\n"),14,white))
            ui.addView(box);ui.addView(space(10))
        }
        val mode=check("Modo de validação de campo").apply {
            isChecked=Field22.enabled(this@MainActivity)
            setOnCheckedChangeListener{_,on->
                prefs.edit().putBoolean("field22",on).apply()
                toast(if(on)"Inicie uma nova captura para registrar a sessão" else "Registro de campo desligado")
            }
        }
        ui.addView(mode)
        ui.addView(label("Ative antes da captura. Registro local rotativo, sem imagens, áudio ou texto bruto do OCR. Exporte antes da próxima sessão.",12,muted))
        ui.addView(button("EXPORTAR RELATÓRIO DE TESTE",true){previewField()})
        ui.addView(button("Anotar erro"){annotate(snapshot)})
        ui.addView(button("Atualizar diagnóstico"){showDiagnostics()})
        Field22.failure?.let{ui.addView(label(it,14,gold))}
        fun granted(k:String)=if(snapshot.optBoolean(k))"permitido" else "pendente"
        section("Captura",value("captura"),"Painel • "+granted("permissao_painel"),"Acesso de uso • "+granted("permissao_acesso_uso"),"Notificações • "+granted("permissao_notificacao"))
        section("Última observação",value("estado"),"Meu herói • "+value("heroi_proprio"),value("cobertura"),"Objetivo • "+value("base"),value("justificativa_base"))
        section("Desempenho","OCR • "+value("ocr"),"Processados • "+value("quadros_processados"),"Descartados • "+value("quadros_descartados"),"Entrega • "+value("latencia_entrega_ms")+" ms","Memória • "+value("memoria"),"Último erro • "+value("ultimo_erro"))
        val details=label(raw,12,muted).apply{visibility=View.GONE;setTextIsSelectable(true)}
        ui.addView(button("Dados técnicos ▾"){details.visibility=if(details.visibility==View.GONE)View.VISIBLE else View.GONE})
        ui.addView(details)
        ui.addView(button("Exportar JSON técnico"){
            startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                addCategory(Intent.CATEGORY_OPENABLE); type="application/json"
                putExtra(Intent.EXTRA_TITLE,"buildmaster-diagnostico.json")
            },7306)
        })
        ui.addView(button("Excluir registros de campo"){
            AlertDialog.Builder(this).setMessage("Apagar histórico e notas de campo deste aparelho e desligar o registro? O diagnóstico normal será mantido.")
                .setNegativeButton("Cancelar",null).setPositiveButton("Excluir"){_,_->
                    pendingReport=null
                    Field22.erase(this){runOnUiThread{if(!isDestroyed && page=="diagnostics")showDiagnostics()}}
                }.show()
        })
    }
    private fun annotate(snapshot:org.json.JSONObject){
        val id=Field22.session(this)
        if(id==null || !Field22.enabled(this) || snapshot.optString("sessao_campo")!=id){
            toast("Ative o modo de campo e faça uma captura antes de anotar.");return
        }
        val box=card()
        val category=Spinner(this).apply{adapter=ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,Field22.categories)}
        val expected=input("Valor esperado, sem dados pessoais","").apply{filters=arrayOf(android.text.InputFilter.LengthFilter(100))}
        box.addView(category);box.addView(expected)
        val number=snapshot.optLong("quadros_processados")
        AlertDialog.Builder(this).setTitle("Anotar • quadro $number").setView(box).setNegativeButton("Cancelar",null)
            .setPositiveButton("Salvar"){_,_->
                if(id==Field22.session(this)&&Field22.enabled(this)){
                    Field22.append(this,id,"nota",org.json.JSONObject().put("tipo",category.selectedItem.toString())
                        .put("esperado",expected.text.toString().trim()).put("quadro",number)
                        .put("estado_versao",snapshot.optLong("estado_versao")).put("partida",snapshot.optString("partida")))
                    toast("Nota registrada separadamente")
                }
            }.show()
    }
    private fun previewField(){
        page="report"
        val ui=root()
        back(ui,"Relatório de campo")
        val info=label("Preparando prévia…",14,muted)
        ui.addView(info)
        Field22.preview(this){result->runOnUiThread{
            if(page!="report"||isDestroyed||isFinishing)return@runOnUiThread
            val parts=result.getOrNull()?.parts
            if(parts==null){info.text="Falha ao abrir o histórico local";return@runOnUiThread}
            info.text=if("sessao.jsonl" !in parts)"Sem sessão registrada. Apenas os arquivos selecionados e o resumo serão incluídos."
                else "Desmarque o que deseja excluir. O resumo usa somente os arquivos selecionados. Confira se as notas contêm dados pessoais."
            val selected=parts.mapValues{(name,body)->
                val pick=check("$name • ${body.length} caracteres").apply{isChecked=name!="notas.jsonl"}
                ui.addView(pick)
                val preview=label("",12,muted).apply{visibility=View.GONE}
                var offset=0
                ui.addView(button("Visualizar trecho • $name"){
                    val end=minOf(body.length,offset+2500)
                    preview.text="Trecho ${offset+1}–$end de ${body.length}\n"+body.substring(offset,end)
                    preview.visibility=View.VISIBLE
                    offset=if(end==body.length)0 else end
                })
                ui.addView(preview)
                pick
            }
            ui.addView(button("Salvar ZIP",true){
                val files=parts.filterKeys{selected.getValue(it).isChecked}
                if(files.isEmpty()){toast("Selecione ao menos um arquivo");return@button}
                pendingReport=files
                startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply{
                    addCategory(Intent.CATEGORY_OPENABLE);type="application/zip"
                    putExtra(Intent.EXTRA_TITLE,"Buildmaster-0.22-${System.currentTimeMillis()}.zip")
                },7322)
            })
        }}
    }
    private fun showReplay(uris: List<Uri>) {
        val token=++replayRevision
        page = "replay"
        replayExport = null
        val ui = root()
        back(ui, "TESTE LOCAL POR SEQUÊNCIA")
        ui.addView(label("Selecione de 3 a 300 imagens em ordem temporal ou um vídeo autorizado de até cinco minutos. Imagens usam passo de 1 s. Vídeos usam a posição do quadro na faixa.", 12, muted))
        val status = label("Analisando capturas…", 14, cyan, true)
        ui.addView(status)
        val results = card()
        ui.addView(results)
        Thread {
            val outcome = runCatching {
                val digests = mutableSetOf<String>()
                val frames = org.json.JSONArray()
                var latest: AnalysisResult? = null
                val analyzer = OfflineTextAnalyzer(this, replay = true)
                try {
                    ReplaySequence(contentResolver).read(uris) { frame ->
                        if (isDestroyed || token!=replayRevision) throw InterruptedException()
                        val digest = ReplaySequence.contentHash(frame.bitmap)
                        val duplicate = !digests.add(digest)
                        val began=System.nanoTime()
                        val reading = if (duplicate) null else analyzer.analyze(frame.bitmap, "", 1_000 + frame.timeMs)
                        if (reading != null) latest = reading
                        val export = org.json.JSONObject().put("quadro", frame.index)
                            .put("tempo_ms", frame.timeMs).put("sha256", digest).put("duplicado", duplicate)
                        if (reading != null) export.put("estado", reading.status)
                            .put("latencia_us",(System.nanoTime()-began)/1000).put("etapas_us",org.json.JSONObject(reading.stages))
                            .put("objetivo",reading.item?:org.json.JSONObject.NULL).put("motivo",reading.reason)
                            .put("cobertura",reading.coverage).put("eventos",org.json.JSONArray(reading.events))
                            .put("erro",reading.localError?:org.json.JSONObject.NULL).put("partida",reading.matchId)
                            .put("placar_atual", reading.currentBoard)
                            .put("tempo_partida", reading.matchTime ?: org.json.JSONObject.NULL)
                            .put("heroi_proprio", reading.hero ?: org.json.JSONObject.NULL)
                            .put("ocr", reading.ocrSummary)
                            .put("jogadores", LiveDiagnostics.playerRows(reading))
                        frames.put(export)
                    }
                } finally {
                    analyzer.close()
                }
                val export = org.json.JSONObject().put("apk", BuildConfig.VERSION_NAME)
                    .put("origem", "replay_local").put("passo_ms", 1000)
                    .put("quadros", frames).toString(2)
                Triple(export, latest, frames.length() - digests.size)
            }
            runOnUiThread {
                if (token!=replayRevision || page != "replay" || isFinishing || isDestroyed) return@runOnUiThread
                outcome.onSuccess { (export, reading, duplicates) ->
                    replayExport = export
                    status.text = "Sequência processada • $duplicates duplicatas excluídas"
                    results.addView(button("EXPORTAR LEITURA JSON") {
                        startActivityForResult(Intent(Intent.ACTION_CREATE_DOCUMENT).apply {
                            addCategory(Intent.CATEGORY_OPENABLE)
                            type = "application/json"
                            putExtra(Intent.EXTRA_TITLE, "mlbb-leitura.json")
                        }, 7308)
                    })
                    if (reading != null) {
                        results.addView(label(reading.status, 13, cyan, true))
                        results.addView(label(reading.visionStatus, 12, muted))
                        results.addView(label("Herói • ${reading.hero ?: "desconhecido"}", 14, gold, true))
                        results.addView(label("Compra • ${reading.item ?: "indisponível"}", 14, gold, true))
                        results.addView(label(reading.reason, 12, white))
                        for (player in reading.players) {
                            val slots = player.visualSlots.joinToString(", ") { "${it.index + 1}: ${it.name}" }
                            results.addView(label("${player.hero} • ${player.team} • ${slots.ifBlank { "itens desconhecidos" }}", 12, white))
                        }
                    }
                }.onFailure { status.text = "Falha na leitura (${it.javaClass.simpleName})" }
            }
        }.start()
    }

    private fun back(ui: LinearLayout, name: String) {
        ui.addView(button("‹  Voltar") { showHome() }.apply{
            gravity=android.view.Gravity.START or android.view.Gravity.CENTER_VERTICAL
            background=null
            setTextColor(gold)
        })
        ui.addView(space(12))
        ui.addView(label(name, 20, white, true))
        ui.addView(space(5))
    }
    private fun card(): LinearLayout = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(15), dp(16), dp(15), dp(16))
        background = background(slate, 0xFF071424.toInt(), 16, 0xFF244C6A.toInt())
    }
    private fun input(hintText: String, value: String): EditText = EditText(this).apply {
        setText(value)
        contentDescription=hintText
        hint = hintText
        textSize = 14f
        setTextColor(white)
        setHintTextColor(muted)
        setPadding(dp(14), dp(13), dp(14), dp(13))
        background = background(slate, slate, 12)
    }
    private fun check(value: String): CheckBox = CheckBox(this).apply {
        text = value
        textSize = 13f
        setTextColor(white)
        buttonTintList = android.content.res.ColorStateList.valueOf(cyan)
    }
    private fun button(value: String, primary: Boolean = false, click: () -> Unit): Button = Button(this).apply {
        text = value
        textSize = 14f
        isAllCaps = false
        setTextColor(if (primary) navy else white)
        background = background(
            if (primary) gold else 0xFF132C46.toInt(),
            if (primary) 0xFFF6D797.toInt() else 0xFF08182B.toInt(),
            13, if(primary)gold else 0xFF285580.toInt()
        )
        minimumHeight=dp(48)
        setPadding(dp(12),dp(10),dp(12),dp(10))
        layoutParams=LinearLayout.LayoutParams(-1,-2).apply{bottomMargin=dp(7)}
        setOnClickListener { click() }
    }
    private fun label(value: String, size: Int, color: Int, bold: Boolean = false): TextView = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        setTextColor(color)
        if (bold) setTypeface(null, Typeface.BOLD)
    }
    private fun background(start: Int, end: Int, radius: Int, stroke: Int? = null): GradientDrawable =
        GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT, intArrayOf(start, end)).apply {
            cornerRadius = dp(radius).toFloat()
            if (stroke != null) setStroke(dp(1), stroke)
        }
    private fun space(height: Int): View = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(1, dp(height))
    }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun toast(value: String) = Toast.makeText(this, value, Toast.LENGTH_LONG).show()
}
