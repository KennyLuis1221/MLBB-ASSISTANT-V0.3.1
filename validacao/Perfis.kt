import com.mlbb.assistant.*
import java.io.File
import java.nio.file.Files

/** Exports the same precomputed indexes as the app, without a second scoring model. */
fun main(args:Array<String>) {
    val db=File(args[0]).inputStream().use(GameData13::install)
    val dir=File(args[1]).apply{mkdirs()}
    File(dir,"afinidades.tsv").printWriter().use { out ->
        out.println("heroi\titem\tafinidade_inicial\tataques_basicos\torigem\telegivel_loja")
        db.knowledge.rows.forEach { (h,row) -> row.forEach { (n,aff) ->
            out.println(listOf(h,n,aff.fit,aff.basic,aff.source,Strategy13.eligible(db,db.items.getValue(n))).joinToString("\t"))
        } }
    }
    File(dir,"mecanicas.tsv").printWriter().use { out ->
        out.println("tipo\tnome\tsinais")
        db.knowledge.mechanics.forEach { (h,m) -> out.println("herói\t$h\t"+m.sorted().joinToString("|")) }
        db.knowledge.equipment.forEach { (n,e) -> out.println("item\t$n\t"+e.sorted().joinToString("|")) }
    }
    val tmp=Files.createTempDirectory("sme-bench").toFile()
    try {
        val heroes=db.heroes.keys.sorted()
        val cache=SituationCache(tmp)
        val misses=mutableListOf<Long>()
        val hits=mutableListOf<Long>()
        val paths=mutableSetOf<String>()
        File(dir,"cenarios_elenco.tsv").printWriter().use { out ->
            out.println("heroi\tobjetivo\tcomponente\tus_calculo\tus_reabertura\tutilidade")
            heroes.forEachIndexed { i,h ->
                val group=(1..5).map { j -> StrategicEngine.Player(heroes[(i+j)%heroes.size],
                    if(j==1)listOf("Blade Armor")else emptyList(),totalGold=3000+j*500,level=7+j) }
                val s=StrategicEngine.State(h,enemies=group,ownGold=4400,ownLevel=9,minute=9,inventoryKnown=true,budget=500)
                fun run(c:SituationCache, times:MutableList<Long>):StrategicEngine.Result {
                    val start=System.nanoTime()
                    val r=Strategy13.recommend(s,c)
                    times.add((System.nanoTime()-start)/1000)
                    return r
                }
                val fresh=run(cache,misses)
                check(!cache.hit)
                val reopened=SituationCache(tmp)
                check(fresh==run(reopened,hits) && reopened.hit)
                val name=checkNotNull(fresh.next)
                paths.add(name)
                check(Strategy13.eligible(db,db.items.getValue(name)))
                val component=fresh.recommendation?.componentNow
                if(component!=null) check(Recipe131.quote(db,name,emptyList(),500)?.component==component)
                out.println(listOf(h,name,component.orEmpty(),misses.last(),hits.last(),fresh.trace).joinToString("\t"))
            }
        }
        fun describe(v:List<Long>)=listOf(50,95,99,100).map{v.sorted()[(v.size*it-1)/100]}
        println("JVM 5 adversários • ${heroes.size} heróis • ${paths.size} objetivos distintos • us p50/p95/p99/max")
        println("Cálculo e gravação ${describe(misses)}")
        println("Reabertura, validação e planejamento ${describe(hits)}")
        check(tmp.listFiles()!!.size<=96)
    } finally {tmp.deleteRecursively()}
}
