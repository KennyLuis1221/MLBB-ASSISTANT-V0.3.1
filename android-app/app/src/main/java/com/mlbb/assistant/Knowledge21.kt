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

/** A missing observation never implies that an effect is ready. Rates are per event. */
object Effect22 {
    enum class Target { SELF, ENEMY }
    data class Spec(val target:Target,val unit:String,val max:Int,val seconds:Double?,val interval:Double?)
    val specs=mapOf(
        Effect.REPEATED to Spec(Target.SELF,"defesa mágica",6,5.0,.4),
        Effect.FORTRESS to Spec(Target.SELF,"defesa híbrida",5,null,null),
        Effect.BURN to Spec(Target.ENEMY,"dano mágico bruto",3,3.0,1.0),
        Effect.REGEN to Spec(Target.SELF,"vida por segundo",1,null,1.0),
        Effect.RESET to Spec(Target.SELF,"segundos recuperados",1,null,null),
        Effect.RECOVERY to Spec(Target.SELF,"cura ou escudo recebido",1,null,null),
        Effect.LIFEBANE to Spec(Target.ENEMY,"cura ou escudo recebido",1,null,null),
        Effect.TENACITY to Spec(Target.SELF,"segundos de controle redutível",1,null,null))
    fun evaluate(e:Effect,active:Boolean?,amount:Double?=null,count:Int?=null,level:Int?=null):Double?{
        val spec=specs[e]?:return null
        if(active!=true)return null
        val v=amount?.takeIf{it.isFinite()&&it>=0}
        val n=count?.takeIf{it in 0..spec.max}
        return when(e){
            Effect.REPEATED->if(level!=null&&level in 1..15 && n!=null)(5.0+level)*n else null
            Effect.FORTRESS->n?.times(8.0)
            Effect.BURN->if(v!=null && n!=null)v*.01*n else null
            Effect.REGEN->v?.times(.025)
            Effect.RESET->v?.times(.30)
            Effect.RECOVERY->v?.times(1.25)
            Effect.LIFEBANE->v?.times(.60)
            Effect.TENACITY->v?.times(.75)
            else->null
        }?.takeIf{it.isFinite()}
    }
}
