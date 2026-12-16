package com.mlbb.assistant

import java.io.InputStream
import com.mlbb.assistant.Collective20.Effect

/** Versioned supplement. Keep the original evidence and distinguish name-only skills. */
object Knowledge21 {
    const val PATCH="2.2.38"
    data class Rule(val effects:Set<Effect>, val event:String, val formula:String,
        val duration:String, val cooldown:String, val source:String, val revision:String)

    fun enrich(db:GameData13.Snapshot, stream:InputStream):GameData13.Snapshot {
        val items=db.items.toMutableMap()
        val skills=db.skills.mapValues{it.value.toMutableList()}.toMutableMap()
        val covered=mutableSetOf<String>()
        stream.bufferedReader().useLines { lines -> lines.forEach { line ->
            val a=line.split('\t')
            val name=a[1]
            when(a.first()){
                "R" -> {
                    require(a.size==9 && covered.add(name))
                    val rule=Rule(a[2].split('|').map(Effect::valueOf).toSet(),a[3],a[4],a[5],a[6],a[7],a[8])
                    items[name]=items.getValue(name).copy(rule=rule)
                }
                "D","Q" -> {
                    val dori=a[0]=="D"
                    require(if(dori)name=="Dori" && a.size==6 else a.size==5 && name in db.heroes && a[2]!="@UNKNOWN")
                    val group=skills.getOrPut(name){mutableListOf()}
                    if(group.none { it.name==a[2] }) group.add(GameData13.Skill(a[2],emptyList(),emptyList(),
                        if(dori)a[3].split('|').toSet() else setOf("forma referenciada"),
                        emptyList(), if(dori)a[4] else "Combo • "+a[3]+". Sem fórmula verificada."))
                }
                else -> error("Registro de conhecimento inválido")
            }
        }}
        require(covered.containsAll(db.items.keys) && skills["Dori"]?.size==4)
        val dori=GameData13.Hero("Dori","dori",setOf("Mage"),emptySet(),"Unknown","Unknown",
            setOf("Control"),emptyMap(),null,null)
        return db.copy(heroes=db.heroes+("Dori" to dori),items=items,skills=skills)
    }

    /** Explicit windows. Never assume the target is below a threshold or that an active is ready. */
    data class Window(val attack:Double,val magic:Double,val extraDefense:Double,
        val hpFraction:Double?,val basic:Boolean,val ready:Boolean,val idleSeconds:Double,
        val reducedRole:Boolean=false)
    fun proc(type:Effect,w:Window):Double? {
        if(!w.ready || listOf(w.attack,w.magic,w.extraDefense,w.idleSeconds).any{!it.isFinite()||it<0})return null
        return when(type){
            Effect.ECHO -> if(!w.basic)255+.85*w.magic else null
            Effect.AMBUSH -> if(w.basic && w.idleSeconds>=5)160+.4*w.attack else null
            Effect.THUNDER -> if(w.basic)(50+w.extraDefense)*(if(w.reducedRole).5 else 1.0) else null
            Effect.DESPAIR -> w.hpFraction?.takeIf{it>=0 && it<.5}?.let{w.attack*.25}
            else -> null
        }
    }
}
