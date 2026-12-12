package com.iraqiai.assistant

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private data class ChatMessage(val role: String, val content: String)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { IraqiAIApp() }
    }
}

@Composable
private fun IraqiAIApp() {
    var messages by remember { mutableStateOf(listOf<ChatMessage>()) }
    var input by remember { mutableStateOf("") }
    var serverUrl by remember { mutableStateOf("http://127.0.0.1:8080/v1/chat/completions") }
    var busy by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    MaterialTheme(colorScheme = darkColorScheme(
        background = Color(0xFF090B10),
        surface = Color(0xFF151922),
        primary = Color(0xFF75A7FF)
    )) {
        Column(
            modifier = Modifier.fillMaxSize().background(Color(0xFF090B10))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("المساعد العراقي AI", color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
                    Text("مساعدك المحلي • إصدار 1.0", color = Color(0xFF9AA4B2), fontSize = 12.sp)
                }
                TextButton(onClick = { showSettings = !showSettings }) { Text("الإعدادات") }
            }

            if (showSettings) {
                Column(Modifier.fillMaxWidth().background(Color(0xFF151922), RoundedCornerShape(14.dp)).padding(12.dp)) {
                    Text("رابط محرك الذكاء الاصطناعي", color = Color.White)
                    Spacer(Modifier.height(8.dp))
                    BasicTextField(
                        value = serverUrl, onValueChange = { serverUrl = it },
                        modifier = Modifier.fillMaxWidth().background(Color(0xFF222936), RoundedCornerShape(8.dp)).padding(10.dp),
                        textStyle = TextStyle(color = Color.White, fontSize = 13.sp)
                    )
                    Text("الافتراضي: http://127.0.0.1:8080/v1/chat/completions", color = Color(0xFF9AA4B2), fontSize = 11.sp)
                }
                Spacer(Modifier.height(10.dp))
            }

            if (messages.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("هلا بيك 👋", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text("اسألني أي سؤال، وأجاوبك باللهجة العراقية.", color = Color(0xFF9AA4B2), textAlign = TextAlign.Center)
                        Spacer(Modifier.height(6.dp))
                        Text("حتى تشتغل المحادثة، شغّل محرك النموذج من Termux أولاً.", color = Color(0xFF788494), fontSize = 12.sp, textAlign = TextAlign.Center)
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    reverseLayout = false,
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(messages) { msg ->
                        val isUser = msg.role == "user"
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = if (isUser) Arrangement.Start else Arrangement.End) {
                            Column(
                                Modifier.widthIn(max = 310.dp)
                                    .background(if (isUser) Color(0xFF202B3B) else Color(0xFF151922), RoundedCornerShape(16.dp))
                                    .padding(13.dp)
                            ) {
                                Text(if (isUser) "إنت" else "المساعد", color = Color(0xFF91B8FF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Spacer(Modifier.height(5.dp))
                                Text(msg.content, color = Color.White, fontSize = 15.sp)
                            }
                        }
                    }
                    if (busy) item { Text("دا أفكر...", color = Color(0xFF9AA4B2), fontSize = 13.sp) }
                }
            }

            Row(
                Modifier.fillMaxWidth().background(Color(0xFF151922), RoundedCornerShape(20.dp)).padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier.weight(1f).padding(horizontal = 10.dp, vertical = 9.dp),
                    textStyle = TextStyle(color = Color.White, fontSize = 15.sp),
                    decorationBox = { inner ->
                        if (input.isEmpty()) Text("اكتب رسالتك هنا...", color = Color(0xFF7D8795), fontSize = 14.sp)
                        inner()
                    }
                )
                Button(
                    enabled = input.isNotBlank() && !busy,
                    onClick = {
                        val question = input.trim()
                        input = ""
                        val updated = messages + ChatMessage("user", question)
                        messages = updated
                        busy = true
                        scope.launch {
                            val answer = askModel(serverUrl, updated)
                            messages = messages + ChatMessage("assistant", answer)
                            busy = false
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                ) { Text("إرسال") }
            }
            Spacer(Modifier.height(5.dp))
            Text("يعمل محلياً عند ربطه بمحرك Termux • البحث بالإنترنت غير مفعّل في هذه النسخة", color = Color(0xFF697586), fontSize = 10.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

private suspend fun askModel(endpoint: String, history: List<ChatMessage>): String = withContext(Dispatchers.IO) {
    try {
        val url = URL(endpoint)
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 120000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
        }
        val messagesJson = JSONArray().apply {
            put(JSONObject().put("role", "system").put("content", "أنت مساعد عراقي ذكي. أجب باللغة العربية وباللهجة العراقية الواضحة، وكن دقيقاً ومفيداً."))
            history.forEach { put(JSONObject().put("role", it.role).put("content", it.content)) }
        }
        val body = JSONObject().put("messages", messagesJson).put("temperature", 0.7).put("max_tokens", 1024).toString()
        connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        val stream = if (connection.responseCode in 200..299) connection.inputStream else connection.errorStream
        val response = stream.bufferedReader().use { it.readText() }
        connection.disconnect()
        val json = JSONObject(response)
        json.optJSONArray("choices")?.optJSONObject(0)?.optJSONObject("message")?.optString("content")
            ?: "ما كدرت أقرا جواب المحرك: $response"
    } catch (e: Exception) {
        "ما كدرت أتصل بمحرك الذكاء الاصطناعي. تأكد أن Termux شغّال وأن llama-server يعمل على العنوان المحدد.\nالتفاصيل: ${e.message}"
    }
}
