package com.mlbb.assistant
import com.mlbb.assistant.Collective20.Effect
import org.junit.Assert.*
import org.junit.Test
class FieldEffectsTest{
 @Test fun streamingDigestMatchesLegacy(){
  val db=GameData13.Snapshot("teste",emptyMap(),emptyMap(),emptyMap(),emptyMap(),
   linkedMapOf(Triple("Á","B","all") to 2.0,Triple("C","D","all") to -0.5),emptyMap())
  assertEquals(StrategicMemory.hash(db.toString()),db.digest)
  assertNotEquals(db.digest,db.copy(counters=emptyMap()).digest)
 }
 @Test fun explicitActivation(){
  for(e in Effect22.specs.keys){
   assertNull(Effect22.evaluate(e,null,100.0,1,10))
   assertNull(Effect22.evaluate(e,false,100.0,1,10))
   assertNull(Effect22.evaluate(e,true))
   assertNotNull(Effect22.evaluate(e,true,100.0,1,10))
  }
 }
 @Test fun stacksAndDuration(){
  assertEquals(90.0,Effect22.evaluate(Effect.REPEATED,true,count=6,level=10)!!,0.001)
  assertNull(Effect22.evaluate(Effect.REPEATED,true,count=7,level=10))
  assertEquals(40.0,Effect22.evaluate(Effect.FORTRESS,true,count=5)!!,0.001)
  assertEquals(120.0,Effect22.evaluate(Effect.BURN,true,4000.0,3)!!,0.001)
  assertNull(Effect22.evaluate(Effect.BURN,true,4000.0,4))
  assertEquals(1.5,Effect22.evaluate(Effect.TENACITY,true,2.0)!!,0.001)
 }
 @Test fun conditionalResources(){
  assertEquals(75.0,Effect22.evaluate(Effect.LIFEBANE,true,Effect22.evaluate(Effect.RECOVERY,true,100.0))!!,0.001)
  assertEquals(100.0,Effect22.evaluate(Effect.REGEN,true,4000.0)!!,0.001)
  assertEquals(3.0,Effect22.evaluate(Effect.RESET,true,10.0)!!,0.001)
 }
}
