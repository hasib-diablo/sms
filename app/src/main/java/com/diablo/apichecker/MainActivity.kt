package com.diablo.apichecker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

private val bg = Color(0xFF0D1020)
private val panel = Color(0xFF191E32)
private val accent = Color(0xFF9B7BFF)
private val green = Color(0xFF55D69E)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { DiabloApp() }
    }
}

@Composable
fun DiabloApp() {
    var endpoint by remember { mutableStateOf("https://example.com") }
    var status by remember { mutableStateOf("READY") }
    var log by remember { mutableStateOf("Enter an API URL, then tap CHECK API.") }
    var running by remember { mutableStateOf(false) }
    var requestJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()

    MaterialTheme(colorScheme = darkColorScheme(primary = accent, background = bg, surface = panel)) {
        Column(Modifier.fillMaxSize().background(bg).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text("DIABLO", color = accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            Text("API CONTROL PANEL", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black)
            Text("Standalone Android API health checker", color = Color.LightGray, fontSize = 13.sp)
            Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("API ENDPOINT", color = accent, fontWeight = FontWeight.Bold)
                    OutlinedTextField(value = endpoint, onValueChange = { endpoint = it }, modifier = Modifier.fillMaxWidth(), singleLine = true, enabled = !running, placeholder = { Text("https://your-api.com/health") })
                    Text("Sends one HTTPS GET request per check. Use only endpoints you own or are authorized to test.", color = Color.LightGray, fontSize = 12.sp)
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = {
                    val parsed = runCatching { URL(endpoint.trim()) }.getOrNull()
                    if (parsed == null || parsed.protocol != "https") {
                        status = "INVALID URL"
                        log = "Enter a valid HTTPS endpoint."
                    } else {
                        requestJob = scope.launch {
                            running = true
                            status = "CHECKING"
                            log = "Connecting…"
                            val response = withContext(Dispatchers.IO) {
                                runCatching {
                                    val conn = parsed.openConnection() as HttpURLConnection
                                    conn.requestMethod = "GET"
                                    conn.connectTimeout = 8000
                                    conn.readTimeout = 8000
                                    conn.instanceFollowRedirects = false
                                    try { "HTTP ${conn.responseCode} • ${conn.responseMessage ?: "Response received"}" }
                                    finally { conn.disconnect() }
                                }.getOrElse { "Request failed: ${it.javaClass.simpleName}" }
                            }
                            log = response
                            status = if (response.startsWith("HTTP 2")) "ONLINE" else "CHECK COMPLETE"
                            running = false
                        }
                    }
                }, enabled = !running, modifier = Modifier.weight(1f).height(52.dp), colors = ButtonDefaults.buttonColors(containerColor = accent)) { Text("CHECK API", fontWeight = FontWeight.Bold) }
                OutlinedButton(onClick = { requestJob?.cancel(); running = false; status = "STOPPED"; log = "Check cancelled." }, enabled = running, modifier = Modifier.weight(1f).height(52.dp)) { Text("STOP") }
            }
            Card(colors = CardDefaults.cardColors(containerColor = panel), shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Text("SYSTEM STATUS", color = Color.LightGray, fontSize = 12.sp)
                    Text(status, color = if (status == "ONLINE") green else accent, fontSize = 23.sp, fontWeight = FontWeight.Bold)
                    HorizontalDivider(color = Color.DarkGray)
                    Text("LIVE ACTIVITY", color = accent, fontWeight = FontWeight.Bold)
                    Text(log, color = Color.White, fontSize = 14.sp)
                }
            }
            Text("DIABLO • API CHECKER v1.0", color = Color.Gray, fontSize = 11.sp, modifier = Modifier.align(Alignment.CenterHorizontally))
        }
    }
}
