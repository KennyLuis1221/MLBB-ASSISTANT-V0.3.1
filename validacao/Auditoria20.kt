import com.mlbb.assistant.*
import java.io.File

fun main(args:Array<String>){
 val db=File(args[0]).inputStream().use(GameData13::install)
 val base=StrategicEngine.State("Layla",ownGold=5000,ownLevel=9,minute=9,inventoryKnown=true)
 fun p(name:String,g:Int=5000)=StrategicEngine.Player(name,totalGold=g,level=9)
 val burst=p("Eudora",12000)
 val control=p("Tigreal")
 val heal=p("Estes")
 fun run(label:String,item:String,foes:List<StrategicEngine.Player>,a:List<StrategicEngine.Player> = emptyList()){
  val s=base.copy(enemies=foes,allies=a)
  val team=StrategicMemory.analyze(db,s)
  val r=Strategy13.recommend(s)
  val grade=StrategicMemory.grade(team,db.heroes.getValue("Layla"),db.items.getValue(item),
    db.knowledge.rows.getValue("Layla").getValue(item),s,0.0,0.0,null)
  println(listOf(label,item,grade.score,r.next,r.reason).joinToString("\t"))
 }
 run("dominante","Valkyrie's Shield",listOf(burst,p("Miya",2000)))
 for(f in listOf(p("Layla"),p("Chang'e"),p("Gord"),heal,p("Esmeralda"))){
  for(i in listOf("Sea Halberd","Radiant Armor"))run(f.hero,i,listOf(f))
 }
 for(i in listOf("Valkyrie's Shield","Tough Boots")){
  run("isolado",i,listOf(burst,p("Layla")))
  run("controle",i,listOf(burst,control))
 }
 run("segunda","Valkyrie's Shield",listOf(burst,p("Miya",12100)))
 run("cobertura","Sea Halberd",listOf(heal),listOf(p("Nana").copy(items=listOf("Glowing Wand"))))
}
