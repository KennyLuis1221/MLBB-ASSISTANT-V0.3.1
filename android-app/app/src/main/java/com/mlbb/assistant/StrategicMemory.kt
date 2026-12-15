package com.mlbb.assistant

import java.security.MessageDigest
import java.util.Locale
import kotlin.math.roundToInt

/** Scores are bounded policy utilities, never probabilities or measured damage. */
object StrategicMemory {
    const val VERSION = "SME-19.2"
    val anti = setOf("Sea Halberd", "Glowing Wand", "Dominance Ice")
    val onHit = setOf("Demon Hunter Sword", "Golden Staff", "Corrosion Scythe")
    val controls = setOf("Crowd Control", "Control", "Initiator")
    private val sustain = setOf("Estes", "Floryn", "Angela", "Rafaela")
    fun hash(value: String) = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        .joinToString("") { "%02x".format(Locale.ROOT, it) }

    data class Affinity(val fit: Double, val basic: Boolean, val source: String)
    class Knowledge(db: GameData13.Snapshot) {
        val mechanics = db.heroes.mapValues { (hero,_) ->
            db.skills[hero].orEmpty().flatMap { it.tags }.toSet()
        }
        val equipment = db.items.mapValues { (_,item) ->
            val b = item.bonus
            buildSet<String> {
                if ("Physical Defense" in b) add("armadura")
                if ("Magic Defense" in b) add("resistência mágica")
                if ("Attack Speed" in b || "Crit" in b) add("ataques básicos")
                if ("Magic Power" in b) add("magia")
                if ("Physical Attack" in b) add("físico")
                if ("Penetration" in b || item.name in setOf("Malefic Roar","Divine Glaive")) add("penetração")
                if (b.contains("Vamp",true) || b.contains("Lifesteal",true)) add("sustentação")
            }
        }
        val rows = db.heroes.values.associate { hero ->
            val skills = db.skills[hero.name].orEmpty()
            val basic = skills.any { "basic attack" in it.tags } || "Marksman" in hero.roles
            val tank = "Tank" in hero.roles || "Support" in hero.roles
            val refs = db.builds[hero.name].orEmpty().flatMap { it.items }.toSet()
            hero.name to db.items.values.associate { item ->
                val source = when {
                    item.category == "Movement" -> "mobilidade"
                    item.category == "Defense" && tank -> "proteção da linha de frente"
                    item.category == "Attack" && hero.damage == "Physical" &&
                        ("Physical Attack" in item.bonus || basic && "Attack Speed" in item.bonus) -> "dano físico"
                    item.category == "Magic" && hero.damage == "Magic" && "Magic Power" in item.bonus -> "poder mágico"
                    item.name in refs -> "caminho documentado"
                    else -> "opção situacional"
                }
                val fit = when(source) {
                    "opção situacional" -> .12
                    "mobilidade" -> .55
                    "caminho documentado" -> .6
                    else -> .85
                }
                item.name to Affinity(fit, basic, source)
            }
        }
    }

    private val armorBonus=Regex("""[+](\d+) Physical Defense""")
    data class Risk(val hero: String, val power: Double, val reason: String, val tags: Set<String>, val addedArmor: Int)
    data class Team(val risks: List<Risk>, val linked: Boolean, val allyCoverage: Double) {
        val first get() = risks.firstOrNull()
        val urgent get() = (first?.power ?: 0.0) >= 3.0
        val summary get() = risks.take(2).joinToString(" • ") {
            it.hero + " (" + it.reason + ")"
        } + (if (linked) " • potencial de controle e explosão" else "") +
            risks.flatMap { it.tags }.distinct().take(5).joinToString(", ", prefix = if (risks.isEmpty()) "" else "\n")
    }

