package com.mlbb.assistant

import java.io.InputStream
import java.time.LocalDate
import java.util.Locale

/** Data is bundled as UTF-8 TSV; no internet permission required for these lookups. */
object GameData13 {
 data class Hero(val name:String,val slug:String,val roles:Set<String>,val lanes:Set<String>,val damage:String,val attack:String,val traits:Set<String>,val stats:Map<String,String>,val offense:Int?,val durability:Int?)
 data class Skill(val name:String,val cooldown:List<String>,val cost:List<String>,val tags:Set<String>,val scaling:List<String>,val description:String="")
 data class Item(val name:String,val category:String,val price:Int?,val recipe:List<String>,val bonus:String,val unique:String,val passive:String,val active:String,val passiveText:String="",val activeText:String="",val summary:String="",val rule:Knowledge21.Rule?=null)
 data class Build(val hero:String,val lane:String,val rank:String,val type:String,val frequency:Double,val items:List<String>,val emblem:String="",val talents:List<String> = emptyList(),val spell:String="",val winRate:Double?=null)
 data class ComboRef(val hero:String,val type:String,val steps:List<String>)
 data class Gap(val from:String,val to:String,val rank:String,val value:Double)
 data class Snapshot(val date:String,val heroes:Map<String,Hero>,val skills:Map<String,List<Skill>>,val items:Map<String,Item>,val builds:Map<String,List<Build>>,val counters:Map<Triple<String,String,String>,Double>,val synergy:Map<Triple<String,String,String>,Double>,val combos:Map<String,List<ComboRef>> = emptyMap()) {
  val knowledge by lazy { StrategicMemory.Knowledge(this) }
  // Preserve the previous cache keys without materializing the entire catalog as a String.
  val digest by lazy {
   val sha = java.security.MessageDigest.getInstance("SHA-256")
   fun emit(s:String) = sha.update(s.toByteArray(Charsets.UTF_8))
   fun section(name:String, entries:Map<*,*>) {
    emit(", $name={")
    entries.entries.forEachIndexed { index, entry ->
     if(index>0) emit(", ")
     emit("${entry.key}=${entry.value}")
    }
    emit("}")
   }
   emit("Snapshot(date=$date")
   section("heroes",heroes)
   section("skills",skills)
   section("items",items)
   section("builds",builds)
   section("counters",counters)
   section("synergy",synergy)
   section("combos",combos)
   emit(")")
   sha.digest().joinToString("") { "%02x".format(Locale.ROOT,it) }
  }
  fun hero(s:String?)=heroes.values.firstOrNull{it.name.equals(s?.trim(),true)}
  fun canonicalItem(s:String):String?{
   val v=normalizeItem(s)
   return items.keys.firstOrNull{it.equals(v,true)}
  }
  fun counter(a:String,b:String,rank:String="all"):Double?{
   if(a==b)return null
   val values=listOfNotNull(counters[Triple(a,b,rank)],counters[Triple(b,a,rank)]?.let{-it})
   return if(values.isEmpty())null else values.average()
  }
  fun teammate(a:String,b:String,rank:String="all"):Double?{
   val values=listOfNotNull(synergy[Triple(a,b,rank)],synergy[Triple(b,a,rank)])
   return if(values.isEmpty())null else values.average()
  }
 }
 @Volatile var current:Snapshot?=null
   private set
 fun normalizeItem(s:String):String{
  val x=s.trim().replace('’','\'').replace(Regex("^(Ice|Flame|Behemoth) Hunter's\\s+",RegexOption.IGNORE_CASE),"").replace(Regex("\\s*-\\s*(Favor|Encourage|Conceal|Dire Hit)\\s*$",RegexOption.IGNORE_CASE),"")
  return when(x.lowercase(java.util.Locale.ROOT)){
    "athena's shield"->"Valkyrie's Shield";"magic boots"->"Magic Shoes";"demon boots"->"Demon Shoes";"haas's claws"->"Haas' Claws";else->x
  }
 }
 @Synchronized fun install(input:InputStream):Snapshot = parse(input).also { current = it }
 @Synchronized fun install21(input:InputStream,supplement:InputStream):Snapshot =
    Knowledge21.enrich(parse(input),supplement).also{current=it}
 internal fun parse(input:InputStream):Snapshot {
  val h = linkedMapOf<String, Hero>()
  val skills = linkedMapOf<String, MutableList<Skill>>()
  val items = linkedMapOf<String, Item>()
  val builds = linkedMapOf<String, MutableList<Build>>()
  val counters = linkedMapOf<Triple<String, String, String>, Double>()
  val synergy = linkedMapOf<Triple<String, String, String>, Double>()
  val combos = linkedMapOf<String, MutableList<ComboRef>>()
  val descriptions = mutableSetOf<Pair<String, Int>>()
  val effects = mutableSetOf<String>()
  val records = mutableSetOf<Pair<String, String>>()
  var date = ""
  val missingPrices = setOf("Bud of Hope", "Flower of Hope", "Lantern of Hope", "Shimmering Lantern")
  val itemTypes = setOf("Attack", "Magic", "Defense", "Movement", "Attack & Magic", "Attack, Magic & Defense")
  fun list(s: String) = s.split("|").filter { it.isNotBlank() }
  fun name(s: String): String {
   require(s.length in 1..80 && s == s.trim() && s.none { it.isISOControl() || it in "<>=|" })
   return s
  }
  fun unique(kind: String, value: String) = require(records.add(kind to name(value).lowercase(Locale.ROOT))) {
   "Identificador repetido: $kind/$value"
  }
  fun number(raw: String): Double = requireNotNull(raw.toDoubleOrNull()?.takeIf { it.isFinite() })
  fun rating(raw: String): Int? = if (raw.isBlank()) null else raw.toInt().also { require(it in 0..10) }
  input.bufferedReader(Charsets.UTF_8).useLines { lines -> lines.forEachIndexed { index, line ->
   val a = line.split('	')
   try {
    when (a[0]) {
     "V" -> {
      require(date.isBlank() && a.size in 3..4 && a[2].matches(Regex("[a-f0-9]{40}")))
      LocalDate.parse(a[1])
      require(a.getOrNull(3) == null || a[3] == Patch15.version)
      date = a[1]
     }
     "H" -> {
      require(a.size == 11)
      unique("H", a[1]); unique("slug", a[2])
      require(a[2].matches(Regex("[a-z0-9][a-z0-9_-]*")) && a[3].isNotBlank() && a[4].isNotBlank())
      val attributes = linkedMapOf<String, String>()
      for (attribute in list(a[8])) {
       val pair = attribute.split("=", limit = 2)
       require(pair.size == 2 && pair[0].matches(Regex("[a-z][a-z0-9_]*")))
       if (pair[0] == "basic_atk_range" && pair[1].toDoubleOrNull() == null) {
        require(pair[1].length in 1..120 && pair[1].matches(Regex("[0-9][0-9A-Za-z .(),&/+-]*")))
       } else require(number(pair[1]) >= 0)
       require(attributes.put(pair[0], pair[1]) == null)
      }
      h[a[1]] = Hero(a[1], a[2], list(a[3]).toSet(), list(a[4]).toSet(), a[5], a[6], list(a[7]).toSet(), attributes, rating(a[9]), rating(a[10]))
     }
     "S" -> {
      require(a.size == 7); name(a[2])
      skills.getOrPut(a[1]) { mutableListOf() }.add(Skill(a[2], list(a[3]), list(a[4]), list(a[5]).toSet(), list(a[6])))
     }
     "I" -> {
      require(a.size == 9 && a[2] in itemTypes)
      unique("I", a[1])
      val price = if (a[3].isBlank()) null.also { require(a[1] in missingPrices && a[4].isBlank()) }
       else a[3].toInt().also { require(it in 1..100_000) }
      items[a[1]] = Item(a[1], a[2], price, list(a[4]), a[5], a[6], a[7], a[8])
     }
     "B" -> {
      require(a.size in 7..11)
      val frequency = number(a[5]).also { require(it in 0.0..100.0) }
      val winRate = a.getOrNull(10)?.takeIf { it.isNotBlank() }?.let(::number)?.also { require(it in 0.0..100.0) }
      val loadout = list(a[6])
      require(loadout.size in 1..6)
      builds.getOrPut(a[1]) { mutableListOf() }.add(Build(a[1], a[2], a[3], a[4], frequency, loadout,
       a.getOrElse(7) { "" }, list(a.getOrElse(8) { "" }), a.getOrElse(9) { "" }, winRate))
     }
     "D" -> {
      require(a.size == 4 && a[3].isNotBlank())
      val indexOfSkill = a[2].toInt()
      require(descriptions.add(a[1] to indexOfSkill))
      val group = skills.getValue(a[1])
      group[indexOfSkill] = group[indexOfSkill].copy(description = a[3])
     }
     "E" -> {
      require(a.size == 6 && effects.add(a[1]))
      val item = items.getValue(a[1])
      items[a[1]] = item.copy(passiveText = Patch15.itemDescription(a[1], a[2]), activeText = a[3], unique = a[4], summary = a[5])
     }
     "Q" -> {
      require(a.size == 4)
      combos.getOrPut(a[1]) { mutableListOf() }.add(ComboRef(a[1], a[2], list(a[3])))
     }
     "C", "Y" -> {
      require(a.size == 5)
      val dest = if (a[0] == "C") counters else synergy
      require(dest.put(Triple(a[1], a[2], a[3]), number(a[4])) == null)
     }
     else -> require(line.isBlank()) { "Tipo de registro desconhecido" }
    }
   } catch (error: Exception) {
    throw IllegalArgumentException("Catálogo inválido na linha ${index + 1}", error)
   }
  } }
  require(date.isNotBlank() && h.size == 133 && items.size >= 100 && h.keys == skills.keys && h.keys == builds.keys)
  require(skills.values.flatten().all { it.description.isNotBlank() } && combos.keys == h.keys)
  require(counters.isNotEmpty() && (counters.keys + synergy.keys).all { (left, right, _) -> left in h && right in h })
  require(builds.values.flatten().all { build -> build.items.all(items::containsKey) })
  require(combos.values.sumOf { it.size } == 266)
  val resolved = mutableSetOf<String>()
  val visiting = mutableSetOf<String>()
  fun validateRecipe(item: Item) {
   if (item.name in resolved) return
   require(visiting.add(item.name)) { "Receita circular: ${item.name}" }
   for (part in item.recipe) {
    val component = requireNotNull(items[part]) { "Componente desconhecido: $part" }
    require(component.price != null) { "Componente sem preço: $part" }
    validateRecipe(component)
   }
   visiting.remove(item.name)
   resolved.add(item.name)
  }
  items.values.forEach(::validateRecipe)
  return Snapshot(date, h, skills, items, builds, counters, synergy, combos)
 }
}
