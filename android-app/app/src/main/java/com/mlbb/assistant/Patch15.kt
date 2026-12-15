package com.mlbb.assistant

/** Explicit formulas from the 2.2.23 community patch mirror. No implicit proc activation. */
object Patch15 {
 const val version="2.2.23"
 const val date="2026-11-11"
 const val source="https://mlbbhub.com/patch-notes/original/2.2.23"
 private const val DETER_REDUCTION_PERCENT = 8
 private const val CHASTISE_REMAINING_PERCENT = 80
 fun itemDescription(item: String, text: String): String = when (item) {
  "Antique Cuirass" -> text.replace("Physical Damage by 6%", "Physical Damage by $DETER_REDUCTION_PERCENT%")
  "Chastise Pauldron" -> text.replace("to 75% of normal", "to $CHASTISE_REMAINING_PERCENT% of normal")
  else -> text
 }
 val changedHeroes=setOf("Popol and Kupa","Xavier","Lunox","Freya","Aldous","Kaja","Melissa","Gloo","Masha","Atlas","Lukas","Karrie","Kagura","Uranus")
 val changedItems=setOf("Chastise Pauldron","Antique Cuirass")
 fun atlasDefense(extraHp:Double):Double?=extraHp.takeIf{it.isFinite()&&it>=0}?.let{20+.007*it}
 fun concussiveBlast(maxHp:Double,minion:Boolean):Double?=maxHp.takeIf{it.isFinite()&&it>=0}?.let{(100+.08*it)*if(minion).5 else 1.0}
 fun chastiseSpeed(attackSpeed:Double,cap:Double,active:Boolean):Pair<Double,Double>?{
  if(listOf(attackSpeed,cap).any{!it.isFinite()||it<0})return null
  val scale=if(active) CHASTISE_REMAINING_PERCENT / 100.0 else 1.0
  val c=cap*scale
  return minOf(c,attackSpeed*scale) to c
 }
 // Caller supplies confirmed stack count; only per-stack multiplier checked, stack limit remains external.
 fun deterPhysical(raw:Double,stacks:Int,maxStacks:Int):Double?{
  if(!raw.isFinite()||raw<0||maxStacks !in 1..10||stacks !in 0..maxStacks)return null
  return raw*(1-DETER_REDUCTION_PERCENT / 100.0*stacks).coerceAtLeast(0.0)
 }
 fun isSnapshotCertified(installed:String?)=false // evidence for whole snapshot is absent, even when version matches
}