    fun analyze(db: GameData13.Snapshot, s: StrategicEngine.State): Team {
        val risks = s.enemies.take(5).mapNotNull { p ->
            val h = db.hero(p.hero) ?: return@mapNotNull null
            val items = p.items.mapNotNull { db.items[GameData13.normalizeItem(it)] }
            val tags=items.flatMap { db.knowledge.equipment[it.name].orEmpty() }.toMutableSet()
            val mechanics=db.knowledge.mechanics[h.name].orEmpty()
            if (items.count { " HP" in it.bonus } >= 2) tags += "vida"
            if (h.name in sustain || "Regen" in h.traits) tags += "sustentação"
            if (h.traits.any { it in controls } || "stun" in mechanics) tags += "controle"
            if ("Burst" in h.traits || "Finisher" in h.traits) tags += "explosão"
            if ("Marksman" in h.roles) tags += "ataques básicos"
            if ("true damage" in mechanics) tags += "dano verdadeiro"
            if ("shield" in mechanics) tags += "escudos"
            if ("dash" in mechanics || "blink" in mechanics) tags += "mobilidade"
            if ("Poke" in h.traits) tags += "desgaste"
            if (h.damage != "Physical") tags += "magia"
            if (h.damage != "Magic") tags += "físico"
            val gold = if (s.ownGold != null && s.ownGold > 0 && p.totalGold != null)
                (p.totalGold.toDouble()/s.ownGold - 1).coerceIn(-.5,1.5) else 0.0
            val levels = if (p.level != null && s.ownLevel != null) (p.level-s.ownLevel).coerceIn(-4,5) else 0
            val lead = if (p.kills != null && p.deaths != null) (p.kills-p.deaths).coerceIn(-4,8) else 0
            val pressure = items.count { it.category == "Attack" || it.category == "Magic" }
            val matchup = s.hero?.let { db.counter(h.name,it,s.rank) }?.coerceIn(-5.0,5.0) ?: 0.0
            val power = (1 + gold*1.5 + levels*.18 + lead*.09 + pressure*.12 + matchup*.025 +
                (if ("Charge" in h.traits || "Chase" in h.traits) .15 else 0.0)).coerceIn(.25,5.0)
            val reason = when {
                gold > .2 -> "vantagem de ouro"
                levels > 0 -> "nível superior"
                lead > 1 -> "mais abates que mortes"
                pressure > 0 -> "itens ofensivos"
                else -> "perfil observado"
            }
            Risk(h.name,power,reason,tags,items.sumOf { armorBonus.find(it.bonus)?.groupValues?.get(1)?.toIntOrNull() ?: 0 })
        }.sortedWith(compareByDescending<Risk>{it.power}.thenBy{it.hero})
        val linked = risks.any { a -> "controle" in a.tags && risks.any { b ->
            a.hero != b.hero && "explosão" in b.tags && (db.teammate(a.hero,b.hero,s.rank) ?: 0.0) > 0
        } }
        val coverage = s.allies.maxOfOrNull { p ->
            val h = db.hero(p.hero)
            when {
                h == null -> 0.0
                "Glowing Wand" in p.items && h.damage != "Physical" && h.attack == "Ranged" -> .8
                "Sea Halberd" in p.items && h.damage != "Magic" && h.attack == "Ranged" -> .8
                "Dominance Ice" in p.items && h.attack == "Melee" && "Tank" in h.roles -> .5
                else -> 0.0
            }
        } ?: 0.0
        return Team(risks,linked,coverage)
    }

