import com.mlbb.assistant.*
import java.io.File

/** Controlled JVM scenarios. No image or Android timing evidence. */
fun main(args: Array<String>) {
    for (source in args) {
        val db = File(source).inputStream().use(GameData13::install)
        val durations = mutableListOf<Long>()
        var abstained = 0
        var invalid = 0
        val heroes = db.heroes.keys.sorted()
        for ((index, hero) in heroes.withIndex()) {
            val enemy = StrategicEngine.Player(heroes[(index + 1) % heroes.size], listOf("Blade Armor"))
            val base = StrategicEngine.State(hero, enemies = listOf(enemy), ownGold = 9000)
            for (state in listOf(base, base.copy(inventoryKnown = true, budget = 0),
                base.copy(inventoryKnown = true, budget = 400, owned = List(6) { "Dagger" }))) {
                val start = System.nanoTime()
                val r = Strategy13.recommend(state)
                durations.add((System.nanoTime() - start) / 1000)
                if (r.next == null) abstained++
                val purchase = r.recommendation
                val candidates = r.alternatives + listOfNotNull(r.next)
                val error = when {
                    candidates.any { db.canonicalItem(it) == null } -> "fora do catálogo"
                    purchase?.buyableNow == true && (state.budget == null ||
                        !state.inventoryKnown || (purchase.remainingCost ?: Int.MAX_VALUE) > state.budget!!) -> "saldo"
                    state.owned.size == 6 && candidates.any {
                        (Recipe131.quote(db, it, state.owned, state.budget)?.consumed ?: 0) == 0
                    } -> "espaço"
                    else -> null
                }
                if (error != null) {
                    invalid++
                    println("Falha $hero $error $candidates")
                }
            }
        }
        durations.sort()
        fun rank(p: Int) = durations[(durations.size * p - 1) / 100]
        println("${db.date} heroes=${heroes.size} cases=${durations.size} no_next=$abstained violations=$invalid us p50=${rank(50)} p95=${rank(95)} p99=${rank(99)} max=${durations.last()}")
        check(invalid == 0)
    }
}
