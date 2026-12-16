import com.mlbb.assistant.*
import java.io.File

// Same source compiled against both snapshots. Targets are engineering criteria, not field labels.
fun main(args:Array<String>){
 val db=File(args[0]).inputStream().use(GameData13::install)
 fun p(h:String,g:Int=5400,vararg items:String)=StrategicEngine.Player(h,items.toList(),g,level=if(g>9000)14 else 9)
 fun trial(hero:String,goal:String,vararg players:StrategicEngine.Player){
  val s=StrategicEngine.State(hero,enemies=players.toList(),ownLevel=9,ownGold=5300,minute=10,inventoryKnown=true)
  val fixed=db.builds[hero].orEmpty().filter{it.type=="played" && it.rank=="all"}.maxByOrNull{it.frequency}?.items?.firstOrNull()
  val votes=players.flatMap{f->
   val h=db.heroes.getValue(f.hero)
   buildList{
    if("Marksman" in h.roles)add("Blade Armor")
    if("Burst" in h.traits && h.damage=="Magic")add("Valkyrie's Shield")
    if("Regen" in h.traits)add("Sea Halberd")
    if(f.items.any{"Physical Defense" in db.items.getValue(it).bonus})add("Malefic Roar")
   }
  }
  val count=votes.groupingBy{it}.eachCount().toSortedMap().maxByOrNull{it.value}?.key
  val result=Strategy13.recommend(s)
  val names=listOf(fixed,count,result.next)
  val points=names.map{if(it==goal || db.items[it]?.category==goal)1 else 0}
  println(listOf(hero,players.joinToString("|"){it.hero},goal,names.joinToString("|"),points.joinToString("|")).joinToString("\t"))
 }
 trial("Claude","Radiant Armor",p("Odette",12000),p("Baxia"))
 trial("Karrie","Valkyrie's Shield",p("Aurora",12200),p("Hanabi",3500))
 trial("Irithel","Attack",p("Xavier",2500),p("Zhask",2900))
 trial("Hanabi","Malefic Roar",p("Hylos",9300,"Blade Armor","Antique Cuirass"))
 trial("Claude","Sea Halberd",p("Uranus",10100),p("Harith",7300))
 trial("Irithel","Blade Armor",p("Claude",11800),p("Lolita"))
 trial("Natan","Divine Glaive",p("Hylos",10000,"Radiant Armor","Valkyrie's Shield"))
 trial("Xavier","Magic",p("Irithel",2700),p("Lolita",2600))
 trial("Pharsa","Glowing Wand",p("Uranus",11100),p("Lolita"))
 trial("Cecilion","Valkyrie's Shield",p("Vexana",12000),p("Hanabi",4000))
}
