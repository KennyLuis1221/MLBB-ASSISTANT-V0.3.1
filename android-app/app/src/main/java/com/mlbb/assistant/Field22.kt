package com.mlbb.assistant

import android.content.Context
import android.os.Build
import android.os.SystemClock
import org.json.JSONObject
import java.io.File
import java.io.OutputStream
import java.time.Instant
import java.util.UUID
import java.util.concurrent.Executors
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** One private, bounded journal. Only app-defined fields, never pixels or raw OCR. */
internal object Field22 {
    val categories=listOf("Herói incorreto","Equipamento incorreto","Equipamento ausente","Slot vazio incorreto",
        "Ouro incorreto","Nível incorreto","KDA incorreto","Compra inadequada","Lentidão","Falha visual","Falha de captura")
    private val worker=Executors.newSingleThreadExecutor()
    private fun dir(c:Context)=File(c.noBackupFilesDir,"campo22").apply{mkdirs()}
    private fun prefs(c:Context)=c.getSharedPreferences("settings",Context.MODE_PRIVATE)
    fun enabled(c:Context)=prefs(c).getBoolean("field22",false)
    fun session(c:Context)=prefs(c).getString("field_session",null)
    fun begin(c:Context):String? {
        if(!enabled(c))return null
        val id=UUID.randomUUID().toString()
        prefs(c).edit().putString("field_session",id).apply()
        return id
    }
    @Volatile var failure:String?=null
    private set
    fun append(c:Context,id:String?,kind:String,data:JSONObject){
        if(id==null || !enabled(c))return
        val app=c.applicationContext
        val line=JSONObject().put("sessao",id).put("utc",Instant.now().toString())
            .put("monotonico_ms",SystemClock.elapsedRealtime()).put("evento",kind).put("dados",data).toString()+"\n"
        worker.execute {
            runCatching {
                val f=File(dir(app),if(kind=="nota")"notas.jsonl" else "sessao.jsonl")
                if(f.length()>=6*1024*1024){
                    val old=File(f.parentFile,"anterior-"+f.name)
                    check(f.renameTo(old))
                }
                f.appendText(line)
            }.onFailure{failure="Falha no registro • "+it.javaClass.simpleName}
        }
    }
    fun erase(c:Context,done:()->Unit){
        prefs(c).edit().putBoolean("field22",false).remove("field_session").apply()
        worker.execute{
            failure=if(dir(c).deleteRecursively())null else "Falha ao limpar o histórico"
            done()
        }
    }
    fun options(c:Context):JSONObject{
        val p=prefs(c)
        return JSONObject().put("versao",BuildConfig.VERSION_NAME).put("commit",BuildConfig.SOURCE_REVISION)
            .put("android",Build.VERSION.RELEASE).put("api",Build.VERSION.SDK_INT)
            .put("fabricante",Build.MANUFACTURER).put("modelo",Build.MODEL)
            .put("catalogo",GameData13.current?.date?:JSONObject.NULL).put("motor",StrategicMemory.VERSION)
            .put("largura_dp",p.getInt("panel_dp",202)).put("opacidade",p.getInt("panel_opacity",95))
            .put("nivel_calibrado",p.contains("levels_calibration")).put("saldo_calibrado",p.contains("budget_calibration"))
            .put("iniciar_minimizado",p.getBoolean("panel_mini",false))
            .put("esquerda",p.getBoolean("panel_left",false)).put("placar_calibrado",p.contains("board_calibration"))
            .put("prazo_ocr_ms",FrameBudget.OCR_MS).put("prazo_quadro_ms",FrameBudget.DEADLINE_MS)
    }
    data class Preview(val parts:Map<String,String>)
    fun preview(c:Context,callback:(Result<Preview>)->Unit){
        worker.execute {
            callback(runCatching{
                val parts=linkedMapOf("ambiente.json" to options(c).toString(2))
                val id=session(c)
                if(id!=null) for(name in listOf("sessao.jsonl","notas.jsonl")){
                    val lines=listOf("anterior-"+name,name).map{File(dir(c),it)}.filter{it.isFile}
                        .flatMap{it.readLines()}.filter{runCatching{JSONObject(it).optString("sessao")==id}.getOrDefault(false)}
                    if(lines.isNotEmpty())parts[name]=lines.joinToString("\n",postfix="\n")
                }
                Preview(parts)
            })
        }
    }
    fun write(out:OutputStream,parts:Map<String,String>){
        ZipOutputStream(out).use{zip->
            fun entry(name:String,body:String){
                zip.putNextEntry(ZipEntry(name));zip.write(body.toByteArray());zip.closeEntry()
            }
            val records=parts["sessao.jsonl"].orEmpty().lineSequence().filter{it.isNotBlank()}.map{JSONObject(it)}
            val counts=records.groupingBy{it.optString("evento")}.eachCount()
            val last=records.filter{it.optString("evento")=="quadro"}.lastOrNull()?.optJSONObject("dados")
            entry("resumo.txt",buildString{
                appendLine("Buildmaster Mobile • relatório local de validação")
                appendLine("Sem imagens ou áudio. Somente registros selecionados da última sessão, sujeitos à rotação local.")
                appendLine("Quadros registrados • "+(counts["quadro"]?:0))
                appendLine("Confirmações de exibição • "+(counts["exibicao"]?:0))
                appendLine("Anotações incluídas • "+parts["notas.jsonl"].orEmpty().lines().count{it.isNotBlank()})
                if(last!=null){
                    appendLine("Última leitura • "+last.optString("cobertura","indisponível"))
                    appendLine("Descartados • "+last.optString("quadros_descartados","desconhecido"))
                    appendLine("Última decisão • "+last.optString("base","aguardando"))
                    appendLine(last.optString("justificativa_base"))
                }
                appendLine("Cobertura é quantidade de campos disponíveis. A precisão depende de comparação manual.")
            })
            parts.forEach{(name,body)->entry(name,body)}
        }
    }
}
