import com.mlbb.assistant.*
import java.io.File

// Width 720 keeps every feasible permutation of six distinct choices at every depth.
fun main(args:Array<String>){
 val db=File(args[0]).inputStream().use(GameData13::install)
 val roster=db.heroes.keys.sorted()
 var equal=0
 var same=0
 var count=0
 println("heroi\tfeixe\texata\tmesmo_plano\tavaliacoes_feixe\tavaliacoes_exata")
 for(i in roster.indices step 5){
  val h=roster[i]
  val magic=db.heroes.getValue(h).damage=="Magic"
  val pool=if(magic)setOf("Arcane Boots","Divine Glaive","Glowing Wand","Genius Wand","Holy Crystal","Radiant Armor")
     else setOf("Swift Boots","Sea Halberd","Blade Armor","Malefic Roar","Demon Hunter Sword","Golden Staff")
  val s=StrategicEngine.State(h,ownGold=5000,ownLevel=9,minute=8,inventoryKnown=true,
   enemies=(1..5).map{StrategicEngine.Player(roster[(i+it)%roster.size],totalGold=2000+it*1300,level=6+it)})
  val beam=Strategy13.recommend(s,search=Strategy13.Search(pool=pool))
  val all=Strategy13.recommend(s,search=Strategy13.Search(720,6,pool))
  check(all.next!=null && beam.next!=null)
  count++
  if(beam.next==all.next)equal++
  if(beam.plan==all.plan)same++
  println(listOf(h,beam.next,all.next,beam.plan==all.plan,beam.evaluated,all.evaluated).joinToString("\t"))
 }
 System.err.println("herois=$count mesma_compra=$equal mesmo_plano=$same")
}
