package dev.patrickgold.florisboard.ime.voice

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.patrickgold.florisboard.FlorisImeService

@Composable
fun VoiceDictationPanel() {
    val context = LocalContext.current
    LaunchedEffect(Unit) { VoskOfflineEngine.checkAndLoadModel(context, autoStart = false) }
    Column(
        modifier = Modifier.fillMaxWidth().height(230.dp).background(Color(0xFF16181D)).padding(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text(text = "DICTADO OFFLINE (VOSK ES)", color = Color(0xFF7DD3FC), fontSize = 12.sp, fontWeight = FontWeight.Bold)
            IconButton(onClick = { VoskOfflineEngine.closePanel() }, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Default.Close, contentDescription = "Cerrar", tint = Color.White)
            }
        }
        Text(
            text = if (VoskOfflineEngine.partialText.isNotEmpty()) VoskOfflineEngine.partialText else VoskOfflineEngine.statusText,
            color = if (VoskOfflineEngine.partialText.isNotEmpty()) Color.White else Color(0xFF94A3B8),
            fontSize = 15.sp,
            textAlign = TextAlign.Center,
            maxLines = 2,
            modifier = Modifier.fillMaxWidth().background(Color(0xFF22262E), RoundedCornerShape(10.dp)).padding(10.dp),
        )
        if (!VoskOfflineEngine.modelReady) {
            if (VoskOfflineEngine.isDownloading) {
                LinearProgressIndicator(progress = { VoskOfflineEngine.downloadProgress }, modifier = Modifier.fillMaxWidth())
            } else {
                Button(onClick = { VoskOfflineEngine.downloadSpanishModel(context) }, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0284C7))) {
                    Icon(Icons.Default.Download, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Descargar Modelo Español Offline (39 MB)")
                }
            }
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                FilledIconButton(
                    onClick = { VoskOfflineEngine.toggleListening(context) },
                    modifier = Modifier.size(64.dp),
                    shape = CircleShape,
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = if (VoskOfflineEngine.isListening) Color(0xFFDC2626) else Color(0xFF16A34A)),
                ) {
                    Icon(if (VoskOfflineEngine.isListening) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null, tint = Color.White, modifier = Modifier.size(32.dp))
                }
                IconButton(onClick = { FlorisImeService.currentInputConnection()?.deleteSurroundingText(1, 0) }) {
                    Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = "Borrar", tint = Color.White)
                }
            }
        }
    }
}
