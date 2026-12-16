package com.mlbb.assistant

import com.mlbb.assistant.StrategicMemory.Risk
import kotlin.math.sqrt

/** All inferred capabilities are potential. Descriptions come from the installed snapshot. */
object Collective20 {
    enum class Effect { LIFEBANE, ARMOR, MAGIC_PEN, CURRENT_HP, BURST, REPEATED, RETALIATE, DETER, TENACITY, ON_HIT, CONVERT, BURN,
        SLOW_ATTACK, STACK_PHYSICAL, GUARD, PROTECT, REDUCE_MAGIC, RECOVERY, SLOW, MANA, COMBO,
        PROLONGED, CRITICAL, RESCUE, EXECUTE, HEAVY_HIT, REVIVE, MAGIC_HP, NEARBY, FORTRESS,
        STATS, DESPAIR, AMBUSH, RESET, MYSTERY, CHASE, ECHO, THUNDER, TYPHOON, SPRINT, REGEN, IMMUNE, FREEZE }
    private val triggers = mapOf(
        "Chastise:" to Effect.SLOW_ATTACK, "Valor:" to Effect.STACK_PHYSICAL,
        "Guard:" to Effect.GUARD, "Blessing:" to Effect.PROTECT, "Magic: Dealing" to Effect.REDUCE_MAGIC,
        "Bless:" to Effect.RECOVERY, "Ice Bound:" to Effect.SLOW, "Mana Spring:" to Effect.MANA,
        "Divine Justice:" to Effect.COMBO, "Crisis:" to Effect.COMBO, "Affliction:" to Effect.ON_HIT,
        "Fighting Spirit:" to Effect.PROLONGED, "Recharge:" to Effect.PROLONGED,
        "Brute Force:" to Effect.PROLONGED, "Destiny:" to Effect.PROLONGED,
        "Doom:" to Effect.CRITICAL, "Frenzy:" to Effect.CRITICAL, "Lifeline:" to Effect.RESCUE,
        "Demonize:" to Effect.RESCUE, "Lethality:" to Effect.EXECUTE, "Twilight:" to Effect.HEAVY_HIT,
        "Immortal:" to Effect.REVIVE, "Butterfly Goddess:" to Effect.MAGIC_HP,
        "Burning Soul:" to Effect.NEARBY, "Fortress Shield:" to Effect.FORTRESS,
        "Lifebane:" to Effect.LIFEBANE, "Armor Buster:" to Effect.ARMOR,
        "Spellbreaker:" to Effect.MAGIC_PEN, "Engulf:" to Effect.CURRENT_HP,
        "Shield: Upon taking Magic Damage" to Effect.BURST, "Holy Blessing:" to Effect.REPEATED,
        "Bladed Armor:" to Effect.RETALIATE, "Deter:" to Effect.DETER, "Fortitude:" to Effect.TENACITY,
        "Corrosive:" to Effect.ON_HIT, "Swift: Every" to Effect.CONVERT, "Scorch:" to Effect.BURN)
    private val periodic = Regex("""every [0-9.]+s\b""",RegexOption.IGNORE_CASE)
    private val multiple = Regex("""(?:up to |fires |launches )(\d+) (?:times|meteors|projectiles|waves|arrows)""",RegexOption.IGNORE_CASE)
    private val shield = Regex("""(?:gains?|grants?|giving|gaining|generates?|provides?) [^.]{0,70}?([0-9]+) [^.;]{0,45}?shield""",RegexOption.IGNORE_CASE)
    data class Skill(val source:GameData13.Skill,val interval:String?,val impacts:Int?,val shieldBase:Int?)
    fun skill(s:GameData13.Skill)=Skill(s,periodic.find(s.description)?.value,
        multiple.find(s.description)?.groupValues?.get(1)?.toIntOrNull(),
        shield.find(s.description)?.groupValues?.get(1)?.toIntOrNull())
    fun effects(i:GameData13.Item)=i.rule?.effects ?: triggers.filterKeys { i.passiveText.contains(it,true) }.values.toSet()

