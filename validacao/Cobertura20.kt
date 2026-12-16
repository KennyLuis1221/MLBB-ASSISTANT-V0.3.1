import com.mlbb.assistant.*
import java.io.File
import java.util.zip.GZIPInputStream
import java.nio.file.Files

fun main(args:Array<String>) {
 val db=File(args[0]).inputStream().use(GameData13::install)
 val k=db.knowledge
 println("Habilidades por tipo de evidência (sobreposição permitida)")
 val skills=k.skills.values.flatten()
 println("total=${skills.size} intervalo=${skills.count{it.interval!=null}} impactos=${skills.count{it.impacts!=null}} escudo_base=${skills.count{it.shieldBase!=null}}")
 println("efeitos_por_item=${k.effects.count{it.value.isNotEmpty()}}/${k.effects.size}")
 k.effects.filterValues{it.isNotEmpty()}.forEach{println("${it.key}\t${it.value}")}
 println("pares_counter="+db.counters.keys.map{it.first to it.second}.distinct().size)
 println("pares_sinergia="+db.synergy.keys.map{it.first to it.second}.distinct().size)
 val missing=db.combos.values.flatten().flatMap{c->c.steps.filter{it!="@BASIC" && it !in db.skills.getValue(c.hero).map{it.name}}.map{c.hero to it}}
 println("passos_sem_habilidade="+missing.size)
 missing.groupingBy{it}.eachCount().forEach{println("${it.key}\t${it.value}")}
 val dir=Files.createTempDirectory("mlbb20").toFile()
 try {
  val mem=SituationCache(dir)
  var alt=0
  for(h in db.heroes.keys.sorted()){
   val s=StrategicEngine.State(h,ownGold=5000,ownLevel=10,minute=9,inventoryKnown=true,budget=4000,
    enemies=listOf("Gord","Clint","Atlas","Estes","Karrie").map{StrategicEngine.Player(it,totalGold=6300,level=11)})
   val rec=Strategy13.recommend(s,mem).recommendation?:continue
   if(rec.alternative!=null){
    alt++
    check(rec.alternative!=rec.item && rec.componentNow==null && rec.alternative !in s.owned)
    println("alternativa\t$h\t${rec.item}\t${rec.alternative}")
   }
  }
  val files=dir.listFiles()!!.toList()
  println("alternativas=$alt arquivos=${files.size} gzip=${files.sumOf{it.length()}} original=${files.sumOf{GZIPInputStream(it.inputStream()).use{it.readBytes().size}}}")
 }finally{dir.deleteRecursively()}
}
