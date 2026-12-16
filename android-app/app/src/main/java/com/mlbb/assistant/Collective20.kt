package com.mlbb.assistant

import com.mlbb.assistant.StrategicMemory.Risk
import kotlin.math.sqrt

/** All inferred capabilities are potential. Descriptions come from the installed snapshot. */
object Collective20 {
    enum class Effect { LIFEBANE, ARMOR, MAGIC_PEN, CURRENT_HP, BURST, REPEATED, RETALIATE, DETER, TENACITY, ON_HIT, CONVERT, BURN }
    private val triggers = mapOf(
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
    fun effects(i:GameData13.Item)=triggers.filterKeys { i.passiveText.contains(it,true) }.values.toSet()

    private val edges=listOf("controle" to "explosão","sustentação" to "frente",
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
        fun link(a:String,b:String)=links[a to b]?:0.0
    }

    fun response(effects:Set<Effect>, r:Risk, t:StrategicMemory.Team, h:GameData13.Hero,
                 fit:StrategicMemory.Affinity, antiFit:Double, i:GameData13.Item):Double {
        val tags=r.tags
        val allies=t.support
        val team=t.profile
        val trap=team.link("controle","explosão")
        val frontline=team.link("frente","ataques básicos")+team.link("proteção","ataques básicos")
        val defense=when {
            "Tank" in h.roles || "Support" in h.roles -> .90
            "Assassin" in h.roles -> .40
            else -> .61
        }*(1-.14*allies.has("proteção")-.08*allies.has("frente"))
        val magic="magia" in tags
        val repeat="contínuo" in tags
        val burst="explosão" in tags
        val shieldNeed=if("escudos" !in tags)0.0 else
            (if("proteção" in tags).70 else .19)+.20*team.link("escudos","contínuo")+
            (if("escudo dimensionado" in tags).06 else 0.0)
        val sustain=if("sustentação" in tags)1.0+.18*team.link("sustentação","frente") else 0.0
        return effects.maxOfOrNull { effect ->
            when(effect){
                Effect.LIFEBANE -> antiFit*(1-t.allyCoverage)*(maxOf(shieldNeed,sustain)+.15*minOf(shieldNeed,sustain))
                Effect.ARMOR -> if("armadura" in tags && h.damage!="Magic") (if("Breaker:" in i.passiveText)1.0 else .76) else 0.0
                Effect.MAGIC_PEN -> if("resistência mágica" in tags && h.damage!="Physical")1.0 else 0.0
                Effect.CURRENT_HP -> if("vida" in tags && fit.basic && h.damage!="Magic").95 else 0.0
                Effect.BURST -> if(magic && burst)defense*(if(repeat).58 else 1.0)*(1+.46*trap) else 0.0
                Effect.REPEATED -> if(magic && repeat)defense*(if("periódico" in tags)1.14 else .92)*(1+.2*trap) else 0.0
                Effect.RETALIATE -> if("físico" in tags && "ataques básicos" in tags)defense*(1+.2*frontline) else 0.0
                Effect.DETER -> if("físico" in tags && "ataques básicos" !in tags && burst)defense*(1+.36*trap) else 0.0
                Effect.TENACITY -> if("controle" in tags).42+.24*trap+.09*team.link("iniciação","área") else 0.0
                Effect.ON_HIT -> if(fit.basic && "perseguição" in tags).16 else 0.0
                Effect.CONVERT -> if(fit.basic && "frente" in tags).08 else 0.0
                Effect.BURN -> if("vida" in tags && h.damage!="Physical").34 else 0.0
            }
        } ?: 0.0
    }
}
