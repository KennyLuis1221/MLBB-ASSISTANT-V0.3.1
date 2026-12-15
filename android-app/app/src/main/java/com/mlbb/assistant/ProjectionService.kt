package com.mlbb.assistant

import android.app.AppOpsManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.graphics.Point
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.Image
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.Process
import android.os.SystemClock
import android.provider.Settings
import android.view.Display
import java.nio.ByteBuffer
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

class ProjectionService : Service() {
    companion object {
        const val ACTION_START = "com.mlbb.assistant.START"
        const val ACTION_STOP = "com.mlbb.assistant.STOP"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_RESULT_DATA = "result_data"
        private const val CHANNEL = "mlbb_capture"
        private const val NOTIFICATION_ID = 37
        private const val NO_FRAME_MS = 8_000L
    }

    private val ui = Handler(Looper.getMainLooper())
    private val cloudWorker = Executors.newSingleThreadExecutor()
    private val prefs by lazy { getSharedPreferences("settings", MODE_PRIVATE) }
    private val diagnostic by lazy { LiveDiagnostics(this) }
    private val displays by lazy { checkNotNull(getSystemService(DisplayManager::class.java)) }
    private val revision = AtomicLong()
    @Volatile private var active = false
    @Volatile private var paused = false
    @Volatile private var contentVisible = true
    @Volatile private var reader: ImageReader? = null
    @Volatile private var lastFrame = 0L
    private var display: VirtualDisplay? = null
    private var projection: MediaProjection? = null
    private var overlay: OverlayPanel? = null
    private var captureThread: HandlerThread? = null
    private var capture: Handler? = null
    private var analyzer: OfflineTextAnalyzer? = null
    private var analyzerRevision = -1L
    private var nextAnalysisAt = 0L
    private var lastAnalysisStart = 0L
    private var lastAnalysisRevision = -1L
    private var captured = 0L
    private var processed = 0
    private var previousTimestamp = Long.MIN_VALUE
    private var packedBuffer: ByteBuffer? = null
    private var gamePackage = "com.mobile.legends"
    private var heroHint = ""
    private var url = ""
    private var configuredToken = ""
    private var token = ""
    private var nextRecoveryAt = 0L
    private var startedAt = 0L
    private val cloud = CloudAnalysis()
    private var currentEvidence: CloudEvidence? = null
    private var currentEvidenceAt = 0L
    private var lastForegroundCheck = 0L
    private var foregroundActivity: Pair<String?, String?>? = null
    private var latestResult: AnalysisResult? = null

    private val watchdog = object : Runnable {
        override fun run() {
            if (!active) return
            val now = SystemClock.elapsedRealtime()
            val reference = maxOf(lastFrame, startedAt)
            if (!paused && contentVisible && now - reference > NO_FRAME_MS) {
                val stalled = reader
                if (stalled != null && now >= nextRecoveryAt) {
                    nextRecoveryAt = now + 15_000L
                    try {
                        resizeSurface(stalled.width, stalled.height, reconnect = true)
                        overlay?.showStatus("Reconectando captura • aguardando quadro")
                    } catch (error: Exception) {
                        interruptResult("Reinicie a captura", error.javaClass.simpleName)
                    }
                }
            }
            ui.postDelayed(this, 2_000)
        }
    }

    private val projectionCallback = object : MediaProjection.Callback() {
        override fun onStop() {
            diagnostic.state("Captura encerrada pelo Android", "MediaProjection interrompida")
            stopSelf()
        }

        override fun onCapturedContentResize(width: Int, height: Int) = resizeCapture(width, height)

        override fun onCapturedContentVisibilityChanged(isVisible: Boolean) {
            if (!active || contentVisible == isVisible) return
            contentVisible = isVisible
            if (!paused) {
                if (isVisible) overlay?.showStatus("Aguardando quadro novo")
                else interruptResult("Conteúdo do MLBB fora de foco")
            }
        }
    }

