import com.mlbb.assistant.*
import java.io.File

/** Controlled regression cases with two intentionally simple, independent baselines. */
fun main(args:Array<String>){
    val db=File(args[0]).inputStream().use(GameData13::install)
    fun foe(hero:String,g:Int=2000,items:List<String> = emptyList())=
        StrategicEngine.Player(hero,items,g,level=if(g==12000)14 else 7)
    val other=listOf("Miya","Bruno","Moskov","Clint").map{foe(it)}
    val base=StrategicEngine.State("Layla",ownGold=5000,ownLevel=9,minute=8,inventoryKnown=true)
    val heal=base.copy(enemies=listOf(foe("Estes",5000),foe("Floryn",5000)))
    val crisis=base.copy(enemies=other+foe("Eudora",12000))
    val cases=linkedMapOf("A" to crisis, "B" to heal,
        "C" to base.copy(enemies=listOf(foe("Tigreal",5000,listOf("Blade Armor")),foe("Atlas",5000,listOf("Antique Cuirass")))),
        "D" to base.copy(hero="Gusion",enemies=other),
        "E" to base.copy(enemies=listOf(foe("Eudora"))),
        "F" to base.copy(enemies=listOf(foe("Eudora",12000))),
        "G" to heal.copy(allies=listOf(foe("Nana",5000,listOf("Glowing Wand")))),
        "H antes" to base.copy(enemies=listOf(foe("Tigreal",5000))),
        "H depois" to base.copy(enemies=listOf(foe("Tigreal",5000,listOf("Blade Armor")))),
        "I" to base.copy(inventoryKnown=false),
        "J" to crisis.copy(enemies=crisis.enemies.reversed()))
    println("caso\tfixa\tcontagem\tSME\tjustificativa\tutilidade")
    for((name,s) in cases) {
        val r=Strategy13.recommend(s)
        val fixed=db.builds[s.hero].orEmpty().filter{ it.type=="played" && it.rank=="all" }
            .maxByOrNull{it.frequency}?.items?.firstOrNull()
        val votes=mutableListOf<String>()
        for (p in s.enemies) {
            val h=db.heroes.getValue(p.hero)
            if("Marksman" in h.roles)votes.add("Blade Armor")
            if("Burst" in h.traits && h.damage=="Magic")votes.add("Valkyrie's Shield")
            if("Regen" in h.traits)votes.add("Sea Halberd")
            if(p.items.any { "Physical Defense" in db.items.getValue(it).bonus })votes.add("Malefic Roar")
        }
        val count=votes.groupingBy{it}.eachCount().toSortedMap().maxByOrNull{it.value}?.key
        println(listOf(name,fixed?:"—",count?:"—",r.next,r.reason,r.trace).joinToString("\t"))
    }
}
