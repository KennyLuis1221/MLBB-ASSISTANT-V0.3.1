package com.mlbb.assistant

import android.content.Intent
import android.content.pm.ActivityInfo
import android.content.res.Configuration
import android.content.Context
import android.graphics.Point
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.view.inspector.WindowInspector
import android.widget.ScrollView
import android.widget.TextView
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import java.util.concurrent.FutureTask

class OverlayPanelTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private lateinit var panel: OverlayPanel
    private var pauses = 0
    private var stops = 0

    private fun <T> main(action: () -> T): T {
        val task = FutureTask(action)
        instrumentation.runOnMainSync(task)
        return task.get()
    }

    private fun views(root: View): List<View> = listOf(root) +
        if (root is ViewGroup) (0 until root.childCount).flatMap { views(root.getChildAt(it)) } else emptyList()

    private fun root(): View = WindowInspector.getGlobalWindowViews().single {
        (it.layoutParams as? WindowManager.LayoutParams)?.type == WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
    }

    private fun label(text: String) = views(root()).filterIsInstance<TextView>().single { it.isShown && it.text.toString() == text }
    private fun header(): View = views(root()).filterIsInstance<TextView>().first().parent as View
    private fun scroll() = views(root()).filterIsInstance<ScrollView>().single()

    private fun tap() {
        val view = header()
        val time = SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            val e = MotionEvent.obtain(time, time, action, 10f, 10f, 0)
            try { view.dispatchTouchEvent(e) } finally { e.recycle() }
        }
    }

    private fun reading() = AnalysisResult("Leitura atual", "Dagger", "Compra de teste", 1,
        "Leitura local", "Layla", 1, 0, "Diagnóstico de teste", observedAt = SystemClock.elapsedRealtime())

    // Render only the isolated test View. Never sample display pixels or change secure flags.
    private fun panelShot(name:String) {
        instrumentation.waitForIdleSync()
        SystemClock.sleep(400)
        val bitmap=main {
            val v=root()
            assertTrue((v.layoutParams as WindowManager.LayoutParams).flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
            assertTrue(v.width>0 && v.height>0)
            android.graphics.Bitmap.createBitmap(v.width,v.height,android.graphics.Bitmap.Config.ARGB_8888).also {
                v.draw(android.graphics.Canvas(it))
            }
        }
        val values=android.content.ContentValues().apply{
            put("_display_name","$name.png")
            put("mime_type","image/png")
            put("relative_path","Pictures/bm-panel/")
        }
        val resolver=context.contentResolver
        val uri=requireNotNull(resolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,values))
        requireNotNull(resolver.openOutputStream(uri)).use {
            assertTrue(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG,100,it))
        }
        bitmap.recycle()
    }

    @Test fun panelScreens() {
        // This is a dedicated synthetic window created by open(), never the capture service.
        val activity=instrumentation.startActivitySync(Intent(context,MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity
        try {
            main {
                activity.requestedOrientation=ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            }
            val deadline=SystemClock.elapsedRealtime()+7000
            while(main{activity.resources.configuration.orientation}!=Configuration.ORIENTATION_LANDSCAPE &&
                SystemClock.elapsedRealtime()<deadline) SystemClock.sleep(80)
            main {
                assertEquals(Configuration.ORIENTATION_LANDSCAPE,activity.resources.configuration.orientation)
                activity.setContentView(TextView(activity).apply{
                    setBackgroundColor(0xff0a192c.toInt())
                    setTextColor(0xff8db9da.toInt())
                    textSize=16f
                    setPadding(64,72,0,0)
                    text="Buildmaster Mobile  •  Teste de interface\nDados simulados no emulador"
                })
                val view=root()
                val params=view.layoutParams as WindowManager.LayoutParams
                assertTrue(params.flags and WindowManager.LayoutParams.FLAG_SECURE != 0)
                assertTrue(header().performLongClick())
            }
            panelShot("minimo")
            main { tap(); panel.showResult(reading()) }
            panelShot("compacto")
            main { panel.showResult(reading()); tap() }
            panelShot("expandido")
            main { scroll().fullScroll(View.FOCUS_DOWN) }
            panelShot("detalhes")
        } finally {
            main { panel.remove(); activity.finish() }
            instrumentation.waitForIdleSync()
        }
    }

    @Before fun open() {
        val permission = instrumentation.uiAutomation.executeShellCommand(
            "appops set ${context.packageName} SYSTEM_ALERT_WINDOW allow")
        ParcelFileDescriptor.AutoCloseInputStream(permission).use { it.readBytes() }
        main { panel = OverlayPanel(context, { pauses++ }, { stops++ }); panel.show() }
        instrumentation.waitForIdleSync()
    }

    @After fun close() {
        if (::panel.isInitialized) main { panel.remove() }
    }

    @Test fun accessibilityAndTouchToggleTheSameWindowAndControlsWork() = main {
        assertTrue(header().performAccessibilityAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK, null))
        assertEquals(View.VISIBLE, scroll().visibility)
        label("Pausar").performClick()
        label("Retomar").performClick()
        label("Encerrar").performClick()
        assertEquals(2, pauses)
        assertEquals(1, stops)
        tap()
        assertEquals(View.GONE, scroll().visibility)
    }

    @Test fun offlinePackageAndAirplaneMode() {
        val permissions = context.packageManager.getPackageInfo(context.packageName, android.content.pm.PackageManager.GET_PERMISSIONS).requestedPermissions.orEmpty()
        assertFalse("android.permission.INTERNET" in permissions)
        assertFalse("android.permission.ACCESS_NETWORK_STATE" in permissions)
        assertEquals(1, android.provider.Settings.Global.getInt(context.contentResolver, android.provider.Settings.Global.AIRPLANE_MODE_ON, 0))
    }

    @Test fun internalCandidatesStayOutOfCompactAndExpandedViews() = main {
        val data = reading().copy(item = "Swift Boots", purchaseDetail = "Componente agora • Boots",
            buildPlan = listOf("Swift Boots","Blade Armor","Immortality"),
            alternatives = listOf("Malefic Gun"), futureAlternatives = listOf("Golden Staff"),
            recommendation = StrategicEngine.Recommendation("Swift Boots",emptyList(),emptyList(),710,false,"Boots",true))
        panel.showResult(data)
        repeat(2) {
            val visible = views(root()).filterIsInstance<TextView>().filter { it.isShown }.joinToString { it.text }
            assertTrue(visible.contains("Swift Boots"))
            for (hiddenName in listOf("Blade Armor","Immortality","Malefic Gun","Golden Staff"))
                assertFalse(visible.contains(hiddenName))
            tap()
        }
    }

    @Test fun alternativeIsLabeledInBothViews() = main {
        val data = reading().copy(item = "Swift Boots", recommendation =
            StrategicEngine.Recommendation("Swift Boots",emptyList(),emptyList(),710,true,null,true,"Tough Boots"))
        panel.showResult(data)
        repeat(2) {
            val visible = views(root()).filterIsInstance<TextView>().filter { it.isShown }.joinToString { it.text }
            assertTrue(visible.contains("Alternativa • Tough Boots"))
            assertFalse(visible.contains("Agora •"))
            tap()
        }
    }

    @Test fun minimizeRestoreAndExpand() = main {
        val width = (root().layoutParams as WindowManager.LayoutParams).width
        assertTrue(header().performLongClick())
        assertTrue((root().layoutParams as WindowManager.LayoutParams).width < width)
        assertEquals("Restaurar painel compacto", header().contentDescription)
        tap()
        assertEquals(width, (root().layoutParams as WindowManager.LayoutParams).width)
        assertEquals(View.GONE, scroll().visibility)
        tap()
        assertEquals(View.VISIBLE, scroll().visibility)
    }

    @Test fun compactDraftIndicatorAndTitleFollowTheCurrentReading() = main {
        panel.showResult(reading().copy(hero = null, item = null, draftPicks = listOf("Layla"), observedAt = 0))
        label("M •")
        tap()
        label("SELEÇÃO DE HERÓI")
        panel.clearResult("Captura pausada")
        label("PRÓXIMA COMPRA RECOMENDADA")
        tap()
        panel.showResult(reading().copy(hero = null, item = null))
        tap()
        tap()
        label("M")
        Unit
    }

    @Test fun expiredReadingCannotReviveAdviceInCompactMode() = main {
        panel.showResult(reading())
        label("M •")
        // A future monotonic timestamp is invalid even on an emulator booted less than 45 s ago.
        val badAt = SystemClock.elapsedRealtime().let {
            if (it > Evidence14.MAX_AGE_MS + 1) it - Evidence14.MAX_AGE_MS - 1 else it + 60_000
        }
        panel.showResult(reading().copy(observedAt = badAt))
        label("M")
        tap()
        label("Dados antigos • abra o placar")
        assertFalse(views(root()).filterIsInstance<TextView>().any { it.text == "Compra de teste" })
    }

    @Test fun draggingClampsAtTheEdgeWithoutExpanding() = main {
        val view = header()
        val params = root().layoutParams as WindowManager.LayoutParams
        fun drag(delta: Float) {
            val start = SystemClock.uptimeMillis()
            for ((action, offset) in listOf(MotionEvent.ACTION_DOWN to 0f,
                    MotionEvent.ACTION_MOVE to delta, MotionEvent.ACTION_UP to delta)) {
                val event = MotionEvent.obtain(start, start, action, 10f + offset, 10f, 0)
                try { view.dispatchTouchEvent(event) } finally { event.recycle() }
            }
        }
        view.layoutDirection = View.LAYOUT_DIRECTION_LTR
        drag(10_000f)
        assertEquals(0, params.x)
        drag(-45f)
        assertEquals(45, params.x)
        view.layoutDirection = View.LAYOUT_DIRECTION_RTL
        drag(45f)
        assertEquals(90, params.x)
        assertEquals(View.GONE, scroll().visibility)
    }

    @Test fun reattachingDoesNotDuplicateViewsOrCallbacks() {
        main { panel.remove() }
        instrumentation.waitForIdleSync()
        main {
            panel.show()
            panel.show()
            tap()
            label("Pausar").performClick()
            assertEquals(1, pauses)
        }
    }

    @Test fun opponentInventoryCannotMarkOwnBuildAsPurchased() = main {
        val enemy = ObservedPlayer("Layla", "Inimigo", listOf("Dagger"))
        panel.showResult(reading().copy(players = listOf(enemy), buildPlan = listOf("Dagger")))
        tap()
        assertFalse(views(root()).filterIsInstance<TextView>().any { it.text.contains("PLANO CANDIDATO") || it.text.contains("✓ Dagger") })
        Unit
    }

    @Test fun expandedWindowReflowsAfterRotation() {
        val activity = instrumentation.startActivitySync(Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) as MainActivity
        fun orient(request: Int, expected: Int) {
            main { activity.requestedOrientation = request }
            val deadline = SystemClock.elapsedRealtime() + 7000
            while (main { activity.resources.configuration.orientation } != expected &&
                SystemClock.elapsedRealtime() < deadline) SystemClock.sleep(80)
            assertEquals("Orientação da tela do aplicativo em primeiro plano", expected,
                main { activity.resources.configuration.orientation })
        }
        fun size(): Point = main { Point(root().width, root().height) }
        fun awaitSize(predicate: (Point) -> Boolean): Point {
            val deadline = SystemClock.elapsedRealtime() + 7000
            var current = size()
            while (!predicate(current) && SystemClock.elapsedRealtime() < deadline) {
                SystemClock.sleep(80)
                current = size()
            }
            assertTrue("Tamanho observado: $current", predicate(current))
            return current
        }
        try {
            orient(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT, Configuration.ORIENTATION_PORTRAIT)
            main { tap() }
            val portrait = awaitSize { it.x > 0 && it.y > it.x }
            orient(ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE, Configuration.ORIENTATION_LANDSCAPE)
            awaitSize { it.x > portrait.x && it.y < portrait.y }
        } finally {
            main { activity.finish() }
            instrumentation.waitForIdleSync()
        }
    }

    @Test fun interruptedDiagnosticsDiscardCurrentAdvice() {
        val diag = LiveDiagnostics(context)
        diag.start("SME")
        diag.analyzed(reading(), 30, 20)
        diag.invalidate("Captura pausada", null)
        val prefs = context.getSharedPreferences("capture_diagnostics", Context.MODE_PRIVATE)
        val result = JSONObject(prefs.getString("ultimo", null)!!)
        assertEquals("Captura pausada", result.getString("estado"))
        assertTrue(result.isNull("base"))
        assertFalse(result.has("justificativa_base"))
        assertFalse(result.has("ia"))
        assertEquals(0, result.getJSONArray("jogadores").length())
    }
}
