import com.mlbb.assistant.*
import java.io.File
import java.nio.file.Files

/** Offline repetition and input permutation test, with no simulated clock or claims of device uptime. */
fun main(args:Array<String>) {
    val db=File(args[0]).inputStream().use(GameData13::install)
    val dir=Files.createTempDirectory("sme-cycle").toFile()
    try {
        var reused=0
        var changed=0
        var slots=0
        var previous:String?=null
        var cache=SituationCache(dir)
        val outputs=mutableMapOf<Int,StrategicEngine.Result>()
        repeat(1800) { frame ->
            if(frame%300==0) cache=SituationCache(dir)
            val phase=frame%60
            val owned=when(phase/20) {
                0 -> emptyList()
                1 -> listOf("Dagger","Knife")
                else -> listOf("Dagger","Knife","Knife","Magic Necklace","Boots","Vitality Crystal")
            }
            val enemy=listOf(
                StrategicEngine.Player("Tigreal",if(phase>=12)listOf("Blade Armor")else emptyList(),4500,level=9),
                StrategicEngine.Player("Eudora",totalGold=if(phase>=30)12000 else 2500,level=if(phase>=30)14 else 7),
                StrategicEngine.Player("Clint",level=7),
                StrategicEngine.Player("Estes",level=8),
                StrategicEngine.Player("Saber",level=9))
            val state=StrategicEngine.State("Layla",if(frame%120>=60)owned.reversed()else owned,
                if(frame%120>=60)enemy.reversed()else enemy,ownGold=5000,ownLevel=9,minute=8+phase/10,
                inventoryKnown=true,budget=phase*35)
            val result=Strategy13.recommend(state,cache)
            if(cache.hit)reused++
            check(outputs.getOrPut(phase){result}==result)
            if(previous!=null&&previous!=result.next)changed++
            previous=result.next
            result.next?.let { name ->
                check(Strategy13.eligible(db,db.items.getValue(name)))
                val quote=checkNotNull(Recipe131.quote(db,name,state.owned,state.budget))
                if(owned.size==6) { check(quote.consumed>0); slots++ }
                if(result.recommendation?.buyableNow==true) check(quote.cost<=state.budget!!)
            }
        }
        check(reused==1740)
        println("consultas=1800 estados=${outputs.size} reutilizacoes=$reused mudancas=$changed seis_slots_com_objetivo=$slots arquivos=${dir.listFiles()?.size} divergencias=0")
    } finally {dir.deleteRecursively()}
}
