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
 if(args.getOrNull(1)=="final"){
  trial("Beatrix","Valkyrie's Shield",p("Kadita",12000),p("Alpha",3900))
  trial("Lesley","Attack",p("Cyclops",2400),p("Lylia",2700))
  trial("Wanwan","Malefic Roar",p("Barats",8100,"Antique Cuirass","Blade Armor"),p("Alpha",4500))
  trial("Kagura","Divine Glaive",p("Carmilla",9500,"Valkyrie's Shield","Radiant Armor"))
  trial("Brody","Sea Halberd",p("Cici",9000),p("Ruby",8500))
  trial("Cyclops","Glowing Wand",p("Belerick",10100),p("Cici",6200))
  trial("Melissa","Blade Armor",p("Beatrix",11900),p("Barats",4400))
  trial("Lylia","Magic",p("Alpha",2600),p("Carmilla",3200))
  trial("Hanzo","Attack",p("Gatotkaca",3200),p("Kimmy",2300))
  trial("Kagura","Valkyrie's Shield",p("Harley",12900),p("Novaria",9600))
  trial("Wanwan","Antique Cuirass",p("Fanny",12200),p("Carmilla",3500))
  trial("Aamon","Magic",p("Lesley",2200),p("Melissa",3250))
  return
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
