package com.mlbb.assistant

import kotlin.math.abs

/** Deterministic candidate optimization with explicit data provenance and unknowns. */
object Strategy13 {
 data class Matchup(val measured:Double?,val estimate:Double,val reasons:List<String>)
 data class Buy(val target:String,val remaining:Int?,val component:String?,val detail:String)
 private val retired=setOf("Bloodlust Axe","Calamity Reaper","Necklace of Durance","Scarlet Phantom","Shadow Twinblades","Magic Potion","Power Potion","Rock Potion")
 private val armor=setOf("Antique Cuirass","Blade Armor","Chastise Pauldron","Dominance Ice","Brute Force Breastplate","Dreadnaught Armor","Steel Legplates","Leather Jerkin")
 private val resist=setOf("Valkyrie's Shield","Radiant Armor","Oracle","Silence Robe","Magic Resist Cloak")
 private val penetration=setOf("Malefic Roar","Malefic Gun")
 private val antiHeal=setOf("Glowing Wand","Sea Halberd","Dominance Ice")
 private val crit=setOf("Berserker's Fury","Haas' Claws","Windtalker","Great Dragon Spear")
 private val control=setOf("Crowd Control","Control","Initiator")
 private val laneMap=mapOf("Selva" to "Jungle","EXP" to "Exp","Meio" to "Mid","Ouro" to "Gold","Roam" to "Roam")
 private fun has(h:GameData13.Hero,t:Set<String>)=h.traits.any{it in t}
 fun matchup(db:GameData13.Snapshot,a:String,b:String,ally:Boolean=false,rank:String="all"):Matchup {
  val h=db.hero(a)?:return Matchup(null,0.0,listOf("perfil ausente"))
  val e=db.hero(b)?:return Matchup(null,0.0,listOf("perfil ausente"))
  if(h.name==e.name)return Matchup(null,0.0,listOf("mesmo herói"))
  val measured=if(ally)db.teammate(h.name,e.name,rank)else db.counter(h.name,e.name,rank)
  val reasons=mutableListOf<String>();var score=0.0
  fun add(n:Double,s:String){score+=n;reasons.add(s)}
  if(ally){
    if(has(h,control)&&("Marksman" in e.roles||"Mage" in e.roles))add(2.0,"controle + dano")
    if(has(e,control)&&("Marksman" in h.roles||"Mage" in h.roles))add(2.0,"dano + controle")
    if("Tank" in h.roles&&"Marksman" in e.roles||"Tank" in e.roles&&"Marksman" in h.roles)add(2.0,"linha de frente + dano")
    if(h.damage!=e.damage&&h.damage!="Mixed"&&e.damage!="Mixed")add(1.0,"diversidade de dano")
    if("Support" in h.roles&&"Fighter" in e.roles||"Support" in e.roles&&"Fighter" in h.roles)add(1.0,"suporte + luta prolongada")
  }else{
    if(has(h,control)&&has(e,setOf("Chase","Charge")))add(2.0,"controle contra mobilidade (hipótese)")
    if(has(h,setOf("Burst"))&&"Marksman" in e.roles)add(1.5,"explosão contra atirador (hipótese)")
    if(has(e,setOf("Burst"))&&"Marksman" in h.roles)add(-1.5,"risco de explosão adversária")
    if(has(h,setOf("Poke"))&&e.attack=="Melee")add(1.0,"alcance contra corpo a corpo")
    if(has(e,setOf("Poke"))&&h.attack=="Melee")add(-1.0,"risco de alcance")
    DraftRules.reasons(h.name,emptyList(),listOf(e.name)).forEach{add(3.0,it)}
    DraftRules.reasons(e.name,emptyList(),listOf(h.name)).forEach{add(-3.0,"risco: "+it)}
    val hs=db.skills[h.name].orEmpty().flatMap{it.tags}.toSet()
    val es=db.skills[e.name].orEmpty().flatMap{it.tags}.toSet()
    if("true damage" in hs&&"Tank" in e.roles)add(1.5,"dano verdadeiro contra resistência")
    if("true damage" in es&&"Tank" in h.roles)add(-1.5,"risco de dano verdadeiro")
    if("stun" in hs&&("dash" in es||"blink" in es))add(1.0,"controle contra deslocamento")
    if("stun" in es&&("dash" in hs||"blink" in hs))add(-1.0,"risco de controle")
  }
  val interaction=Tactics132.interaction(db,h.name,e.name,ally)
  score+=interaction.score;reasons.addAll(interaction.reasons)
  if(reasons.isEmpty())reasons.add("sem evidência específica")
  return Matchup(measured,score.coerceIn(-5.0,5.0),reasons)
 }
 fun draft(lane:String,alliesInput:String,enemiesInput:String,favoritesInput:String,bansInput:String,rank:String="all"):List<HeroCatalog.Pick>{
  val db=GameData13.current?:return HeroCatalog.suggest(lane,alliesInput,enemiesInput,favoritesInput,bansInput)
  fun parse(s:String)=s.split(",",";","\n").mapNotNull{db.hero(it)?.name}.distinct()
  val a=parse(alliesInput).take(4);val e=parse(enemiesInput).take(5);val f=parse(favoritesInput);val bans=parse(bansInput)
  val excluded=(a+e+bans).toSet();val wanted=laneMap[lane]
  data class Candidate(val h:String,val score:Double,val why:String)
  return db.heroes.values.filter{it.name !in excluded&&(wanted==null||wanted in it.lanes)}.map{h->
    val es=e.map{it to matchup(db,h.name,it,rank=rank)}
    val asy=a.map{it to matchup(db,h.name,it,true,rank)}
    // Measured gap is a community observation, not a probability of winning the draft.
    val team=db.heroes.values.filter{it.name in a}
    val balance=(if(team.isNotEmpty()&&team.none{"Tank" in it.roles}&&"Tank" in h.roles)3.0 else 0.0)+
      (if(team.isNotEmpty()&&team.none{it.damage=="Magic"}&&h.damage=="Magic")2.0 else 0.0)+
      (if(team.isNotEmpty()&&team.none{it.damage=="Physical"}&&h.damage=="Physical")2.0 else 0.0)
    val teamFit=Tactics132.team(db,a+h.name)
    val score=balance+teamFit.score+es.sumOf{(_,m)->m.measured?.coerceIn(-12.0,12.0)?:m.estimate*.7}+asy.sumOf{(_,m)->m.measured?.coerceIn(-10.0,10.0)?:m.estimate*.7}+(if(h.name in f)4.0 else 0.0)
    val best=es.sortedByDescending{it.second.measured?:it.second.estimate}.firstOrNull()
    val worst=es.minByOrNull{it.second.measured?:it.second.estimate}
    val why=buildList{
     add("Função "+lane+"; ranque "+rank+"; dados "+db.date)
     if(balance>0)add("complementa a composição")
     addAll(teamFit.reasons)
     add("Confrontos com dado comunitário: "+es.count{it.second.measured!=null}+"/"+es.size)
     add("Sinergias com dado comunitário: "+asy.count{it.second.measured!=null}+"/"+asy.size)
     best?.let{(n,m)->add(n+": "+(m.measured?.let{"diferença observada "+it+" p.p."}?:m.reasons.joinToString(", ")))}
     worst?.takeIf{it!=best}?.let{(n,m)->add("Atenção a "+n+": "+(m.measured?.let{it.toString()+" p.p."}?:m.reasons.joinToString(", ")))}
     if(h.name in f)add("favorito")
    }.joinToString(" • ")
    Candidate(h.name,score,why)
  }.sortedWith(compareByDescending<Candidate>{it.score}.thenBy{it.h}).take(3).map{HeroCatalog.Pick(it.h,it.why)}
 }
 fun eligible(db:GameData13.Snapshot,i:GameData13.Item):Boolean{
  // Legacy wiki entries exist. Shop-reference intersection is conservative; new shield is an alias.
  return i.name !in retired&&(i.name in setOf("Valkyrie's Shield","Twilight Armor")||ItemReference.byName[i.name]?.tier==3)
 }
 fun buy(db:GameData13.Snapshot,target:String,owned:List<String>,budget:Int?,inventoryKnown:Boolean,explicitPrice:Int?=null):Buy{
  val name=db.canonicalItem(target)?:return Buy(target,null,null,"Equipamento desconhecido.")
  val item=db.items.getValue(name)
  val price=item.price?.takeIf{it>0}
  if(!inventoryKnown||price==null)return Buy(name,null,null,"Preço integral de referência: "+(price?.toString()?:"?")+" • inventário/preço restante não confirmado.")
  val quote=Recipe131.quote(db,name,owned,budget)?:return Buy(name,null,null,"Receita ou inventário inconsistente; confirme na loja.")
  val remaining=explicitPrice?.takeIf{it>=0}?:quote.cost
  val free=budget?.takeIf{it>=0}
  val fits=owned.size<6||quote.consumed>0
  val component=quote.component.takeIf{free!=null&&free<remaining}
  val detail="Custo restante "+(if(explicitPrice!=null)"informado" else "estimado pela receita comunitária")+": "+remaining+
    " ouro"+(if(!fits)" • sem espaço; libere um slot" else if(free==null)" • saldo desconhecido" else if(free>=remaining)" • cabe no saldo informado" else " • faltam "+(remaining-free))+
    (component?.let{" • componente candidato: "+it}?:"")+"; confirme no jogo."
  return Buy(name,remaining,component,detail)
 }

