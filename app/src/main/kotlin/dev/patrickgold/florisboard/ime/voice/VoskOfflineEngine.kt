package dev.patrickgold.florisboard.ime.voice

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.util.zip.ZipInputStream

object VoskOfflineEngine {
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private var model: Model? = null
    private var listenJob: Job? = null

    var isPanelOpen by mutableStateOf(false)
    var isListening by mutableStateOf(false)
    var isDownloading by mutableStateOf(false)
    var downloadProgress by mutableFloatStateOf(0f)
    var modelReady by mutableStateOf(false)
    var statusText by mutableStateOf("Listo para dictar sin internet")
    var partialText by mutableStateOf("")

    private fun modelDir(ctx: Context): File = File(ctx.filesDir, "vosk-model-es")
    private fun isValidModel(dir: File): Boolean = dir.exists() && dir.isDirectory && (File(dir, "am/final.mdl").exists() || File(dir, "conf/model.conf").exists())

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
        val target = modelDir(appCtx)
        val sdcard = File("/sdcard/Download/vosk-model-small-es-0.42")
        val found = when {
            isValidModel(target) -> target
            isValidModel(sdcard) -> sdcard
            else -> null
        }
        if (found == null) {
            modelReady = false
            statusText = "Modelo offline no instalado (39 MB)"
            return
        }
        modelReady = true
        if (model != null) {
            if (autoStart && !isListening) startListening(appCtx)
            return
        }
        statusText = "Cargando motor neuronal offline..."
        scope.launch {
            try {
                model = Model(found.absolutePath)
                statusText = "Motor offline listo"
                if (autoStart) startListening(appCtx)
            } catch (e: Throwable) {
                statusText = "Error cargando modelo: ${e.message}"
            }
        }
    }

    fun downloadSpanishModel(ctx: Context) {
        if (isDownloading) return
        val appCtx = ctx.applicationContext
        isDownloading = true
        downloadProgress = 0f
        statusText = "Descargando modelo offline (39 MB)..."
        scope.launch {
            try {
                val url = URL("https://alphacephei.com")
                val conn = url.openConnection().apply { connectTimeout = 15000; readTimeout = 30000 }
                val total = conn.contentLength.coerceAtLeast(1)
                val zipFile = File(appCtx.cacheDir, "vosk_es.zip")
                conn.getInputStream().use { input ->
                    FileOutputStream(zipFile).use { out ->
                        val buf = ByteArray(16384)
                        var readTotal = 0L
                        while (true) {
                            val n = input.read(buf)
                            if (n <= 0) break
                            out.write(buf, 0, n)
                            readTotal += n
                            downloadProgress = (readTotal.toFloat() / total.toFloat()).coerceIn(0f, 0.95f)
                        }
                    }
                }
                statusText = "Extrayendo modelo offline..."
                val dest = modelDir(appCtx)
                dest.deleteRecursively()
                dest.mkdirs()
                ZipInputStream(zipFile.inputStream()).use { zis ->
                    var entry = zis.nextEntry
                    while (entry != null) {
                        val cleanName = entry.name.substringAfter("/")
                        if (cleanName.isNotEmpty()) {
                            val outFile = File(dest, cleanName)
                            if (entry.isDirectory) outFile.mkdirs() else {
                                outFile.parentFile?.mkdirs()
                                FileOutputStream(outFile).use { zis.copyTo(it) }
                            }
                        }
                        entry = zis.nextEntry
                    }
                }
                zipFile.delete()
                downloadProgress = 1f
                isDownloading = false
                checkAndLoadModel(appCtx, autoStart = true)
            } catch (e: Throwable) {
                isDownloading = false
                statusText = "Fallo descarga (requiere red 1 vez): ${e.message}"
            }
        }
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
        if (modelReady && !isDownloading) statusText = "Dictado pausado (toca el microfono)"
    }

    private fun commitRecognizedText(text: String) {
        val ic = FlorisImeService.currentInputConnection() ?: return
        val before = ic.getTextBeforeCursor(1, 0)?.toString().orEmpty()
        val prefix = if (before.isNotEmpty() && !before.last().isWhitespace()) " " else ""
        ic.commitText(prefix + text, 1)
    }
}
