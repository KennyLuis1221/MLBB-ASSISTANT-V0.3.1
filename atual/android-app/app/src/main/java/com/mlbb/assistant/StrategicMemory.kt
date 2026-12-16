package com.mlbb.assistant

import java.security.MessageDigest
import java.util.Locale
import kotlin.math.roundToInt

/** Scores are bounded policy utilities, never probabilities or measured damage. */
object StrategicMemory {
    const val VERSION = "SME-22.0"
    val anti = setOf("Sea Halberd", "Glowing Wand", "Dominance Ice")
    val onHit = setOf("Demon Hunter Sword", "Golden Staff", "Corrosion Scythe")
    val controls = setOf("Crowd Control", "Control", "Initiator")
    private val sustain = setOf("Estes", "Floryn", "Angela", "Rafaela")
    fun hash(value: String) = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        .joinToString("") { "%02x".format(Locale.ROOT, it) }

    data class Affinity(val fit: Double, val basic: Boolean, val source: String)
    class Knowledge(db: GameData13.Snapshot) {
        val combat=db.heroes.keys.associateWith{Combat132.events(db,it).filterNot{e->e.conditional}.distinctBy{e->e.skill}}
        val skills=db.skills.mapValues { (_,v)->v.map(Collective20::skill) }
        val effects=db.items.mapValues { (_,i)->Collective20.effects(i) }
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
    data class Team(val risks: List<Risk>, val linked: Boolean, val allyCoverage: Double,
        val support:Collective20.Profile=Collective20.Profile(emptyList()),
        val effects:Map<String,Set<Collective20.Effect>> = emptyMap()) {
        val profile=Collective20.Profile(risks)
        val first get() = risks.firstOrNull()
        val urgent get() = (first?.power ?: 0.0) >= 3.0
        val summary get() = risks.take(2).joinToString(" • ") {
            it.hero + " (" + it.reason + ")"
        } + (if (linked) " • potencial de controle e explosão" else "") +
            risks.flatMap { it.tags }.distinct().take(5).joinToString(", ", prefix = if (risks.isEmpty()) "" else "\n")
    }

