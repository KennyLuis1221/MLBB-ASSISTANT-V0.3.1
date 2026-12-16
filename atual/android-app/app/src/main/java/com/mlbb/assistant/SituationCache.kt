package com.mlbb.assistant

import java.io.File
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream
import com.mlbb.assistant.StrategicMemory.Grade

/** One private file per SHA-256 key. Never stores images or player identifiers. */
class SituationCache(private val root: File, private val limit: Int = 96,
                     private val ttl:Long = 7L*24*3600*1000) {
    // Future nodes have no assumed wallet or live price. Keep one bounded context in RAM.
    private var projectionContext:Pair<String,StrategicEngine.State>?=null
    private val nodes=mutableMapOf<Pair<List<String>,String>,Double>()
    internal fun projections(db:GameData13.Snapshot,s:StrategicEngine.State):MutableMap<Pair<List<String>,String>,Double>{
        val context=db.digest to s.copy(budget=null,prices=emptyMap())
        if(context!=projectionContext || nodes.size>512)nodes.clear()
        projectionContext=context
        return nodes
    }
    var hit=false
        private set
    var lookupUs=0L
    var teamUs=0L
    var simulationUs=0L
    var signature=""
        private set

    fun key(db:GameData13.Snapshot,s:StrategicEngine.State):String {
        fun players(p:List<StrategicEngine.Player>) = p.map { it.copy(items=it.items.sorted()) }.sortedBy{it.toString()}
        val normalized=s.copy(owned=s.owned.sorted(),enemies=players(s.enemies),allies=players(s.allies),
            prices=s.prices.toSortedMap(),enemyItemsAggregate=s.enemyItemsAggregate.sorted())
        return StrategicMemory.hash(listOf(StrategicMemory.VERSION,Patch15.version,db.digest,normalized).joinToString("|"))
    }

    fun read(key:String, now:Long=System.currentTimeMillis()):List<Grade>? {
        val start=System.nanoTime()
        signature=key
        val rows=runCatching {
            val file=File(root,key)
            require(file.length() in 1L..65536L && now-file.lastModified() in 0..ttl)
            val bytes=GZIPInputStream(file.inputStream().buffered()).use { input ->
                val buffer=ByteArray(65537)
                var size=0
                while(size<buffer.size){
                    val n=input.read(buffer,size,buffer.size-size)
                    if(n<0)break
                    size+=n
                }
                require(size<=65536)
                buffer.copyOf(size)
            }
            val lines=bytes.toString(Charsets.UTF_8).lines()
            val payload=lines.drop(1).joinToString("\n")
            require(lines.first()==StrategicMemory.hash(key+payload))
            lines.drop(1).map { line ->
                val a=line.split('\t')
                Grade(a[0],a[1].toDouble().also{require(it.isFinite())},a[2],a[3])
            }.also{require(it.isNotEmpty())}
        }.getOrNull()
        hit=rows!=null
        lookupUs=(System.nanoTime()-start)/1000
        return rows
    }

    fun write(key:String, rows:List<Grade>) {
        hit=false
        runCatching {
            root.mkdirs()
            val payload=rows.joinToString("\n") { listOf(it.name,it.score,it.reason,it.trace).joinToString("\t") }
            val temp=File.createTempFile("sme", ".tmp",root)
            try {
                val bytes=(StrategicMemory.hash(key+payload)+"\n"+payload).toByteArray()
                require(bytes.size<=65536)
                GZIPOutputStream(temp.outputStream().buffered()).use { it.write(bytes) }
                check(temp.renameTo(File(root,key)))
            } finally { temp.delete() }
            val now=System.currentTimeMillis()
            root.listFiles()?.filter{it.name.length==64}?.sortedByDescending{it.lastModified()}
                ?.forEachIndexed { index,f -> if(index>=limit || now-f.lastModified() !in 0..ttl) f.delete() }
        }
    }
}
