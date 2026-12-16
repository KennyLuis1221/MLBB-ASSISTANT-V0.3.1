import java.nio.file.Files
import com.mlbb.assistant.*
fun main(args:Array<String>){
 val start=System.nanoTime()
 val db=load21(args[0])
 val roster=db.heroes.keys.sorted()
 val tmp=Files.createTempDirectory("timing").toFile()
 try {
  System.err.println("leitura_base_us="+(System.nanoTime()-start)/1000)
  println("heroi\tcache\tequipe_us\tleitura_cache_us\tcandidatos_us\ttotal_us")
  for((i,name) in roster.withIndex()){
   val enemies=(1..5).map{StrategicEngine.Player(roster[(i+it)%roster.size],level=7+it,totalGold=3000+it*500)}
   val state=StrategicEngine.State(name,enemies=enemies,minute=9,ownGold=4400,ownLevel=9,inventoryKnown=true,budget=500)
   for(hit in listOf(false,true)){
    val mem=SituationCache(tmp)
    val t=System.nanoTime()
    val result=Strategy13.recommend(state,mem)
    val us=(System.nanoTime()-t)/1000
    check(result.next!=null&&mem.hit==hit)
    println(listOf(name,hit,mem.teamUs,mem.lookupUs,mem.simulationUs,us).joinToString("\t"))
   }
  }
 }finally{tmp.deleteRecursively()}
}