    private val magicScale=Regex("""([0-9.]+)% (?:Total )?Magic Power""",RegexOption.IGNORE_CASE)
    fun analyze(db: GameData13.Snapshot, s: StrategicEngine.State): Team {
        fun assess(players:List<StrategicEngine.Player>) = players.distinctBy{it.hero}.take(5).mapNotNull { p ->
            val h = db.hero(p.hero) ?: return@mapNotNull null
            val items = p.items.mapNotNull { db.items[GameData13.normalizeItem(it)] }
            val tags=items.flatMap { db.knowledge.equipment[it.name].orEmpty() }.toMutableSet()
            val mechanics=db.knowledge.mechanics[h.name].orEmpty()
            if (items.count { " HP" in it.bonus } >= 2) tags += "vida"
            if (h.name in sustain || "Regen" in h.traits) tags += "sustentação"
            if (h.traits.any { it in controls } || "stun" in mechanics) tags += "controle"
            if (h.traits.any { it in controls }) tags+="controle central"
            if ("Burst" in h.traits || "Finisher" in h.traits && "Marksman" !in h.roles) tags += "explosão"
            if ("Marksman" in h.roles) tags += "ataques básicos"
            if ("true damage" in mechanics) tags += "dano verdadeiro"
            if ("shield" in mechanics) tags += "escudos"
            if ("dash" in mechanics || "blink" in mechanics) tags += "mobilidade"
            if ("Poke" in h.traits) tags += "desgaste"
            if (h.damage in setOf("Magic","Mixed")) tags += "magia"
            if (h.damage in setOf("Physical","Mixed")) tags += "físico"
            val skills=db.knowledge.skills[h.name].orEmpty()
            if ("Tank" in h.roles) tags+="frente"
            if ("Support" in h.roles && ("escudos" in tags || "sustentação" in tags)) tags+="proteção"
            if (h.attack=="Ranged") tags+="alcance"
            if ("Initiator" in h.traits || "Tank" in h.roles && "controle" in tags) tags+="iniciação"
            if ("Chase" in h.traits || "Charge" in h.traits) tags+="perseguição"
            if (skills.any{it.source.description.contains("area",true)}) tags+="área"
            if (skills.any{it.shieldBase!=null}) tags+=listOf("escudos","escudo dimensionado")
            if (skills.any{it.interval!=null && "magic damage" in it.source.tags}) tags+="periódico"
            if (skills.any{it.source.description.contains("channels",true) &&
                "magic damage" in it.source.tags && it.source.description.contains(" for ")}) tags+="contínuo"
            if ("periódico" in tags || skills.any{(it.impacts?:0)>=3 && "magic damage" in it.source.tags}
                || "ataques básicos" in tags || "Sustained Damage" in h.traits) tags+="contínuo"
            // A channeled barrage and a short multi-hit combo have different windows.
            if(skills.any { "magic damage" in it.source.tags && ((it.impacts?:0)>=8 ||
                it.source.description.contains("channels",true) || it.source.description.contains("meteors",true)) })
                tags+=listOf("barragem","contínuo")
            if("controle" in tags && skills.any { "magic damage" in it.source.tags &&
                it.source.scaling.any { term -> magicScale.find(term)?.groupValues?.get(1)?.toDoubleOrNull()?.let{it>=120}==true } })
                tags+="pico potencial"
            val gold = if (s.ownGold != null && s.ownGold > 0 && p.totalGold != null)
                (p.totalGold.toDouble()/s.ownGold - 1).coerceIn(-.5,1.5) else 0.0
            val levels = if (p.level != null && s.ownLevel != null) (p.level-s.ownLevel).coerceIn(-4,5) else 0
            val lead = if (p.kills != null && p.deaths != null) (p.kills-p.deaths).coerceIn(-4,8) else 0
            val pressure = items.count { it.category == "Attack" || it.category == "Magic" }
            val matchup = s.hero?.let { db.counter(h.name,it,s.rank) }?.coerceIn(-5.0,5.0) ?: 0.0
            val reach=if("perseguição" in tags && db.hero(s.hero)?.attack=="Ranged").11 else 0.0
            val indirect=if("proteção" in tags || "controle central" in tags)
                .22*((p.assists?:0).coerceIn(0,12)/12.0) else 0.0
            val power = (1 + reach + indirect + gold*1.5 + levels*.18 + lead*.09 + pressure*.12 + matchup*.025 +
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
        val risks=assess(s.enemies)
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
        return Team(risks,linked,coverage,Collective20.Profile(assess(s.allies)),db.knowledge.effects)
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
        val effects=team.effects[n]?:Collective20.effects(i)
        val responses=team.risks.map { r -> r to Collective20.response(effects,r,team,h,affinity,antiFit,i) }
        val collective = if (responses.isEmpty()) 0.0 else responses.sumOf { (r,v) ->
            v*r.power
        } / team.risks.sumOf { it.power }.coerceAtLeast(2.0)
        val hints=when {
            s.healingHint && n in anti -> .7*antiFit*(1-team.allyCoverage)
            s.armorHint && n=="Malefic Roar" && h.damage!="Magic" -> .66
            s.magicHint && n=="Valkyrie's Shield" -> .55
            else -> 0.0
        }
        val mass=responses.sumOf{it.first.power*it.first.power}.coerceAtLeast(1.0)
        val priority=responses.sumOf{(r,need)->
            need*r.power*r.power*((r.power-1)/2).coerceIn(0.0,1.0)
        }/mass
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
        val ally = when {
            n in anti && team.allyCoverage>0 -> -team.allyCoverage
            team.support.members.isEmpty() -> 0.0
            tank && i.category=="Defense" -> team.support.has("ataques básicos")*(1-team.support.has("frente"))
            i.category=="Attack" && h.damage=="Physical" -> team.support.has("controle")*(1-team.support.has("físico"))
            i.category=="Magic" && h.damage=="Magic" -> team.support.has("controle")*(1-team.support.has("magia"))
            i.category=="Defense" && team.profile.engage>0 -> team.profile.engage*(1-team.support.has("proteção"))
            i.category=="Attack" && affinity.basic -> team.support.siege*.45
            else -> 0.0
        }
        // Opportunity cost when the anti-heal passive has no target in the observed roster.
        val redundant = if(n in anti && !s.healingHint && team.risks.isNotEmpty() && responses.none{it.second>0}) -4.0 else 0.0
        val urgent = priority*.24*(1-team.profile.engage*.15)
        // Lower-bound scenario for Breaker on a hit. Only use observed flat armor, no assumed base stats.
        val breaker = if(n=="Malefic Roar" && "0.1%" in i.passiveText && "capped at 30%" in i.passiveText)
            team.risks.maxOfOrNull { minOf(30.0, it.addedArmor*.1) * minOf(1.0,it.power) } ?: 0.0 else 0.0
        val values = listOf(25*role,25*maxOf(collective,hints),20*priority,15*build,10*timing,5*ally,100*urgent,redundant,breaker*.5)
        val target=responses.filter{it.second>0}.maxByOrNull{it.first.power*it.second}?.first
        val why=when {
            target!=null && values[1]+values[2]+values[6]+values[8] >= values[0]*.35 -> {
                val action = when(n) {
                    in anti -> when {
                        "escudos" in target.tags -> "Reduza escudos"
                        "sustentação" in target.tags -> "Reduza a sustentação"
                        "vida" in target.tags -> "Pressione a vida acumulada"
                    else -> "Reforce a defesa contra a aproximação"
                    }
                    "Radiant Armor" -> "Resista a impactos mágicos sucessivos"
                    "Golden Staff","Corrosion Scythe" -> "Reforce ataques básicos contra a pressão"
                    "Malefic Roar","Malefic Gun" -> "Perfure a armadura"
                    "Divine Glaive" -> "Supere a defesa mágica"
                    "Demon Hunter Sword" -> "Ataque a vida acumulada"
                    "Valkyrie's Shield" -> "Atenue a explosão mágica"
                    "Blade Armor" -> "Reduza o impacto dos ataques básicos"
                    "Tough Boots" -> "Mitigue controles redutíveis"
                    "Antique Cuirass" -> "Mitigue o dano físico de habilidades"
                    "Chastise Pauldron","Warrior Boots" -> "Resista a ataques repetidos"
                    "Genius Wand" -> "Reduza a defesa mágica"
                    "Oracle" -> "Amplie a recuperação contra o desgaste"
                    "Twilight Armor","Blood Wings","Queen's Wings","Rose Gold Meteor" -> "Busque proteção contra a explosão"
                    "Wind of Nature" -> "Considere imunidade física temporária contra a explosão"
                    "Winter Crown" -> "Considere congelamento contra a explosão"
                    "Guardian Helmet" -> "Recupere vida entre trocas contra o desgaste"
                    "Lightning Truncheon","Windtalker" -> "Explore dano em área contra a formação"
                    else -> "Reforce ${affinity.source} contra o perfil"
                }
                when {
                    team.profile.link("controle","explosão")>0 && n in setOf("Valkyrie's Shield","Antique Cuirass","Tough Boots") ->
                        "$action de ${target.hero} (${target.reason}) sob risco de controle combinado."
                    responses.count{it.second>0}>1 && !team.urgent -> "$action da equipe rival."
                    else -> "$action de ${target.hero} (${target.reason})."
                }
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