    data class Grade(val name:String, val score:Double, val reason:String, val trace:String)
    fun grade(team:Team, h:GameData13.Hero, i:GameData13.Item, affinity:Affinity,
              s:StrategicEngine.State, reference:Double, marginal:Double, quote:Recipe131.Quote?): Grade {
        val n=i.name
        val tank="Tank" in h.roles || "Support" in h.roles
        val antiFit = when(n) {
            "Sea Halberd" -> if (h.damage != "Magic" && !tank) 1.0 else .2
            "Glowing Wand" -> if (h.damage != "Physical") 1.0 else .1
            "Dominance Ice" -> if (tank && h.attack=="Melee") 1.0 else .22
            else -> 0.0
        }
        val responses = team.risks.map { r ->
            val t=r.tags
            val protection = if (tank) .9 else if ("Assassin" in h.roles) .4 else .61
            val need = when {
                n in anti && "sustentação" in t -> antiFit*(1-team.allyCoverage)
                n in setOf("Malefic Roar","Malefic Gun") && "armadura" in t && h.damage!="Magic" -> if(n=="Malefic Roar") 1.0 else .76
                n=="Divine Glaive" && "resistência mágica" in t && h.damage!="Physical" -> 1.0
                n=="Demon Hunter Sword" && "vida" in t && affinity.basic && h.damage!="Magic" -> .95
                n=="Valkyrie's Shield" && "magia" in t && "explosão" in t -> protection
                n=="Blade Armor" && "físico" in t && "ataques básicos" in t -> protection
                n=="Antique Cuirass" && "físico" in t && "explosão" in t && "ataques básicos" !in t -> protection
                n=="Tough Boots" && "controle" in t -> if(team.linked) .84 else .48
                else -> 0.0
            }
            r to need
        }
        val top = responses.firstOrNull()
        val focused = top?.takeIf {team.urgent && it.second > 0.0}
        val collective = if (responses.isEmpty()) 0.0 else responses.sumOf { (r,v) ->
            v*r.power
        } / team.risks.sumOf { it.power }.coerceAtLeast(2.0)
        val hints=when {
            s.healingHint && n in anti -> .7*antiFit*(1-team.allyCoverage)
            s.armorHint && n=="Malefic Roar" && h.damage!="Magic" -> .66
            s.magicHint && n=="Valkyrie's Shield" -> .55
            else -> 0.0
        }
        val priority = (top?.second ?: 0.0) * (((top?.first?.power ?: 0.0)-1)/2).coerceIn(0.0,1.0)
        val synergy = if(affinity.basic && n in onHit && s.owned.any {it in onHit}) 1.0 else 0.0
        val timing = when {
            quote != null && quote.consumed>0 -> .95
            i.category=="Movement" && s.minute in 0..5 -> .85
            s.inventoryKnown && quote!=null && s.budget!=null && quote.cost<=s.budget -> .6
            n=="Immortality" && (s.minute ?: 0)>=15 -> .55
            else -> .0
        }
        val role = affinity.fit*.5 + reference.coerceIn(0.0,1.0)*.5
        val build = maxOf(synergy,(marginal/12).coerceIn(0.0,1.0))
        val ally = if(n in anti && responses.any{ it.second>0 }) -team.allyCoverage else 0.0
        // Opportunity cost when the anti-heal passive has no target in the observed roster.
        val redundant = if(n in anti && !s.healingHint && team.risks.isNotEmpty() && responses.none{it.second>0}) -4.0 else 0.0
        val urgent = if(focused!=null && focused.second>=.4) .24*focused.second else 0.0
        // Lower-bound scenario for Breaker on a hit. Only use observed flat armor, no assumed base stats.
        val breaker = if(n=="Malefic Roar" && "0.1%" in i.passiveText && "capped at 30%" in i.passiveText)
            team.risks.maxOfOrNull { minOf(30.0, it.addedArmor*.1) * minOf(1.0,it.power) } ?: 0.0 else 0.0
        val values = listOf(25*role,25*maxOf(collective,hints),20*priority,15*build,10*timing,5*ally,100*urgent,redundant,breaker*.5)
        val target=responses.filter{it.second>0}.maxByOrNull{it.first.power*it.second}?.first
        val why=when {
            target!=null && values[1]+values[2]+values[6]+values[8] >= values[0]*.35 -> {
                val action = when(n) {
                    in anti -> "Reduza a sustentação"
                    "Malefic Roar","Malefic Gun" -> "Perfure a armadura"
                    "Divine Glaive" -> "Supere a defesa mágica"
                    "Demon Hunter Sword" -> "Ataque a vida acumulada"
                    "Valkyrie's Shield" -> "Atenue a explosão mágica"
                    "Blade Armor" -> "Reduza o impacto dos ataques básicos"
                    "Tough Boots" -> "Mitigue controles redutíveis"
                    else -> "Mitigue o dano físico de habilidades"
                }
                "$action de ${target.hero} (${target.reason})."
            }
            quote!=null && quote.consumed>0 -> "Aproveite os componentes já adquiridos para ${affinity.source}."
            synergy>0 -> "Combine efeitos por ataque com seus itens atuais."
            hints>0 -> "Resposta ao risco informado manualmente."
            timing==.85 -> "Priorize mobilidade no começo da partida."
            marginal > 0 && values[3]>values[0] -> "Priorize o ganho estimado em combate para ${h.name}."
            else -> "Priorize ${affinity.source} para ${h.name}." + if(team.allyCoverage>0 && team.risks.any{"sustentação" in it.tags}) " Aliado pode aplicar anti-cura." else ""
        }
        return Grade(n,values.sum(),why,values.joinToString("/") { (it*100).roundToInt().toString() })
    }
}
