package com.mlbb.assistant

import org.junit.Assert.*
import org.junit.Test
import java.io.File

class Collective20Test {
    private val db=listOf("app/","").map{File(it+"src/main/assets/strategy13.tsv")}.first{it.exists()}.inputStream().use(GameData13::install)
    private fun foe(name:String,g:Int=5000)=StrategicEngine.Player(name,totalGold=g,level=9)
    private val s=StrategicEngine.State("Layla",ownGold=5000,ownLevel=9,minute=9,inventoryKnown=true)
    private fun score(n:String,vararg enemies:StrategicEngine.Player):Double {
        val state=s.copy(enemies=enemies.toList())
        val t=StrategicMemory.analyze(db,state)
        val decision=Strategy13.recommend(state)
        assertNotNull(decision.next)
        assertFalse(decision.recommendation?.let{it.componentNow!=null && it.alternative!=null}==true)
        return StrategicMemory.grade(t,db.heroes.getValue("Layla"),db.items.getValue(n),
            db.knowledge.rows.getValue("Layla").getValue(n),state,0.0,0.0,null).score
    }
    @Test fun shieldsAndRegen(){
        val name="Sea Halberd"
        val base=score(name,foe("Layla"))
        for(h in listOf("Chang'e","Estes","Esmeralda")) assertTrue(score(name,foe(h))>base)
    }
    @Test fun repeatedAndBurst(){
        val n="Radiant Armor"
        assertTrue(score(n,foe("Gord"))>score(n,foe("Eudora")))
        val a=foe("Eudora",12000)
        for(i in listOf("Valkyrie's Shield","Tough Boots"))
            assertTrue(i,score(i,a,foe("Tigreal"))>score(i,a,foe("Layla")))
    }
    @Test fun continuousPriority(){
        val n="Valkyrie's Shield"
        val a=foe("Eudora",12000)
        val before=score(n,a,foe("Miya",11999))
        val after=score(n,a,foe("Miya",12001))
        assertEquals(before,after,.05)
        assertTrue(after>score(n,foe("Eudora"),foe("Miya",12001)))
    }
    @Test fun protectionAndIndirectThreat(){
        val t=StrategicMemory.analyze(db,s.copy(enemies=listOf(foe("Miya"),foe("Tigreal"),foe("Estes"))))
        assertTrue(t.profile.link("frente","ataques básicos")>0)
        assertTrue(t.profile.link("sustentação","frente")>0)
        assertTrue(t.profile.link("proteção","ataques básicos")>0)
    }
    @Test fun smallExactSearch(){
        val pool=setOf("Sea Halberd","Blade Armor","Valkyrie's Shield","Malefic Roar")
        val st=s.copy(enemies=listOf(foe("Gord"),foe("Estes")))
        val exact=Strategy13.recommend(st,search=Strategy13.Search(100,100,pool))
        val approx=Strategy13.recommend(st,search=Strategy13.Search(pool=pool))
        assertEquals(exact.next,approx.next)
        assertEquals(4,exact.plan.distinct().size)
    }
}
