package com.mlbb.assistant

import java.io.File
import org.junit.Assert.*
import org.junit.Test
import com.mlbb.assistant.Collective20.Effect

class Knowledge21Test {
    private val assets=listOf(File("app/src/main/assets"), File("src/main/assets")).first{it.isDirectory}
    private val db=File(assets,"strategy13.tsv").inputStream().use { base ->
        File(assets,"knowledge21.tsv").inputStream().use { GameData13.install21(base,it) }
    }
    @Test fun supplementedCatalog(){
        assertEquals(134,db.heroes.size)
        assertEquals(4,db.skills.getValue("Dori").size)
        val missing=db.combos.values.flatten().flatMap{c->c.steps.filter{step->step!="@BASIC" &&
            db.skills.getValue(c.hero).none{it.name==step}}}
        assertEquals(listOf("@UNKNOWN"),missing)
        assertTrue(db.items.values.all{it.rule!=null})
        assertTrue(db.knowledge.effects.getValue("Guardian Helmet").contains(Effect.REGEN))
        assertTrue(db.knowledge.effects.getValue("Oracle").contains(Effect.RECOVERY))
        assertTrue(db.knowledge.effects.getValue("Holy Crystal").contains(Effect.MYSTERY))
    }
    @Test fun conditionalWindows(){
        val w=Knowledge21.Window(200.0,100.0,80.0,null,true,true,5.0)
        assertEquals(240.0,Knowledge21.proc(Effect.AMBUSH,w)!!,1e-6)
        assertNull(Knowledge21.proc(Effect.AMBUSH,w.copy(idleSeconds=4.9)))
        assertNull(Knowledge21.proc(Effect.DESPAIR,w))
        assertEquals(50.0,Knowledge21.proc(Effect.DESPAIR,w.copy(hpFraction=.49))!!,1e-6)
        assertEquals(340.0,Knowledge21.proc(Effect.ECHO,w.copy(basic=false))!!,1e-6)
        assertNull(Knowledge21.proc(Effect.THUNDER,w.copy(ready=false)))
    }
    @Test fun chainRequiresThreePeople(){
        val players=listOf("Tigreal","Estes","Miya").map{StrategicEngine.Player(it)}
        val s=StrategicEngine.State("Claude",enemies=players)
        assertTrue(StrategicMemory.analyze(db,s).profile.siege>0)
        assertEquals(0.0,StrategicMemory.analyze(db,s.copy(enemies=players.take(2))).profile.siege,0.0)
        assertNull(Strategy13.recommend(s.copy(budget=-5)).next)
    }
}