    private val rotationListener = object : DisplayManager.DisplayListener {
        override fun onDisplayAdded(displayId: Int) = Unit
        override fun onDisplayRemoved(displayId: Int) = Unit
        override fun onDisplayChanged(displayId: Int) {
            if (displayId == android.view.Display.DEFAULT_DISPLAY) {
                val size = screenSize()
                resizeCapture(size.x, size.y)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent?.action != ACTION_START || active) return START_NOT_STICKY
        try {
            createNotificationChannel()
            startForeground(NOTIFICATION_ID, notification(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
            @Suppress("DEPRECATION")
            val consent = intent.getParcelableExtra<Intent>(EXTRA_RESULT_DATA)
            check(Settings.canDrawOverlays(this) && consent != null)
            val mode = if (BuildConfig.CLOUD_AVAILABLE && intent.getBooleanExtra("cloud_allowed", false)) "IA" else "Base"
            diagnostic.start(mode)
            if (mode == "IA") {
                url = prefs.getString("url", "").orEmpty().ifBlank { BuildConfig.DEFAULT_API_URL }.takeIf {
                    it.startsWith("https://")
                }.orEmpty()
                configuredToken = prefs.getString("token", "").orEmpty()
                token = configuredToken
                if (url.isBlank()) cloud.unavailable("IA sem endpoint HTTPS")
            }
            gamePackage = prefs.getString("game_package", "com.mobile.legends").orEmpty()
            heroHint = prefs.getString("live_hero_hint", "").orEmpty()
            prefs.edit().remove("live_hero_hint").apply()
            startedAt = SystemClock.elapsedRealtime()
            active = true
            captureThread = HandlerThread("MLBB-local").also { it.start() }
            capture = Handler(checkNotNull(captureThread).looper)
            val manager = checkNotNull(getSystemService(MediaProjectionManager::class.java))
            projection = checkNotNull(manager.getMediaProjection(intent.getIntExtra(EXTRA_RESULT_CODE, 0), consent))
            projection?.registerCallback(projectionCallback, ui)
            overlay = OverlayPanel(this, onPause = {
                paused = !paused
                if (paused) interruptResult("Captura pausada")
                else overlay?.showStatus(if (contentVisible) "Aguardando quadro novo" else "Conteúdo do MLBB fora de foco")
            }, onStop = { stopSelf() }).also { it.show() }
            capture?.post {
                if (active) runCatching { OfflineTextAnalyzer(this) }
                    .onSuccess { analyzer = it }
                    .onFailure { diagnostic.error("Inicialização local: " + it.javaClass.simpleName) }
            }
            val size = screenSize()
            resizeSurface(size.x, size.y)
            if (Build.VERSION.SDK_INT < 34) displays.registerDisplayListener(rotationListener, ui)
            overlay?.showStatus("Abra o placar no MLBB")
            ui.post(watchdog)
        } catch (error: Exception) {
            diagnostic.state("Falha ao iniciar captura", error.javaClass.simpleName)
            stopSelf()
        }
        return START_NOT_STICKY
    }

    @Suppress("DEPRECATION")
    private fun screenSize() = Point().also {
        checkNotNull(displays.getDisplay(Display.DEFAULT_DISPLAY)).getRealSize(it)
    }

    private fun resizeCapture(width: Int, height: Int) {
        try {
            resizeSurface(width, height)
        } catch (error: Exception) {
            diagnostic.state("Falha ao redimensionar captura", error.javaClass.simpleName)
            stopSelf()
        }
    }

    private fun resizeSurface(width: Int, height: Int, reconnect: Boolean = false) {
        val session = projection ?: return
        if (width <= 0 || height <= 0 || (!reconnect && reader?.let { it.width == width && it.height == height } == true)) return
        val next = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 3)
        try {
            val dpi = resources.displayMetrics.densityDpi
            val existing = display
            if (existing == null) {
                display = checkNotNull(session.createVirtualDisplay(
                    "MLBB Assist Capture", width, height, dpi,
                    DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR, next.surface, null, capture
                ))
            } else {
                if (reconnect) existing.surface = null
                existing.resize(width, height, dpi)
                existing.surface = next.surface
            }
        } catch (error: Exception) {
            next.close()
            throw error
        }
        val previous = reader
        reader = next
        interruptResult(when {
            paused -> "Captura pausada"
            !contentVisible -> "Conteúdo do MLBB fora de foco"
            else -> "Captura ativa • ${width}×${height}"
        })
        diagnostic.resolution(width, height)
        if (previous != null) {
            previous.setOnImageAvailableListener(null, null)
            capture?.post { previous.close() }
        }
        next.setOnImageAvailableListener(::captureFrame, capture)
        capture?.post { captureFrame(next) }
    }

    private fun captureFrame(source: ImageReader) {
        if (!active || source !== reader) return
        val generation = revision.get()
        val image = try {
            source.acquireLatestImage()
        } catch (error: IllegalStateException) {
            reportFrameError(generation, "Falha ao ler quadro", error)
            return
        } ?: return
        val now = SystemClock.elapsedRealtime()
        var bitmap: Bitmap? = null
        image.use {
            diagnostic.received(++captured, now)
            if (image.timestamp == previousTimestamp && image.timestamp != 0L) {
                diagnostic.count("quadros_duplicados")
                return
            }
            previousTimestamp = image.timestamp
            lastFrame = now
            if (paused || !contentVisible || now < nextAnalysisAt) return
            nextAnalysisAt = FrameBudget.nextDue(now, nextAnalysisAt)
            if (!gameInForeground()) {
                ui.post {
                    if (active && generation == revision.get()) interruptResult("MLBB fora de foco")
                }
                return
            }
            val previous = lastAnalysisStart.takeIf { lastAnalysisRevision == generation && it > 0 }
            diagnostic.started(previous?.let { now - it })
            lastAnalysisStart = now
            lastAnalysisRevision = generation
            try {
                bitmap = decodeFrame(image)
            } catch (error: Exception) {
                reportFrameError(generation, "Erro na conversão RGBA", error)
            }
        }
        val frame = bitmap ?: return
        try {
            if (!active || source !== reader || generation != revision.get()) return
            val local = analyzer ?: OfflineTextAnalyzer(this).also { analyzer = it }
            if (analyzerRevision != generation) {
                local.reset()
                analyzerRevision = generation
            }
            val result = local.analyze(frame, heroHint, now)
            val duration = SystemClock.elapsedRealtime() - now
            if (result.frameValid && active && generation == revision.get()) {
                diagnostic.count("quadros_validos")
            }
            if (!active || paused || source !== reader || generation != revision.get()) return
            if (!gameInForeground()) {
                ui.post {
                    if (active && generation == revision.get()) interruptResult("MLBB fora de foco")
                }
                return
            }
            ui.post {
                if (!active || paused || generation != revision.get()) return@post
                val finished = SystemClock.elapsedRealtime()
                if (finished - now > FrameBudget.MAX_RESULT_AGE_MS) {
                    diagnostic.deadlineExceeded(finished - now)
                    interruptResult("Leitura expirada • aguardando novo quadro")
                    return@post
                }
                if (!result.frameValid) {
                    diagnostic.count("quadros_descartados")
                    diagnostic.count("erros")
                    interruptResult(result.status, result.localError)
                    return@post
                }
                val completed = result.copy(frameCount = ++processed)
                publishLocal(completed, generation)
                diagnostic.analyzed(completed, finished - now, duration)
                var awaitingCommit = true
                if (overlay?.afterFrameCommit {
                    if (awaitingCommit && active && generation == revision.get()) {
                        awaitingCommit = false
                        diagnostic.delivery(SystemClock.elapsedRealtime() - now)
                    }
                } == true) {
                    ui.postDelayed({
                        if (awaitingCommit && active && generation == revision.get()) {
                            awaitingCommit = false
                            diagnostic.count("entrega_visual_sem_medicao")
                        }
                    }, FrameBudget.DEADLINE_MS)
                } else diagnostic.count("entrega_visual_sem_medicao")

            }
        } catch (error: Exception) {
            reportFrameError(generation, "Erro na análise local", error)
        } finally {
            frame.recycle()
        }
    }

    private fun reportFrameError(generation: Long, message: String, error: Exception) {
        ui.post {
            if (!active || paused || !contentVisible || generation != revision.get()) return@post
            diagnostic.count("quadros_descartados")
            diagnostic.count("erros")
            interruptResult(message, error.javaClass.simpleName)
        }
    }

    private fun publishLocal(result: AnalysisResult, generation: Long) {
        if (!active || paused || generation != revision.get()) return
        val now = SystemClock.elapsedRealtime()
        latestResult = result
        val evidence = CloudEvidence.from(result, now)
        if (evidence != null || result.currentBoard || result.observedAt != currentEvidenceAt) {
            currentEvidence = evidence
            currentEvidenceAt = if (evidence != null) result.observedAt else 0L
        }
        render()
        if (url.isBlank() || evidence == null || !cloud.start(evidence, SystemClock.elapsedRealtime())) return
        render()
        cloudWorker.execute {
            val response = try {
                if (!active || paused || generation != revision.get() || !gameInForeground()) {
                    CloudOutcome(null, "IA aguardando MLBB em foco")
                } else {
                    if (token.isBlank()) token = CloudSession.connect(url)
                    if (!active || paused || generation != revision.get() || !gameInForeground()) {
                        CloudOutcome(null, "IA aguardando MLBB em foco")
                    } else {
                        CloudOutcome(UploadClient.supplement(url, token, evidence), null)
                    }
                }
            } catch (error: CloudConfigurationError) {
                CloudOutcome(null, "IA indisponível: " + error.detail)
            } catch (error: CloudHttpError) {
                if (error.code == 401 && configuredToken.isBlank()) token = ""
                CloudOutcome(null, "IA indisponível (HTTP ${error.code})")
            } catch (error: Exception) {
                CloudOutcome(null, "IA indisponível (${error.javaClass.simpleName})")
            }
            ui.post {
                if (!active) return@post
                cloud.finish(evidence, response, generation == revision.get(), SystemClock.elapsedRealtime())
                if (response.error?.startsWith("IA indisponível") == true) diagnostic.error(response.error)
                render()
            }
        }
    }

    private fun render() {
        val now = SystemClock.elapsedRealtime()
        val evidence = currentEvidence?.takeIf { Evidence14.fresh(now, currentEvidenceAt) }
        val state = cloud.status(evidence, now)
        if (BuildConfig.CLOUD_AVAILABLE && diagnostic.mode == "IA") diagnostic.cloud(state)
        val local = latestResult ?: return
        overlay?.showResult(local.copy(
            cloudStatus = if (diagnostic.mode == "IA") state else "",
            supplement = cloud.supplement(evidence, now)
        ))
    }

    private fun interruptResult(message: String, error: String? = null) {
        revision.incrementAndGet()
        currentEvidence = null
        currentEvidenceAt = 0L
        latestResult = null
        cloud.clear()
        UploadClient.cancelPending()
        diagnostic.invalidate(message, error)
        overlay?.clearResult(message)
    }

    @Synchronized
    private fun gameInForeground(): Boolean {
        if (getSystemService(PowerManager::class.java)?.isInteractive != true) return false
        val ops = getSystemService(AppOpsManager::class.java) ?: return false
        if (ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), packageName)
            != AppOpsManager.MODE_ALLOWED) return false
        val now = System.currentTimeMillis()
        if (lastForegroundCheck == 0L || now < lastForegroundCheck) {
            foregroundActivity = null
            lastForegroundCheck = now - 6 * 60 * 60 * 1000L
        }
        val events = getSystemService(UsageStatsManager::class.java)?.queryEvents(
            lastForegroundCheck - 2_000, now
        )
            ?: return false
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.packageName != gamePackage && event.eventType != UsageEvents.Event.ACTIVITY_RESUMED) continue
            val activity = event.packageName to event.className
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> foregroundActivity = activity
                // A previous instance can stop after its replacement (same class) resumes.
                // PAUSED tracks loss of focus before that asynchronous teardown.
                UsageEvents.Event.ACTIVITY_PAUSED ->
                    if (foregroundActivity == activity) foregroundActivity = null
            }
        }
        lastForegroundCheck = now
        return foregroundActivity?.first == gamePackage
    }

    private fun decodeFrame(image: Image): Bitmap {
        val plane = image.planes.first()
        val rowBytes = image.width * 4
        val input = plane.buffer
        require(plane.pixelStride == 4 && plane.rowStride >= rowBytes)
        require(input.remaining().toLong() >= (image.height - 1L) * plane.rowStride + rowBytes)
        val pixels = if (plane.rowStride == rowBytes) {
            input
        } else {
            val size = rowBytes * image.height
            val result = packedBuffer?.takeIf { it.capacity() >= size }
                ?: ByteBuffer.allocate(size).also { packedBuffer = it }
            result.clear()
            result.limit(size)
            val start = input.position()
            for (y in 0 until image.height) {
                val offset = start + y * plane.rowStride
                input.limit(offset + rowBytes)
                input.position(offset)
                result.put(input)
            }
            result.flip()
            result
        }
        val original = Bitmap.createBitmap(image.width, image.height, Bitmap.Config.ARGB_8888)
        try {
            original.copyPixelsFromBuffer(pixels)
            val ratio = (1920f / maxOf(image.width, image.height)).coerceAtMost(1f)
            return if (ratio == 1f) original else Bitmap.createScaledBitmap(
                original, (image.width * ratio).toInt().coerceAtLeast(1),
                (image.height * ratio).toInt().coerceAtLeast(1), true
            ).also { original.recycle() }
        } catch (error: Exception) {
            original.recycle()
            throw error
        }
    }

    private fun createNotificationChannel() {
        checkNotNull(getSystemService(NotificationManager::class.java)).createNotificationChannel(
            NotificationChannel(CHANNEL, "MLBB — Captura ativa", NotificationManager.IMPORTANCE_LOW)
        )
    }

    private fun notification(): Notification {
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val stop = PendingIntent.getService(this, 100, Intent(this, ProjectionService::class.java).setAction(ACTION_STOP), flags)
        val open = PendingIntent.getActivity(this, 101, Intent(this, MainActivity::class.java), flags)
        return Notification.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_assistant)
            .setContentTitle("MLBB Assistant ativo")
            .setContentText("Toque para abrir o aplicativo")
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Encerrar", stop).build())
            .build()
    }

    override fun onDestroy() {
        active = false
        revision.incrementAndGet()
        ui.removeCallbacks(watchdog)
        UploadClient.cancelPending()
        cloudWorker.shutdownNow()
        overlay?.remove()
        overlay = null
        if (Build.VERSION.SDK_INT < 34) displays.unregisterDisplayListener(rotationListener)
        val previous = reader
        reader = null
        previous?.setOnImageAvailableListener(null, null)
        display?.release()
        projection?.unregisterCallback(projectionCallback)
        projection?.stop()
        capture?.post {
            previous?.close()
            analyzer?.close()
        }
        captureThread?.quitSafely()
        diagnostic.ended()
        super.onDestroy()
    }
}
