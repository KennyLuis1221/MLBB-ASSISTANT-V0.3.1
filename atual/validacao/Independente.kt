import com.mlbb.assistant.*
import java.io.File

// Same source compiled against both snapshots. Targets are engineering criteria, not field labels.
fun main(args:Array<String>){
 val db=load21(args[0])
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
 if(args.getOrNull(1)=="campo"){
  trial("Ixia","Valkyrie's Shield",p("Gusion",12300),p("Hilda",4200))
  trial("Hanabi","Radiant Armor",p("Gord",12600),p("Angela",3200))
  trial("Bruno","Blade Armor",p("Layla",11000),p("Clint",5900))
  trial("Moskov","Malefic Roar",p("Grock",11500,"Blade Armor","Antique Cuirass"),p("Angela",3600))
  trial("Lunox","Divine Glaive",p("Baxia",9800,"Radiant Armor","Oracle"),p("Miya",3200))
  trial("Valir","Glowing Wand",p("Ruby",9500),p("Estes",8300),p("Esmeralda",8500))
  trial("Popol and Kupa","Sea Halberd",p("Yu Zhong",8400),p("Estes",7200))
  trial("Hayabusa","Attack",p("Odette",2700),p("Franco",2400))
  trial("Helcurt","Attack",p("Ruby",2350),p("Franco",2700))
  trial("Harley","Magic",p("Hylos",2400),p("Aulus",2500))
  trial("Lancelot","Malefic Roar",p("Johnson",11600,"Blade Armor","Antique Cuirass"),p("Miya",3100))
  trial("Miya","Antique Cuirass",p("Hayabusa",11700),p("Hilda",4100))
  trial("Balmond","Dominance Ice",p("Alucard",8800),p("Floryn",7800),p("Ruby",9000))
  trial("Atlas","Dominance Ice",p("Estes",7800),p("Uranus",9200),p("Miya",9200))
  trial("Belerick","Blade Armor",p("Moskov",11700),p("Hanabi",9800))
  trial("Lolita","Valkyrie's Shield",p("Kadita",10900),p("Tigreal",7900),p("Atlas",6200))
  trial("Minotaur","Radiant Armor",p("Odette",11800),p("Franco",4700))
  trial("Rafaela","Glowing Wand",p("Estes",9000),p("Uranus",10200))
  trial("Angela","Defense",p("Fanny",12400),p("Clint",9900))
  trial("Nana","Magic",p("Alucard",2700),p("Yin",2100))
  trial("Minsitthar","Attack",p("Cyclops",2600),p("Guinevere",2200))
  trial("Brody","Valkyrie's Shield",p("Aurora",11500),p("Tigreal",6800),p("Harley",6700))
  trial("Clint","Radiant Armor",p("Chang'e",11550),p("Rafaela",4800))
  trial("Hanzo","Sea Halberd",p("Ruby",8900),p("Estes",8700),p("Uranus",9100))
  return
 }
 if(args.getOrNull(1)=="v21"){
  trial("Hanzo","Attack",p("Miya",2500),p("Gord",2800),p("Atlas",3200))
  trial("Claude","Malefic Roar",p("Tigreal",11500,"Antique Cuirass","Blade Armor"),p("Miya",3000))
  trial("Natan","Divine Glaive",p("Belerick",10300,"Radiant Armor","Valkyrie's Shield"),p("Chou",4200))
  trial("Kimmy","Magic",p("Gord",2600),p("Beatrix",2100))
  trial("Karrie","Sea Halberd",p("Ruby",8800),p("Estes",7700),p("Alice",9100))
  trial("Miya","Valkyrie's Shield",p("Eudora",13000),p("Tigreal",3800))
  trial("Layla","Radiant Armor",p("Chang'e",12300),p("Estes",3300))
  trial("Harith","Glowing Wand",p("Uranus",8700),p("Angela",7800),p("Alucard",8600))
  trial("Clint","Antique Cuirass",p("Saber",13000),p("Atlas",4400))
  trial("Moskov","Blade Armor",p("Lesley",3500),p("Miya",12800))
  trial("Odette","Magic",p("Bane",2900),p("Saber",2300))
  trial("Tigreal","Dominance Ice",p("Estes",8500),p("Miya",9700),p("Ruby",9100))
  return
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
