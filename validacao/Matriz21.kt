import com.mlbb.assistant.*
import com.mlbb.assistant.StrategicEngine.Player
import com.mlbb.assistant.Collective20.Effect
import java.nio.file.Files
fun main(args:Array<String>){
 val db=load21(args[0])
 val dir=Files.createTempDirectory("bm21").toFile()
 val cache=SituationCache(dir)
 val base=StrategicEngine.State("Claude",enemies=listOf(Player("Miya",level=10,totalGold=7000)),ownLevel=9,minute=9,ownGold=5500,budget=4000,inventoryKnown=true)
 fun group(vararg names:String)=base.copy(enemies=names.map{Player(it,level=10,totalGold=7000)})
 var i=0
 fun test(name:String,s:StrategicEngine.State=base,condition:(StrategicEngine.Result,StrategicMemory.Team)->Boolean){
  val result=Strategy13.recommend(s,cache)
  val team=StrategicMemory.analyze(db,s)
  val ok=condition(result,team)
  println(listOf(++i,name,s.hero,s.enemies.joinToString("|"){it.hero},result.next?:"-",result.recommendation?.componentNow?:"-",ok).joinToString("\t"))
 }
 fun tags(name:String,s:StrategicEngine.State,vararg keys:String)=test(name,s){r,t->r.next!=null && keys.all{t.profile.has(it)>0}}
 try {
  println("id\tcriterio\theroi\tinimigos\tobjetivo\tcomponente\tpassou")
  test("escudo isolado",group("Chang'e")){_,t->t.profile.has("escudos")>0&&t.profile.has("sustentação")==0.0}
  test("cura isolada",group("Estes")){_,t->t.profile.has("escudos")==0.0&&t.profile.has("sustentação")>0}
  tags("cura e escudo",group("Estes","Chang'e"),"escudos","sustentação")
  tags("explosão mágica",group("Eudora"),"magia","explosão")
  tags("magia contínua",group("Gord"),"magia","contínuo")
  tags("explosão física",group("Saber"),"físico","explosão")
  tags("físico contínuo",base,"físico","contínuo")
  tags("básicos",group("Layla"),"ataques básicos")
  tags("verdadeiro",group("Karrie"),"dano verdadeiro")
  test("controle em dupla",group("Tigreal","Atlas")){_,t->t.risks.count{"controle" in it.tags}==2}
  test("proteção aliada",base.copy(allies=listOf(Player("Angela"),Player("Estes")))){_,t->t.support.has("proteção")>0}
  test("iniciação e explosão",group("Tigreal","Atlas","Eudora")){_,t->t.profile.engage>0}
  val pair=group("Miya","Layla")
  test("mesma economia",pair){r,t->t.risks.size==2&&Strategy13.recommend(pair.copy(enemies=pair.enemies.reversed())).next==r.next}
  val urgent=base.copy(enemies=listOf(Player("Eudora",totalGold=15000,level=15),Player("Miya",totalGold=2400,level=6)))
  test("dominante",urgent){_,t->t.first?.hero=="Eudora"}
  test("assistências de suporte",group("Estes").copy(enemies=listOf(Player("Estes",level=10,totalGold=7000,assists=12)))){_,t->t.first!!.power>StrategicMemory.analyze(db,group("Estes")).first!!.power}
  tags("híbrido",group("Gord","Layla"),"magia","físico")
  val weak=base.copy(enemies=listOf(Player("Miya",level=3,totalGold=1600)))
  test("counter dispensável",weak){r,_->r.next!="Blade Armor"}
  test("ofensiva",weak.copy(hero="Hanzo")){r,_->db.items[r.next]?.category=="Attack"}
  test("defesa antecipada",urgent.copy(hero="Layla")){r,_->db.items[r.next]?.category=="Defense"}
  test("trinca de contato",base.copy(owned=listOf("Golden Staff","Corrosion Scythe"))){r,_->r.plan.containsAll(StrategicMemory.onHit)}
  test("efeito condicional"){_,_->val w=Knowledge21.Window(200.0,0.0,0.0,null,true,true,5.0); Knowledge21.proc(Effect.AMBUSH,w)==240.0&&Knowledge21.proc(Effect.AMBUSH,w.copy(ready=false))==null}
  test("conflito crítico"){_,_->!BuildCompare14.legal(db,listOf("Golden Staff","Berserker's Fury"))}
  test("botas duplas"){_,_->!BuildCompare14.legal(db,listOf("Swift Boots","Tough Boots"))}
  test("sem saldo",base.copy(budget=0)){r,_->r.recommendation?.buyableNow!=true&&r.recommendation?.componentNow==null}
  test("seis finais",base.copy(owned=listOf("Swift Boots","Golden Staff","Corrosion Scythe","Demon Hunter Sword","Malefic Roar","Immortality"))){r,_->r.next==null}
  val key=cache.key(db,base)
  test("armadura inimiga",base.copy(enemies=listOf(base.enemies[0].copy(items=listOf("Blade Armor"))))){_,t->cache.signature!=key&&t.profile.has("armadura")>0}
  val n=requireNotNull(Strategy13.recommend(base).next)
  test("compra própria",base.copy(owned=listOf(n))){r,_->r.next!=n&&cache.signature!=key}
  test("componente",base.copy(budget=500)){r,_->r.recommendation?.componentNow!=null}
  test("fase tardia",base.copy(minute=19)){r,_->r.next!=null&&cache.signature!=key}
  test("parcial",base.copy(inventoryKnown=false,budget=null)){r,_->r.recommendation?.buyableNow!=true}
  test("contradição",base.copy(budget=-1)){r,_->r.next==null}
  test("revisão dos dados"){_,_->cache.key(db.copy(date="2000-01-01"),base)!=key}
  test("reabertura"){r,_->val other=SituationCache(dir);Strategy13.recommend(base,other)==r&&other.hit}
  test("estabilidade"){r,_->(1..4).all{Strategy13.recommend(base)==r}}
  test("até dois itens"){r,_->r.recommendation?.let{listOfNotNull(it.item,it.componentNow,it.alternative).size<=2}==true}
  check(i==35)
 }finally{dir.deleteRecursively()}
}
