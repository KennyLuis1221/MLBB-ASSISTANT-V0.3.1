package com.mlbb.assistant

internal object Coverage22 {
    val levels=listOf("Aguardando reconhecimento","Análise muito limitada","Análise provisória",
        "Análise parcial","Análise avançada com ressalvas","Composição identificada")
    data class Report(val allow:Boolean,val complete:Boolean,val enemies:Int,val text:String)
    fun state(slot:SlotObservation,now:Long):String=when {
        slot.candidate!=null -> "Contraditório"
        slot.state==SlotState.NOT_OBSERVED -> "Desconhecido"
        slot.state==SlotState.UNREADABLE || slot.state==SlotState.ITEM_UNKNOWN -> "Ilegível"
        slot.state==SlotState.ITEM_CANDIDATE -> "Parcialmente confirmado"
        now-slot.observedAt !in 0..8000L -> "Expirado"
        now>slot.observedAt -> "Anteriormente observado"
        else -> "Confirmado"
    }
    fun assess(players:List<ObservedPlayer>,own:String?,now:Long,inventory:Boolean):Report{
        fun recent(t:Long?)=t!=null && t>0 && now-t in 0..8000L
        val known=players.filter{it.hero.isNotBlank() && recent(it.heroSeenAt)}
        val mine=known.singleOrNull{it.playerId==own && own!=null}
        val foes=known.filter{it.team=="Inimigo"}
        val n=foes.size.coerceAtMost(5)
        val allies=known.count{it.team=="Aliado"&&it.playerId!=own}
        val fresh=known.count{it.heroSeenAt==now}
        val slots=known.sumOf{p->p.slots.count{state(it,now)=="Confirmado"}}
        val levelsKnown=known.count{it.level!=null&&recent(it.levelSeenAt)}
        val gold=known.count{it.gold!=null&&recent(it.goldSeenAt)}
        val conflict=known.any{p->p.slots.any{it.candidate!=null}}
        val valid=mine!=null && n>=2 && !conflict && foes.distinctBy{it.hero}.size==foes.size &&
            foes.size<=5 && allies<=4 && (inventory || n>=3 || foes.any{recent(it.levelSeenAt)||recent(it.goldSeenAt)||it.slots.any{s->state(s,now)=="Confirmado"}})
        val all=valid && inventory && n==5 && allies==4 && fresh==10 && slots==60 &&
            known.all{it.levelSeenAt==now&&it.goldSeenAt==now&&it.kdaSeenAt==now}
        val status=when { conflict->"Dados contraditórios"; !valid->"Aguardando evidência"; all->"Placar confirmado"; else->"Provisório" }
        return Report(valid,all,n,"${levels[n]} • $n/5 inimigos • $allies/4 aliados\n$status • $slots/60 slots atuais • ${60-slots} sem confirmação atual\nNíveis $levelsKnown/10 • ouro $gold/10")
    }
}
