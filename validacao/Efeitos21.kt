import com.mlbb.assistant.*
import com.mlbb.assistant.StrategicEngine.Player
import java.io.File
fun main(args:Array<String>){
 val db=load21(args[0])
 val names=db.heroes.keys.sorted()
 val trials=names.mapIndexed{i,h->
  val enemies=listOf(listOf("Tigreal","Eudora","Atlas","Miya","Estes"),listOf("Layla","Angela","Hylos","Ruby","Gord"),
   listOf("Saber","Clint","Karrie","Fanny","Hayabusa"),listOf("Uranus","Esmeralda","Harith","Odette","Bane"))[i%4]
  StrategicEngine.State(h,enemies=enemies.filter{it!=h}.mapIndexed{j,n->Player(n,if(j==0)listOf("Blade Armor","Radiant Armor")else emptyList(),9500-j*500,level=12-j)},
    allies=listOf(Player(if(h=="Franco")"Atlas" else "Franco")),ownGold=5200,ownLevel=9,minute=10,inventoryKnown=true,budget=4200)
 }
 val winners=trials.map{Strategy13.recommend(it).next}
 println("item\ttexto_passiva_ou_ativa\tefeitos\telegivel_final\tnotas_alteradas\tprimeiro\tsubstituido_sem_efeito")
 val teams=trials.map{StrategicMemory.analyze(db,it)}
 val base=File(args[0]);val extra=File(base.parentFile,"knowledge21.tsv").readLines()
 for((n,item) in db.items.toSortedMap()){
  val changed=trials.indices.count { j->
   val s=trials[j];val t=teams[j]; val h=db.heroes.getValue(s.hero!!)
   fun score(team:StrategicMemory.Team)=StrategicMemory.grade(team,h,item,db.knowledge.rows.getValue(h.name).getValue(n),s,0.0,0.0,null).score
   score(t)!=score(t.copy(effects=t.effects+(n to emptySet())))
  }
  val chosen=trials.indices.filter{winners[it]==n}
  var replaced=0
  if(chosen.isNotEmpty()){
   val masked=extra.joinToString("\n"){line->if(line.startsWith("R\t$n\t"))line.split('\t').toMutableList().apply{this[2]="STATS"}.joinToString("\t")else line}
   base.inputStream().use{GameData13.install21(it,masked.byteInputStream())}
   replaced=chosen.count{Strategy13.recommend(trials[it]).next!=n}
  }
  println(listOf(n,item.passiveText.isNotBlank()||item.activeText.isNotBlank(),item.rule!!.effects.joinToString("|"),Strategy13.eligible(db,item),changed,chosen.size,replaced).joinToString("\t"))
 }
 load21(args[0])
}
