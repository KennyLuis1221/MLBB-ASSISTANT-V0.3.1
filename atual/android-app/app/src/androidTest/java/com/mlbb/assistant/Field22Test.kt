package com.mlbb.assistant

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.TimeUnit
import java.util.zip.ZipInputStream

class Field22Test {
    private val ctx=InstrumentationRegistry.getInstrumentation().targetContext
    private fun preview():Map<String,String>{
        val q=ArrayBlockingQueue<Field22.Preview>(1)
        Field22.preview(ctx){q.add(it.getOrThrow())}
        return requireNotNull(q.poll(8,TimeUnit.SECONDS)).parts
    }
    @Test fun testSessionZipAndPrivacy(){
        val p=ctx.getSharedPreferences("settings",Context.MODE_PRIVATE)
        p.edit().putBoolean("field22",true).commit()
        try{
            val d=LiveDiagnostics(ctx)
            d.start("SME")
            val id=Field22.session(ctx)
            d.analyzed(AnalysisResult("Leitura","Dagger","teste",1,"placar","Layla",2,0,"",frameCount=3),12,10)
            Field22.append(ctx,id,"nota",JSONObject().put("esperado","Miya"))
            d.delivery(18,3,6)
            d.ended()
            val parts=preview()
            assertTrue(parts.getValue("notas.jsonl").contains("Miya"))
            assertTrue(parts.getValue("sessao.jsonl").contains("Dagger"))
            val out=ByteArrayOutputStream()
            Field22.write(out,parts-"notas.jsonl")
            val names=mutableSetOf<String>()
            ZipInputStream(out.toByteArray().inputStream()).use{zip->
                while(true){
                    val e=zip.nextEntry?:break
                    names.add(e.name)
                    assertFalse(zip.readBytes().decodeToString().contains("Miya"))
                }
            }
            assertEquals(setOf("resumo.txt","ambiente.json","sessao.jsonl"),names)
            d.start("SME")
            assertFalse(preview().values.any{it.contains("Dagger")||it.contains("Miya")})
            d.ended()
        } finally {p.edit().putBoolean("field22",false).remove("field_session").commit()}
    }
    @Test fun replayThroughReaderAndAnalyzer(){
        val file=File(ctx.cacheDir,"campo.png")
        val bitmap=Bitmap.createBitmap(640,360,Bitmap.Config.ARGB_8888)
        val canvas=android.graphics.Canvas(bitmap)
        canvas.drawColor(android.graphics.Color.WHITE)
        canvas.drawRect(0f,0f,640f,60f,android.graphics.Paint())
        canvas.drawText("VICTORY",100f,210f,android.graphics.Paint().apply{textSize=68f})
        file.outputStream().use{bitmap.compress(Bitmap.CompressFormat.PNG,100,it)}
        bitmap.recycle()
        val a=OfflineTextAnalyzer(ctx,true)
        try{
            var frames=0
            ReplaySequence(ctx.contentResolver).read(listOf(Uri.fromFile(file))){f->
                val r=a.analyze(f.bitmap,"",1000)
                assertTrue(r.frameValid)
                assertNull(r.item)
                frames++
            }
            assertEquals(1,frames)
        }finally{a.close();file.delete()}
    }
    @Test fun unknownAndOldFieldsPreventConfidentAdvice(){
        val players=(0..5).map{ObservedPlayer("H$it",if(it==0)"Aliado" else "Inimigo",emptyList(),playerId="$it",heroSeenAt=1000)}
        assertFalse(Coverage22.assess(players.take(2),"0",1000,true).allow)
        assertFalse(Coverage22.assess(players,"0",1000,true).complete)
        assertFalse(Coverage22.assess(players,"0",10000,true).allow)
        assertEquals("Ilegível",Coverage22.state(SlotObservation(1,SlotState.UNREADABLE),1000))
    }
}
