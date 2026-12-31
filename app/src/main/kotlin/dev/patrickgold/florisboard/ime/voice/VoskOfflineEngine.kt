package dev.patrickgold.florisboard.ime.voice

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import dev.patrickgold.florisboard.FlorisImeService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.StorageService

object VoskOfflineEngine {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var model: Model? = null
    private var listenJob: Job? = null

    var isPanelOpen by mutableStateOf(false)
    var micPrompted = false
    var isListening by mutableStateOf(false)
    var modelReady by mutableStateOf(false)
    var statusText by mutableStateOf("Preparando motor offline integrado...")
    var partialText by mutableStateOf("")

    fun openPanel(ctx: Context) {
        val appCtx = ctx.applicationContext
        if (ContextCompat.checkSelfPermission(appCtx, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            FlorisImeService.launchSettings()
            return
        }
        isPanelOpen = true
        checkAndLoadModel(appCtx, autoStart = true)
    }

    fun closePanel() {
        stopListening()
        isPanelOpen = false
        partialText = ""
    }

    fun checkAndLoadModel(ctx: Context, autoStart: Boolean = false) {
        val appCtx = ctx.applicationContext
        if (model != null) {
            modelReady = true
            if (autoStart && !isListening) startListening(appCtx)
            return
        }
        statusText = "Cargando voz offline integrada..."
        StorageService.unpack(appCtx, "vosk-model-es", "vosk-model-es",
            { unpackedModel ->
                model = unpackedModel
                modelReady = true
                statusText = "Voz offline lista"
                if (autoStart) startListening(appCtx)
            },
            { exception ->
                modelReady = false
                statusText = "Error modelo integrado: ${exception.message}"
            }
        )
    }

    fun toggleListening(ctx: Context) {
        if (isListening) stopListening() else startListening(ctx.applicationContext)
    }

    fun startListening(ctx: Context) {
        val appCtx = ctx.applicationContext
        val m = model ?: run { checkAndLoadModel(appCtx, autoStart = true); return }
        if (ContextCompat.checkSelfPermission(appCtx, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) return
        stopListening()
        isListening = true
        partialText = ""
        statusText = "Escuchando (100% sin internet)..."
        listenJob = scope.launch {
            var recorder: AudioRecord? = null
            var rec: Recognizer? = null
            try {
                val rate = 16000
                val minBuf = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT).coerceAtLeast(4096)
                recorder = AudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, minBuf)
                rec = Recognizer(m, rate.toFloat())
                recorder.startRecording()
                val buf = ShortArray(2048)
                while (isActive && isListening) {
                    val n = recorder.read(buf, 0, buf.size)
                    if (n > 0) {
                        if (rec.acceptWaveForm(buf, n)) {
                            val text = JSONObject(rec.result).optString("text").trim()
                            if (text.isNotEmpty()) commitRecognizedText(text)
                            partialText = ""
                        } else {
                            partialText = JSONObject(rec.partialResult).optString("partial").trim()
                        }
                    }
                }
                val finalTxt = JSONObject(rec.finalResult).optString("text").trim()
                if (finalTxt.isNotEmpty()) commitRecognizedText(finalTxt)
            } catch (e: Throwable) {
                statusText = "Error microfono: ${e.message}"
            } finally {
                isListening = false
                partialText = ""
                try { recorder?.stop(); recorder?.release() } catch (_: Throwable) {}
                try { rec?.close() } catch (_: Throwable) {}
            }
        }
    }

    fun stopListening() {
        isListening = false
        listenJob?.cancel()
        listenJob = null
        if (modelReady) statusText = "Dictado pausado (toca el microfono)"
    }

    private fun commitRecognizedText(text: String) {
        val ic = FlorisImeService.currentInputConnection() ?: return
        val before = ic.getTextBeforeCursor(1, 0)?.toString().orEmpty()
        val prefix = if (before.isNotEmpty() && !before.last().isWhitespace()) " " else ""
        ic.commitText(prefix + text, 1)
    }
}