 fun waiting(reason:String)=StrategicEngine.Result(null,reason,emptyList(),emptyList(),"","SME",null,0)
 data class Search(val width:Int=5,val fanout:Int=6,val pool:Set<String>?=null)
 fun recommend(input:StrategicEngine.State, memory:SituationCache?=null, incumbent:String?=null,search:Search=Search()):StrategicEngine.Result {
  fun ordered(players:List<StrategicEngine.Player>)=players.map{it.copy(items=it.items.sorted())}.sortedBy{it.toString()}
  val s=input.copy(enemies=ordered(input.enemies),allies=ordered(input.allies),owned=input.owned.sorted())
  val db=GameData13.current?:return waiting("Catálogo indisponível")
  val h=db.hero(s.hero)?:return waiting("Confirme seu herói no placar")

  if(s.budget!=null && s.budget<0 || s.ownLevel!=null && s.ownLevel !in 1..15 ||
     s.enemies.size>5 || s.allies.size>4)return waiting("Confira o nível, saldo e equipes")
  val owned=s.owned.mapNotNull(db::canonicalItem)
  val full=owned.filter{db.items[it]?.let{v->eligible(db,v)}==true}
  val unknown=s.owned.size!=owned.size||s.owned.size>6
  if(unknown)return waiting("Confira os equipamentos reconhecidos e os seis slots")
  val foes=s.enemies.mapNotNull{p->db.hero(p.hero)?.let{it to p}}.distinctBy{it.first.name}.take(5)

  val allBuilds=db.builds[h.name].orEmpty()
  val lane=laneMap[s.lane]?:s.lane
  val ranked=allBuilds.filter{it.rank==s.rank&& (lane==null||it.lane==lane)}
  val sameLane=allBuilds.filter{it.rank=="all"&&(lane==null||it.lane==lane)}
  val builds=ranked.ifEmpty{sameLane}.ifEmpty{allBuilds.filter{it.rank=="all"}}
  val seeds=(builds.filter{it.type=="played"}.sortedByDescending{it.frequency}.take(6)+
    builds.filter{it.type in setOf("guide","curated")}.take(4)).ifEmpty{builds.take(8)}
  val collectiveStart=System.nanoTime()
  val team=StrategicMemory.analyze(db,s)
  memory?.teamUs=(System.nanoTime()-collectiveStart)/1000
  val rows=db.knowledge.rows.getValue(h.name)
  val eligibleItems=db.items.values.filter { i ->
    (search.pool==null || i.name in search.pool) && eligible(db,i) && i.price!=null && (seeds.any{i.name in it.items} ||
      !(h.damage=="Magic" && i.category=="Attack" && "Physical Attack" in i.bonus && "Adaptive" !in i.bonus ||
        h.damage=="Physical" && "Support" !in h.roles && i.category=="Magic" && "Magic Power" in i.bonus))
  }
  val key=memory?.key(db,s)
  val loaded=if(memory!=null && key!=null) memory.read(key)?.takeIf { grades ->
    grades.map{it.name}.sorted()==eligibleItems.map{it.name}.sorted()
  } else null
  val simulationStart=System.nanoTime()
  val references=eligibleItems.associate { i ->
    val reference=seeds.maxOfOrNull { b ->
      val pos=b.items.indexOf(i.name)
      if(pos<0)0.0 else (1-.12*pos)*(if(b.type=="played")1.0 else .85)
    } ?: 0.0
    i.name to reference
  }
  val candidates=loaded ?: eligibleItems.map { i ->
    val reference=references.getValue(i.name)
    val gain=Combat132.marginal(db,h.name,owned,i.name,s.ownLevel,s.enemies,team)
    val quote=if(s.inventoryKnown&&!unknown)Recipe131.quote(db,i.name,owned,s.budget)else null
    StrategicMemory.grade(team,h,i,rows.getValue(i.name),s,reference,gain,quote)
  }.sortedWith(compareByDescending<StrategicMemory.Grade>{it.score}.thenBy{it.name}).also{
    if(memory!=null && key!=null)memory.write(key,it)
  }
  memory?.simulationUs=(System.nanoTime()-simulationStart)/1000
  fun valid(n:String,inv:List<String>):Boolean{
   if(n in inv)return false
   val i=db.items[n]?:return false
   if(i.category=="Movement"&&inv.any{db.items[it]?.category=="Movement"})return false
   if(n in antiHeal&&inv.any{it in antiHeal})return false
   if(n in penetration&&inv.any{it in penetration})return false
   if(n=="Golden Staff"&&inv.any{it in crit}||n in crit&&"Golden Staff" in inv)return false
   return true
  }
  val threatText=team.summary.ifBlank{"Sem ameaça confirmada"}+" • "+foes.size+"/5 inimigos"
  if(full.size>=6||s.owned.size>=6&&unknown){
   val scores=candidates.associateBy{it.name}
   val replacements=if(s.inventoryKnown&&!unknown&&full.size==6)full.flatMap{old->
    candidates.filter{it.name!=old&&valid(it.name,full-old)&&(db.items[old]?.category!="Movement"||db.items[it.name]?.category=="Movement")}.map{Triple(old,it,it.score-(scores[old]?.score?:10.0)+Combat132.marginal(db,h.name,full-old,it.name,s.ownLevel,s.enemies)-Combat132.marginal(db,h.name,full-old,old,s.ownLevel,s.enemies))}
   }.filter{it.third>=22}.maxByOrNull{it.third}else null
   val detail=replacements?.let{"Avaliar troca: "+it.first+" → "+it.second.name+"; "+it.second.reason+"; custo de revenda não confirmado."}?:"Inventário cheio/incerto: não indicar venda sem evidência."
   return StrategicEngine.Result(null,detail,emptyList(),full.take(6),threatText,"Banco comunitário "+db.date,detail,0)
  }
  val firstQuotes = mutableMapOf<String, Recipe131.Quote?>()
  fun canStart(name: String): Boolean {
   if (unknown) return false
   if (owned.size < 6) return Recipe131.quote(db,name,owned,null)!=null
   return !unknown && firstQuotes.getOrPut(name) { Recipe131.quote(db,name,owned,null) }?.consumed?.let { it > 0 } == true
  }
  data class Path(val items:List<String>,val stock:List<String>,val score:Double)
  var beam=listOf(Path(emptyList(),owned,0.0))
  var evaluated=0
  val memo=memory?.projections(db,s)?:mutableMapOf<Pair<List<String>,String>,Double>()
  for(depth in 0 until (6-full.size).coerceAtLeast(0)){
   val next=beam.flatMap { path ->
    val stock=path.stock
    val choices=candidates.asSequence().filter{valid(it.name,stock)}
    // Keep reference leaders, but reopen other routes after every projected purchase.
    val shortlist=if(depth==0)choices.toList() else {
     val pool=choices.toList()
     val bridges=pool.filter { c ->
      "Marksman" in h.roles && c.name in StrategicMemory.onHit && stock.any{it in StrategicMemory.onHit} ||
      db.items.getValue(c.name).recipe.any { it in stock } ||
      c.name=="Holy Crystal" && stock.count { db.items[it]?.category=="Magic" }>=2 ||
      c.name=="Berserker's Fury" && stock.any{it in crit}
     }
     (pool.take(search.fanout)+bridges.take(3)).distinctBy{it.name}
    }
    shortlist.mapNotNull { c ->
     val q=Recipe131.quote(db,c.name,stock,null)?:return@mapNotNull null
     if(stock.size==6 && q.consumed==0)return@mapNotNull null
     evaluated++
     val value=if(depth==0)c.score else memo.getOrPut(stock to c.name){
      val state=s.copy(owned=stock,budget=null,prices=emptyMap())
      val gain=Combat132.marginal(db,h.name,stock,c.name,s.ownLevel,s.enemies,team)
      StrategicMemory.grade(team,h,db.items.getValue(c.name),rows.getValue(c.name),state,
       references.getValue(c.name),gain,q).score
     }
     val after=(stock.filterIndexed{idx,_->idx !in q.consumedIndices}+c.name).sorted()
     val continuity=if(depth==0 && !team.urgent && incumbent==c.name)2.0 else 0.0
     Path(path.items+c.name,after,path.score+(value+continuity)/(1+depth*.85))
    }
   }
   if(next.isEmpty())break
   val sorted=next.sortedWith(compareByDescending<Path>{it.score}.thenBy{it.items.joinToString("|")})
     .distinctBy{it.stock to it.items.first()}
   val width=if(candidates.size<=6 && search.width==5)12 else search.width
   beam=sorted.take(width)
  }
  val comparisonTargets=s.enemies.filter{it.level!=null}.take(5)
  val evaluatedBuilds=if(comparisonTargets.isNotEmpty()&&s.ownLevel!=null&&beam.first().items.isNotEmpty())
      BuildCompare14.rank(db,h.name,s.ownLevel,beam.map{it.stock},comparisonTargets).associateBy{it.items}
      else emptyMap()
  fun pathScore(p:Path)=p.score+(evaluatedBuilds[p.stock]?.score?.coerceIn(-10.0,20.0)?:0.0)
  val orderedPaths=beam.sortedWith(compareByDescending<Path>{pathScore(it)}.thenBy{it.items.joinToString("|")})
  val path=orderedPaths.first().items
  val runner=orderedPaths.firstOrNull { it.items.firstOrNull()!=path.firstOrNull() }
  val pathMargin=runner?.let{((pathScore(orderedPaths.first())-pathScore(it))*100).toInt()}
  val next=path.firstOrNull();val choice=candidates.firstOrNull{it.name==next}
  val decision=next?.let{buy(db,it,owned,s.budget,s.inventoryKnown&&!unknown,s.prices.entries.firstOrNull{e->db.canonicalItem(e.key)==it}?.value)}
  val purchase=decision?.detail
     ?:if(s.owned.size>=6)"Sem compra segura: inventário cheio; confirme componentes ou libere espaço." else null
  val reason=(choice?.reason?: "Sem compra válida").trimEnd('.')+
   (if(!s.inventoryKnown||unknown)". Inventário parcial: sugestão provisória" else "")+". Dados comunitários "+db.date+"; não certificados pelo patch."
  val alternatives = candidates.filter { valid(it.name, full) && it.name != next }.partition { canStart(it.name) }
  val alternative=orderedPaths.asSequence().drop(1).filter {
    pathScore(orderedPaths.first())-pathScore(it)<=1.8
  }.mapNotNull{it.items.firstOrNull()}.firstOrNull { other ->
    decision?.component==null && choice!=null && s.inventoryKnown && team.risks.size>=2 &&
    other!=next && db.items[other]?.category!=db.items[next]?.category &&
    alternatives.first.any{it.name==other && abs(it.score-choice.score)<=3 && it.reason!=choice.reason} &&
    s.budget?.let{cash->Recipe131.quote(db,other,owned,cash)?.cost?.let{it<=cash}==true}==true
  }
  val explanation = if (choice == null) null else StrategicEngine.Recommendation(
      item = choice.name, reasons = listOf(choice.reason), enemyEvidence = foes.map { it.first.name },
      remainingCost = decision?.remaining, buyableNow = decision?.remaining?.let { cost ->
          s.budget?.let { it >= cost && canStart(choice.name) }
      }, componentNow = decision?.component, alternative=alternative, inventoryConfirmed = s.inventoryKnown && !unknown)
  return StrategicEngine.Result(next,reason,alternatives.first.take(3).map{it.name},(full+path).take(6),threatText,
    if(seeds.isEmpty())"Perfil factual + regras, sem build observada" else "Perfil factual + "+seeds.size+" builds de referência; "+seeds.first().rank+"/"+seeds.first().lane,purchase,evaluated,
    explanation, alternatives.second.take(3).map { it.name },
    trace=choice?.let { it.trace+" #"+(it.score*100).toInt()+
      " • rota "+(pathScore(orderedPaths.first())*100).toInt()+" • margem rota "+(pathMargin?:"n/d")+" • margem local "+((it.score-(alternatives.first.firstOrNull()?.score?:0.0))*100).toInt()+
      if(incumbent==it.name&&!team.urgent)" • continuidade" else "" }.orEmpty(), urgent=team.urgent)
 }
}
