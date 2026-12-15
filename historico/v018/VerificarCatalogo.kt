import com.mlbb.assistant.GameData13
import java.io.File

fun main(args: Array<String>) {
    val (base, next) = args.map { File(it).inputStream().use(GameData13::install) }
    check(base.heroes == next.heroes && base.skills == next.skills)
    check(base.items == next.items && base.combos == next.combos)
    check(next.builds.keys == base.heroes.keys && next.date == "2026-12-14")
    check(next.counters.size == 9516 && next.synergy.size == 4788)
    println("OK: ${next.heroes.size} heróis, ${next.items.size} itens, ${next.builds.values.flatten().size} builds, ${next.counters.size} counters, ${next.synergy.size} sinergias")
}
