import com.mlbb.assistant.*
import java.io.File

/** Deterministic inventory transitions, not a forecast of game events or gold income. */
fun main(args:Array<String>) {
    val db=File(args[0]).inputStream().use(GameData13::install)
    val roster=db.heroes.keys.sorted()
    val eligible=db.items.values.filter { Strategy13.eligible(db,it) }.map{it.name}.sorted()
    val seen=mutableSetOf<String>()
    val choices=mutableSetOf<String>()
    var cases=0
    var bought=0
    var components=0
    var abstained=0
    println("heroi\trota\tminuto\tsaldo\tinventario\tobjetivo\tcomponente")
    roster.forEachIndexed { i,h ->
        for(lane in db.heroes.getValue(h).lanes.sorted().ifEmpty { listOf("") }) {
            val stock=mutableListOf<String>()
            for(step in 0..6) {
                val minute=2+step*3
                val budget=listOf(280,800,2400,1800,3300,2750,3000)[step]
                val opponents=(1..5).map { j ->
                    val gear=List(step) { eligible[(i*11+j*7+it)%eligible.size] }
                    seen.addAll(gear)
                    StrategicEngine.Player(roster[(i+j)%roster.size],gear,minute*(250+50*j),level=minOf(15,minute+j))
                }
                val allies=(6..9).map { StrategicEngine.Player(roster[(i+it)%roster.size]) }
                val s=StrategicEngine.State(h,stock.toList(),opponents,allies,minute*400,minOf(15,minute+1),minute,
                    budget,inventoryKnown=true,lane=lane)
                val r=Strategy13.recommend(s)
                cases++
                for (n in r.alternatives+listOfNotNull(r.next)) {
                    check(n in eligible && n !in stock) { "$h $lane $stock $n" }
                    if(stock.size==6)check((Recipe131.quote(db,n,stock,budget)?.consumed?:0)>0)
                }
                val component=r.recommendation?.componentNow
                println(listOf(h,lane,minute,budget,stock.joinToString("|"),r.next.orEmpty(),component.orEmpty()).joinToString("\t"))
                if(r.next==null){abstained++;continue}
                choices.add(r.next!!)
                val buy=if(r.recommendation?.buyableNow==true)r.next else component
                if(buy!=null) {
                    val quote=checkNotNull(Recipe131.quote(db,buy,stock,budget))
                    check(quote.cost in 0..budget && (stock.size<6 || quote.consumed>0))
                    quote.consumedIndices.sortedDescending().forEach { stock.removeAt(it) }
                    stock.add(buy)
                    if(component!=null)components++
                    bought++
                }
            }
        }
    }
    check(seen.containsAll(eligible))
    System.err.println("estados=$cases herois=${roster.size} itens_finais_expostos=${seen.size} objetivos_distintos=${choices.size} compras=$bought componentes=$components abstencoes=$abstained")
}