    private val edges=listOf("iniciação" to "controle","perseguição" to "explosão",
        "alcance" to "controle","sustentação" to "escudos","frente" to "desgaste",
        "controle" to "área","penetração" to "físico","controle" to "explosão","sustentação" to "frente",
        "escudos" to "contínuo","iniciação" to "área","frente" to "ataques básicos",
        "mobilidade" to "perseguição","proteção" to "ataques básicos")
    class Profile(val members:List<Risk>){
        val mass=members.sumOf{it.power}.coerceAtLeast(1.0)
        val strengths=members.flatMap{r->r.tags.map{it to r.power}}.groupBy({it.first},{it.second}).mapValues{it.value.sum()/mass}
        fun has(tag:String)=strengths[tag]?:0.0
        val links=edges.associateWith{(a,b)->
            members.sumOf{x->if(a !in x.tags)0.0 else members.sumOf{y->
                if(x.hero!=y.hero && b in y.tags) sqrt(x.power*y.power)*(if(a=="controle" && "controle central" !in x.tags).4 else 1.0) else 0.0
            }} / mass
        }.mapValues{it.value.coerceAtMost(1.0)}
        // Distinct actors only. Use strongest chain to avoid counting every permutation.
        private fun chain(a:String,b:String,c:String):Double {
            var best=0.0
            for(x in members)if(a in x.tags) for(y in members)if(x!=y && b in y.tags)
                for(z in members)if(z!=x && z!=y && c in z.tags)
                    best=maxOf(best,minOf(x.power,y.power,z.power)/mass)
            return best
        }
        val siege=chain("frente","sustentação","contínuo")
        val engage=chain("iniciação","controle","explosão")
        fun link(a:String,b:String)=links[a to b]?:0.0
    }

