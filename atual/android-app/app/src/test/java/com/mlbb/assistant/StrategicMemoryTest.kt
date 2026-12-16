package com.mlbb.assistant

import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.nio.file.Files

class StrategicMemoryTest {
    private val db = File("app/src/main/assets/strategy13.tsv").let {
        (if(it.isFile) it else File("src/main/assets/strategy13.tsv")).inputStream().use(GameData13::install)
    }
    private fun foe(hero:String,gold:Int=2000,items:List<String> = emptyList()) =
        StrategicEngine.Player(hero,items,gold,level=if(gold==12000)14 else 7)
    private val others=listOf("Miya","Bruno","Moskov","Clint").map { foe(it) }
    private val base=StrategicEngine.State("Layla",ownGold=5000,ownLevel=9,minute=8,inventoryKnown=true)
    private val healing=base.copy(enemies=listOf(foe("Estes",5000),foe("Floryn",5000)))
    private val crisis=base.copy(enemies=others+foe("Eudora",12000))
    private fun decide(s:StrategicEngine.State)=Strategy13.recommend(s)

    @Test fun A_dominant_enemy_and_J_quantity_is_not_priority() {
        val r=decide(crisis)
        assertEquals("Valkyrie's Shield",r.next)
        assertTrue(r.reason.contains("Eudora") && r.reason.contains("ouro"))
        assertEquals(r,decide(crisis.copy(enemies=crisis.enemies.reversed())))
        assertEquals(4,StrategicMemory.analyze(db,crisis).risks.count{"ataques básicos" in it.tags})
        assertNotEquals("Blade Armor",r.next)
    }
    @Test fun B_healing_and_G_ally_can_apply_grievous_wounds() {
        assertEquals("Sea Halberd",decide(healing).next)
        val supported=healing.copy(allies=listOf(foe("Nana",5000,listOf("Glowing Wand"))))
        assertFalse(decide(supported).next in StrategicMemory.anti)
        assertEquals(0.0,StrategicMemory.analyze(db,healing.copy(allies=listOf(foe("Saber",5000,listOf("Glowing Wand"))))).allyCoverage,0.0)
    }
    @Test fun C_armor_and_H_response_to_purchase() {
        val plain=base.copy(enemies=listOf(foe("Tigreal",5000)))
        val armored=plain.copy(enemies=listOf(foe("Tigreal",5000,listOf("Blade Armor"))))
        assertNotEquals("Malefic Roar",decide(plain).next)
        assertEquals("Malefic Roar",decide(armored).next)
        assertEquals("Malefic Roar",decide(armored.copy(enemies=armored.enemies+foe("Atlas",5000,listOf("Antique Cuirass")))).next)
    }
    @Test fun D_assassin_keeps_damage_and_E_offense_beats_low_risk() {
        val assassin=decide(base.copy(hero="Gusion", enemies=others))
        assertEquals("Magic",db.items.getValue(requireNotNull(assassin.next)).category)
        val next=decide(base.copy(enemies=listOf(foe("Eudora")))).next
        assertEquals("Attack",db.items.getValue(requireNotNull(next)).category)
    }
    @Test fun F_urgent_response_bypasses_continuity() {
        val result=Strategy13.recommend(crisis,incumbent="Windtalker")
        assertTrue(result.urgent)
        assertEquals("Valkyrie's Shield",result.next)
        assertNotEquals(result.next,decide(crisis.copy(owned=listOf(requireNotNull(result.next)))).next)
    }
    @Test fun I_unknowns_never_authorize_purchase() {
        val partial=decide(base.copy(inventoryKnown=false,budget=9999))
        assertNull(partial.recommendation?.buyableNow)
        assertNull(partial.recommendation?.componentNow)
        assertNull(decide(base.copy(hero=null)).next)
        assertNull(decide(base.copy(budget=null)).recommendation?.buyableNow)
    }
    @Test fun known_armor_and_repeated_components_are_not_double_counted() {
        val target=foe("Tigreal",5000,listOf("Blade Armor"))
        assertEquals(80,StrategicMemory.analyze(db,base.copy(enemies=listOf(target))).first!!.addedArmor)
        val stock=listOf("Knife","Knife","Fury Hammer")
        val q=requireNotNull(Recipe131.quote(db,"Malefic Gun",stock,null))
        assertEquals(setOf(0,1,2),q.consumedIndices)
        assertEquals(3,q.consumed)
    }
    @Test fun cache_reopens_expires_rejects_corruption_and_catalog_changes() {
        val dir=Files.createTempDirectory("sme").toFile()
        try {
            val a=SituationCache(dir,2)
            val first=Strategy13.recommend(crisis,a)
            assertFalse(a.hit)
            val b=SituationCache(dir,2)
            assertEquals(first,Strategy13.recommend(crisis,b))
            assertTrue(b.hit)
            assertNotEquals(a.key(db,crisis),a.key(db.copy(date="2026-12-15"),crisis))
            assertNotEquals(a.key(db,crisis),a.key(db,crisis.copy(confidence="partial")))
            assertNull(a.read(a.signature,System.currentTimeMillis()+8L*86400000))
            File(dir,b.signature).writeText("bad")
            assertEquals(first,Strategy13.recommend(crisis,b))
            assertFalse(b.hit)
            Strategy13.recommend(healing,b)
            Strategy13.recommend(base,b)
            assertEquals(2,dir.listFiles()!!.size)
        } finally {dir.deleteRecursively()}
    }
}
