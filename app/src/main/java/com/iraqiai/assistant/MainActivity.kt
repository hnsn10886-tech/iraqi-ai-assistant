
package com.iraqiai.assistant

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import java.util.zip.ZipInputStream

// PDFBox Android
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper

private data class ChatAttachment(
    val name: String,
    val mimeType: String,
    val textContent: String? = null,
    val imageData: String? = null
)

private data class ChatMessage(
    val role: String,
    val content: String,
    val images: List<String> = emptyList()
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { IraqiAIApp() }
    }
}

@Composable
private fun IraqiAIApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()

    var messages by remember { mutableStateOf(listOf<ChatMessage>()) }
    var input by remember { mutableStateOf("") }
    var attachments by remember { mutableStateOf(listOf<ChatAttachment>()) }
    var serverUrl by remember {
        mutableStateOf("http://127.0.0.1:8080/v1/chat/completions")
    }
    var busy by remember { mutableStateOf(false) }
    var loadingFiles by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var attachmentError by remember { mutableStateOf("") }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        if (uris.isNotEmpty()) {
            loadingFiles = true
            attachmentError = ""

            scope.launch {
                val results = withContext(Dispatchers.IO) {
                    uris.mapNotNull { uri ->
                        try {
                            readAttachment(context, uri)
                        } catch (e: Exception) {
                            null
                        }
                    }
                }

                attachments = attachments + results
                loadingFiles = false

                if (results.size < uris.size) {
                    attachmentError = "تعذر فتح بعض الملفات. تأكد من نوع الملف وحجمه."
                }
            }
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Color(0xFF090B10),
            surface = Color(0xFF151922),
            primary = Color(0xFF75A7FF)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF090B10))
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "المساعد العراقي AI",
                        color = Color.White,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "مساعدك المحلي • إصدار 1.0",
                        color = Color(0xFF9AA4B2),
                        fontSize = 12.sp
                    )
                }

                TextButton(onClick = { showSettings = !showSettings }) {
                    Text("الإعدادات")
                }
            }

            if (showSettings) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(
                            Color(0xFF151922),
                            RoundedCornerShape(14.dp)
                        )
                        .padding(12.dp)
                ) {
                    Text("رابط محرك الذكاء الاصطناعي", color = Color.White)
                    Spacer(Modifier.height(8.dp))

                    BasicTextField(
                        value = serverUrl,
                        onValueChange = { serverUrl = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Color(0xFF222936),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(10.dp),
                        textStyle = TextStyle(
                            color = Color.White,
                            fontSize = 13.sp
                        )
                    )

                    Text(
                        "الافتراضي: http://127.0.0.1:8080/v1/chat/completions",
                        color = Color(0xFF9AA4B2),
                        fontSize = 11.sp
                    )
                }
                Spacer(Modifier.height(10.dp))
            }

            if (messages.isEmpty()) {
                Box(
                    Modifier.weight(1f).fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            "هلا بيك 👋",
                            color = Color.White,
                            fontSize = 27.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "اسألني أي سؤال، وأجاوبك باللهجة العراقية.",
                            color = Color(0xFF9AA4B2),
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "تگدر هم ترفق صور وملفات للمحادثة.",
                            color = Color(0xFF788494),
                            fontSize = 12.sp
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(messages) { msg ->
                        val isUser = msg.role == "user"

                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = if (isUser) {
                                Arrangement.Start
                            } else {
                                Arrangement.End
                            }
                        ) {
                            Column(
                                Modifier
                                    .widthIn(max = 310.dp)
                                    .background(
                                        if (isUser) Color(0xFF202B3B)
                                        else Color(0xFF151922),
                                        RoundedCornerShape(16.dp)
                                    )
                                    .padding(13.dp)
                            ) {
                                Text(
                                    if (isUser) "إنت" else "المساعد",
                                    color = Color(0xFF91B8FF),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(5.dp))
                                Text(
                                    msg.content,
                                    color = Color.White,
                                    fontSize = 15.sp
                                )
                                if (msg.images.isNotEmpty()) {
                                    Spacer(Modifier.height(5.dp))
                                    Text(
                                        "📷 ${msg.images.size} صورة مرفقة",
                                        color = Color(0xFF9AA4B2),
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }

                    if (busy) {
                        item {
                            Text(
                                "دا أفكر...",
                                color = Color(0xFF9AA4B2),
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            if (attachments.isNotEmpty()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(
                            Color(0xFF151922),
                            RoundedCornerShape(12.dp)
                        )
                        .padding(8.dp)
                ) {
                    Text(
                        "المرفقات (${attachments.size})",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    attachments.forEachIndexed { index, file ->
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "📎 ${file.name}",
                                color = Color(0xFFB8C5D6),
                                fontSize = 12.sp,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(
                                onClick = {
                                    attachments = attachments.filterIndexed { i, _ ->
                                        i != index
                                    }
                                }
                            ) {
                                Text("حذف", color = Color(0xFFFF8585))
                            }
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }

            if (attachmentError.isNotBlank()) {
                Text(
                    attachmentError,
                    color = Color(0xFFFF8585),
                    fontSize = 11.sp
                )
            }

            if (loadingFiles) {
                Text(
                    "دا أقرأ الملفات...",
                    color = Color(0xFF9AA4B2),
                    fontSize = 12.sp
                )
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .background(
                        Color(0xFF151922),
                        RoundedCornerShape(20.dp)
                    )
                    .padding(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    enabled = !busy && !loadingFiles,
                    onClick = {
                        filePicker.launch(arrayOf("*/*"))
                    }
                ) {
                    Text("📎", fontSize = 22.sp)
                }

                BasicTextField(
                    value = input,
                    onValueChange = { input = it },
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp, vertical = 9.dp),
                    textStyle = TextStyle(
                        color = Color.White,
                        fontSize = 15.sp
                    ),
                    decorationBox = { inner ->
                        if (input.isEmpty()) {
                            Text(
                                "اكتب رسالتك هنا...",
                                color = Color(0xFF7D8795),
                                fontSize = 14.sp
                            )
                        }
                        inner()
                    }
                )

                Button(
                    enabled = (input.isNotBlank() || attachments.isNotEmpty())
                            && !busy && !loadingFiles,
                    onClick = {
                        val question = input.trim()
                        val selectedFiles = attachments

                        val fileText = selectedFiles
                            .filter { !it.textContent.isNullOrBlank() }
                            .joinToString("\n\n") {
                                "\n--- محتوى الملف: ${it.name} ---\n${it.textContent}"
                            }

                        val imageData = selectedFiles
                            .mapNotNull { it.imageData }

                        val displayText = buildString {
                            append(question.ifBlank { "افحص المرفقات وأخبرني بمحتواها." })

                            if (selectedFiles.isNotEmpty()) {
                                append("\n\nالمرفقات: ")
                                append(selectedFiles.joinToString { it.name })
                            }

                            if (fileText.isNotBlank()) {
                                append("\n\n")
                                append(fileText)
                            }
                        }

                        val updated = messages + ChatMessage(
                            role = "user",
                            content = displayText,
                            images = imageData
                        )

                        messages = updated
                        input = ""
                        attachments = emptyList()
                        busy = true

                        scope.launch {
                            val answer = askModel(serverUrl, updated)
                            messages = messages + ChatMessage("assistant", answer)
                            busy = false
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(
                        horizontal = 16.dp,
                        vertical = 10.dp
                    )
                ) {
                    Text("إرسال")
                }
            }

            Spacer(Modifier.height(5.dp))

            Text(
                "يعمل محلياً عند ربطه بمحرك Termux",
                color = Color(0xFF697586),
                fontSize = 10.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun readAttachment(
    context: Context,
    uri: Uri
): ChatAttachment {
    val resolver = context.contentResolver
    val mime = resolver.getType(uri) ?: "application/octet-stream"

    val name = resolver.query(uri, null, null, null, null)?.use { cursor ->
        val index = cursor.getColumnIndex(
            android.provider.OpenableColumns.DISPLAY_NAME
        )
        if (cursor.moveToFirst() && index >= 0) cursor.getString(index)
        else "ملف مرفق"
    } ?: "ملف مرفق"

    // Images
    if (mime.startsWith("image/")) {
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw Exception("تعذر قراءة الصورة")

        require(bytes.size <= 15 * 1024 * 1024) {
            "حجم الصورة أكبر من 15 ميغابايت"
        }

        val encoded = Base64.encodeToString(bytes, Base64.NO_WRAP)

        return ChatAttachment(
            name = name,
            mimeType = mime,
            imageData = "data:$mime;base64,$encoded"
        )
    }

    val lowerName = name.lowercase()

    // PDF
    if (mime == "application/pdf" || lowerName.endsWith(".pdf")) {
        PDFBoxResourceLoader.init(context.applicationContext)

        val text = resolver.openInputStream(uri)?.use { stream ->
            PDDocument.load(stream).use { document ->
                PDFTextStripper().getText(document)
            }
        } ?: throw Exception("تعذر قراءة PDF")

        return ChatAttachment(
            name = name,
            mimeType = mime,
            textContent = text
        )
    }

    // DOCX
    if (
        lowerName.endsWith(".docx") ||
        mime.contains("wordprocessingml")
    ) {
        val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
            ?: throw Exception("تعذر قراءة DOCX")

        val documentText = ZipInputStream(bytes.inputStream()).use { zip ->
            var result = ""

            while (true) {
                val entry = zip.nextEntry ?: break

                if (entry.name == "word/document.xml") {
                    val xml = zip.readBytes().toString(Charsets.UTF_8)
                    result = xml
                        .replace(Regex("</w:p>"), "\n")
                        .replace(Regex("<w:tab[^>]*/>"), "\t")
                        .replace(Regex("<[^>]+>"), "")
                        .replace("&amp;", "&")
                        .replace("&lt;", "<")
                        .replace("&gt;", ">")
                        .replace("&quot;", "\"")
                        .replace("&apos;", "'")
                    break
                }
            }

            result
        }

        return ChatAttachment(
            name,
            mime,
            textContent = documentText
        )
    }

    // Text files
    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
        ?: throw Exception("تعذر قراءة الملف")

    require(bytes.size <= 1024 * 1024) {
        "الملف النصي أكبر من 1 ميغابايت"
    }

    val text = bytes.toString(Charsets.UTF_8)

    require(!text.contains('\u0000')) {
        "نوع الملف غير مدعوم كنص"
    }

    return ChatAttachment(
        name,
        mime,
        textContent = text
    )
}

private suspend fun askModel(
    endpoint: String,
    history: List<ChatMessage>
): String = withContext(Dispatchers.IO) {
    try {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15000
            readTimeout = 120000
            doOutput = true
            setRequestProperty("Content-Type", "application/json")
        }

        val messagesJson = JSONArray().apply {
            put(
                JSONObject()
                    .put("role", "system")
                    .put(
                        "content",
                        "أنت مساعد عراقي ذكي. أجب باللهجة العراقية الواضحة. " +
                                "إذا أُرسلت إليك صورة فحللها إذا كان النموذج يدعم الصور."
                    )
            )

            history.forEach { message ->
                val content: Any = if (
                    message.role == "user" && message.images.isNotEmpty()
                ) {
                    JSONArray().apply {
                        put(
                            JSONObject()
                                .put("type", "text")
                                .put("text", message.content)
                        )

                        message.images.forEach { image ->
                            put(
                                JSONObject()
                                    .put("type", "image_url")
                                    .put(
                                        "image_url",
                                        JSONObject().put("url", image)
                                    )
                            )
                        }
                    }
                } else {
                    message.content
                }

                put(
                    JSONObject()
                        .put("role", message.role)
                        .put("content", content)
                )
            }
        }

        val body = JSONObject()
            .put("messages", messagesJson)
            .put("temperature", 0.7)
            .put("max_tokens", 1024)
            .toString()

        connection.outputStream.use {
            it.write(body.toByteArray(Charsets.UTF_8))
        }

        val responseCode = connection.responseCode
        val stream = if (responseCode in 200..299) {
            connection.inputStream
        } else {
            connection.errorStream
        }

        val response = stream.bufferedReader().use { it.readText() }
        connection.disconnect()

        val json = JSONObject(response)

        json.optJSONArray("choices")
            ?.optJSONObject(0)
            ?.optJSONObject("message")
            ?.optString("content")
            ?: "المحرك رجّع استجابة غير مفهومة: $response"

    } catch (e: Exception) {
        "ما كدرت أتصل بمحرك الذكاء الاصطناعي. " +
                "تأكد أن Termux والمحرك يعملان.\nالتفاصيل: ${e.message}"
    }
}