    fun response(effects:Set<Effect>, r:Risk, t:StrategicMemory.Team, h:GameData13.Hero,
                 fit:StrategicMemory.Affinity, antiFit:Double, i:GameData13.Item):Double {
        val tags=r.tags
        val allies=t.support
        val team=t.profile
        val trap=(team.link("controle","explosão")+team.engage).coerceAtMost(1.0)
        val frontline=team.link("frente","ataques básicos")+team.link("proteção","ataques básicos")
        val defense=when {
            "Tank" in h.roles || "Support" in h.roles -> .90
            "Assassin" in h.roles -> .40
            else -> .61
        }*(1-.14*allies.has("proteção")-.08*allies.has("frente"))
        val magic="magia" in tags
        val repeat="contínuo" in tags
        val burst="explosão" in tags
        val barrage="barragem" in tags
        val exposed=((r.power-2.0)/2).coerceIn(0.0,1.0)*(1-.35*allies.has("proteção"))
        val shortCombo=burst && "mobilidade" in tags && !barrage
        val shieldNeed=if("escudos" !in tags)0.0 else
            (if("proteção" in tags).70 else .19)+.20*team.link("escudos","contínuo")+
            (if("escudo dimensionado" in tags).06 else 0.0)
        val sustain=if("sustentação" in tags)1.0+.18*team.link("sustentação","frente")+.28*team.siege else 0.0
        return effects.maxOfOrNull { effect ->
            when(effect){
                Effect.STATS -> 0.0
                Effect.DESPAIR -> if(h.damage!="Magic" && "frente" !in tags && "sustentação" !in tags).11 else 0.0
                Effect.AMBUSH -> if("Assassin" in h.roles && h.damage!="Magic" && "alcance" in tags).22 else 0.0
                Effect.RESET -> if(allies.has("controle")>0 && repeat).16 else 0.0
                Effect.MYSTERY -> if(h.damage=="Magic" && "resistência mágica" !in tags).12 else 0.0
                Effect.CHASE -> if(h.damage!="Magic" && "mobilidade" in tags && fit.basic).15 else 0.0
                Effect.ECHO -> if(h.damage=="Magic" && team.members.size>1).16*(1+allies.link("controle","área")) else 0.0
                Effect.THUNDER -> if("Tank" in h.roles && repeat).23 else 0.0
                Effect.TYPHOON -> if(fit.basic && team.members.size>1 && "frente" in tags).14 else 0.0
                Effect.SPRINT -> if(h.damage!="Magic" && "perseguição" in tags).17 else 0.0
                Effect.REGEN -> if("Tank" in h.roles && "desgaste" in tags).32 else 0.0
                Effect.IMMUNE -> if("Marksman" in h.roles && "físico" in tags && burst).29 else 0.0
                Effect.FREEZE -> if(burst && trap>0 && "Mage" in h.roles).23 else 0.0
                Effect.LIFEBANE -> antiFit*(1-t.allyCoverage)*(maxOf(shieldNeed,sustain)+.15*minOf(shieldNeed,sustain))
                Effect.ARMOR -> if("armadura" in tags && h.damage!="Magic") (if("Breaker:" in i.passiveText)1.0 else .76) else 0.0
                Effect.MAGIC_PEN -> if("resistência mágica" in tags && h.damage!="Physical")1.0 else 0.0
                Effect.CURRENT_HP -> if("vida" in tags && fit.basic && h.damage!="Magic").95 else 0.0
                Effect.BURST -> if(magic && (burst || "pico potencial" in tags))defense*(if(barrage).48 else if(repeat && !shortCombo && burst).65 else 1.0)*(1+.46*trap+.48*exposed) else 0.0
                Effect.REPEATED -> if(magic && repeat)defense*(when { barrage -> 1.14+.58*exposed; shortCombo -> .52; "periódico" in tags -> 1.14; else -> .92 })*(1+.2*trap) else 0.0
                Effect.RETALIATE -> if("físico" in tags && "ataques básicos" in tags)defense*(1+.2*frontline) else 0.0
                Effect.DETER -> if("físico" in tags && "ataques básicos" !in tags && burst)defense*(1+.36*trap) else 0.0
                Effect.TENACITY -> if("controle" in tags).42+.24*trap+.09*team.link("iniciação","área") else 0.0
                Effect.ON_HIT -> if(fit.basic && "perseguição" in tags).16 else 0.0
                Effect.CONVERT -> if(fit.basic && "frente" in tags).08 else 0.0
                Effect.SLOW_ATTACK -> if("ataques básicos" in tags)defense*.66 else 0.0
                Effect.STACK_PHYSICAL -> if("físico" in tags && repeat)defense*.24 else 0.0
                Effect.GUARD,Effect.RESCUE -> if(burst)defense*.34 else 0.0
                Effect.PROTECT -> if("Support" in h.roles && burst).28*allies.has("ataques básicos") else 0.0
                Effect.REDUCE_MAGIC -> if(h.damage!="Physical" && "resistência mágica" in tags).34*(1+allies.has("magia")) else 0.0
                Effect.RECOVERY -> if(repeat).36*maxOf(allies.has("escudos"),allies.has("sustentação")) else 0.0
                Effect.SLOW -> if(h.damage!="Physical" && "perseguição" in tags).33 else 0.0
                Effect.MANA -> if("mana1" in h.stats && "desgaste" in tags).12 else 0.0
                Effect.COMBO -> if(fit.basic && "frente" in tags).19 else 0.0
                Effect.PROLONGED -> if(repeat && !burst).16 else 0.0
                Effect.CRITICAL -> if(fit.basic && "frente" in tags).12 else 0.0
                Effect.EXECUTE -> if("Assassin" in h.roles && "frente" !in tags).08 else 0.0
                Effect.HEAVY_HIT -> if(burst && !repeat).28*defense else 0.0
                Effect.REVIVE -> if(burst && "perseguição" in tags).21*defense else 0.0
                Effect.MAGIC_HP -> if(h.damage!="Physical" && "vida" in tags).38 else 0.0
                Effect.NEARBY,Effect.FORTRESS -> if("Tank" in h.roles && "alcance" !in tags).12 else 0.0
                Effect.BURN -> if("vida" in tags && h.damage!="Physical").34 else 0.0
            }
        } ?: 0.0
    }
}
