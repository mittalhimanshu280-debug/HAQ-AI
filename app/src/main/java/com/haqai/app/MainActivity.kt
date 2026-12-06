
package com.haqai.app

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.OpenableColumns
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.UUID
import kotlin.concurrent.thread

private const val API_URL = "https://haq-ai-v6-preview.onrender.com"
private const val PREFS_NAME = "haq_ai_storage"
private const val HISTORY_KEY = "chat_history"

data class LanguageOption(val name: String, val code: String)
data class ChatMessage(val role: String, val message: String)

data class ChatConversation(
    val id: String,
    val title: String,
    val updatedAt: Long,
    val messages: List<ChatMessage>
)

val languages = listOf(
    LanguageOption("English", "en-US"),
    LanguageOption("Hindi", "hi-IN"),
    LanguageOption("Punjabi", "pa-IN"),
    LanguageOption("Urdu", "ur-PK"),
    LanguageOption("Bengali", "bn-IN"),
    LanguageOption("Tamil", "ta-IN"),
    LanguageOption("Telugu", "te-IN"),
    LanguageOption("Marathi", "mr-IN"),
    LanguageOption("Gujarati", "gu-IN"),
    LanguageOption("Kannada", "kn-IN"),
    LanguageOption("Malayalam", "ml-IN"),
    LanguageOption("Odia", "or-IN"),
    LanguageOption("Assamese", "as-IN"),
    LanguageOption("Nepali", "ne-NP"),
    LanguageOption("Sanskrit", "sa-IN"),
    LanguageOption("Arabic", "ar-SA"),
    LanguageOption("French", "fr-FR"),
    LanguageOption("Spanish", "es-ES"),
    LanguageOption("German", "de-DE"),
    LanguageOption("Italian", "it-IT"),
    LanguageOption("Portuguese", "pt-PT"),
    LanguageOption("Russian", "ru-RU"),
    LanguageOption("Chinese", "zh-CN"),
    LanguageOption("Japanese", "ja-JP"),
    LanguageOption("Korean", "ko-KR"),
    LanguageOption("Indonesian", "id-ID"),
    LanguageOption("Malay", "ms-MY"),
    LanguageOption("Thai", "th-TH"),
    LanguageOption("Vietnamese", "vi-VN"),
    LanguageOption("Turkish", "tr-TR"),
    LanguageOption("Dutch", "nl-NL"),
    LanguageOption("Greek", "el-GR"),
    LanguageOption("Hebrew", "he-IL"),
    LanguageOption("Persian", "fa-IR"),
    LanguageOption("Swahili", "sw-KE"),
    LanguageOption("Polish", "pl-PL"),
    LanguageOption("Ukrainian", "uk-UA"),
    LanguageOption("Romanian", "ro-RO"),
    LanguageOption("Hungarian", "hu-HU"),
    LanguageOption("Czech", "cs-CZ"),
    LanguageOption("Slovak", "sk-SK"),
    LanguageOption("Swedish", "sv-SE"),
    LanguageOption("Norwegian", "no-NO"),
    LanguageOption("Danish", "da-DK"),
    LanguageOption("Finnish", "fi-FI"),
    LanguageOption("Filipino", "fil-PH"),
    LanguageOption("Afrikaans", "af-ZA"),
    LanguageOption("Albanian", "sq-AL"),
    LanguageOption("Amharic", "am-ET"),
    LanguageOption("Armenian", "hy-AM"),
    LanguageOption("Azerbaijani", "az-AZ"),
    LanguageOption("Basque", "eu-ES"),
    LanguageOption("Belarusian", "be-BY"),
    LanguageOption("Bosnian", "bs-BA"),
    LanguageOption("Bulgarian", "bg-BG"),
    LanguageOption("Burmese", "my-MM"),
    LanguageOption("Catalan", "ca-ES"),
    LanguageOption("Croatian", "hr-HR"),
    LanguageOption("Estonian", "et-EE"),
    LanguageOption("Georgian", "ka-GE"),
    LanguageOption("Haitian Creole", "ht-HT"),
    LanguageOption("Icelandic", "is-IS"),
    LanguageOption("Irish", "ga-IE"),
    LanguageOption("Kazakh", "kk-KZ"),
    LanguageOption("Khmer", "km-KH"),
    LanguageOption("Kyrgyz", "ky-KG"),
    LanguageOption("Lao", "lo-LA"),
    LanguageOption("Latvian", "lv-LV"),
    LanguageOption("Lithuanian", "lt-LT"),
    LanguageOption("Macedonian", "mk-MK"),
    LanguageOption("Mongolian", "mn-MN"),
    LanguageOption("Pashto", "ps-AF"),
    LanguageOption("Serbian", "sr-RS"),
    LanguageOption("Sinhala", "si-LK"),
    LanguageOption("Slovenian", "sl-SI"),
    LanguageOption("Somali", "so-SO"),
    LanguageOption("Tajik", "tg-TJ"),
    LanguageOption("Uzbek", "uz-UZ"),
    LanguageOption("Welsh", "cy-GB"),
    LanguageOption("Yoruba", "yo-NG"),
    LanguageOption("Zulu", "zu-ZA"),
    LanguageOption("Hausa", "ha-NG"),
    LanguageOption("Javanese", "jv-ID"),
    LanguageOption("Sundanese", "su-ID"),
    LanguageOption("Maithili", "mai-IN"),
    LanguageOption("Konkani", "kok-IN"),
    LanguageOption("Dogri", "doi-IN"),
    LanguageOption("Kashmiri", "ks-IN"),
    LanguageOption("Manipuri", "mni-IN"),
    LanguageOption("Santali", "sat-IN"),
    LanguageOption("Sindhi", "sd-IN"),
    LanguageOption("Tibetan", "bo-CN"),
    LanguageOption("Luxembourgish", "lb-LU"),
    LanguageOption("Malagasy", "mg-MG"),
    LanguageOption("Maltese", "mt-MT"),
    LanguageOption("Maori", "mi-NZ"),
    LanguageOption("Quechua", "qu-PE"),
    LanguageOption("Shona", "sn-ZW"),
    LanguageOption("Tatar", "tt-RU"),
    LanguageOption("Turkmen", "tk-TM"),
    LanguageOption("Uyghur", "ug-CN"),
    LanguageOption("Xhosa", "xh-ZA"),
    LanguageOption("Bhojpuri", "bho-IN"),
    LanguageOption("Chichewa", "ny-MW"),
    LanguageOption("Corsican", "co-FR"),
    LanguageOption("Esperanto", "eo"),
    LanguageOption("Frisian", "fy-NL"),
    LanguageOption("Galician", "gl-ES"),
    LanguageOption("Guarani", "gn-PY"),
    LanguageOption("Hmong", "hmn"),
    LanguageOption("Igbo", "ig-NG"),
    LanguageOption("Kinyarwanda", "rw-RW"),
    LanguageOption("Lingala", "ln-CD"),
    LanguageOption("Luganda", "lg-UG"),
    LanguageOption("Oromo", "om-ET"),
    LanguageOption("Samoan", "sm-WS"),
    LanguageOption("Sesotho", "st-ZA"),
    LanguageOption("Tigrinya", "ti-ET"),
    LanguageOption("Wolof", "wo-SN")
)

fun loadChatHistory(context: Context): List<ChatConversation> {
    return try {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val array = JSONArray(prefs.getString(HISTORY_KEY, "[]") ?: "[]")
        val result = mutableListOf<ChatConversation>()

        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            val messageArray = item.optJSONArray("messages") ?: JSONArray()
            val messages = mutableListOf<ChatMessage>()

            for (j in 0 until messageArray.length()) {
                val message = messageArray.getJSONObject(j)
                messages.add(
                    ChatMessage(
                        message.optString("role"),
                        message.optString("message")
                    )
                )
            }

            result.add(
                ChatConversation(
                    id = item.optString("id"),
                    title = item.optString("title", "New Chat"),
                    updatedAt = item.optLong("updatedAt"),
                    messages = messages
                )
            )
        }

        result.sortedByDescending { it.updatedAt }
    } catch (_: Exception) {
        emptyList()
    }
}

fun saveChatHistory(context: Context, conversations: List<ChatConversation>) {
    try {
        val array = JSONArray()

        conversations.forEach { conversation ->
            val item = JSONObject()
            item.put("id", conversation.id)
            item.put("title", conversation.title)
            item.put("updatedAt", conversation.updatedAt)

            val messageArray = JSONArray()
            conversation.messages.forEach { message ->
                val messageObject = JSONObject()
                messageObject.put("role", message.role)
                messageObject.put("message", message.message)
                messageArray.put(messageObject)
            }

            item.put("messages", messageArray)
            array.put(item)
        }

        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(HISTORY_KEY, array.toString())
            .apply()
    } catch (_: Exception) {
    }
}

fun callHAQAI(
    endpoint: String,
    body: JSONObject,
    resultKey: String,
    callback: (String) -> Unit
) {
    thread {
        var connection: HttpURLConnection? = null

        val result = try {
            connection = URL(API_URL + endpoint)
                .openConnection() as HttpURLConnection

            connection.requestMethod = "POST"
            connection.connectTimeout = 30000
            connection.readTimeout = 210000
            connection.doOutput = true

            connection.setRequestProperty(
                "Content-Type",
                "application/json; charset=UTF-8"
            )
            connection.setRequestProperty("Accept", "application/json")

            connection.outputStream.use { output ->
                output.write(body.toString().toByteArray(Charsets.UTF_8))
            }

            val status = connection.responseCode
            val stream = if (status in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val rawResponse = stream?.bufferedReader()?.use {
                it.readText()
            } ?: ""

            val json = try {
                JSONObject(rawResponse)
            } catch (_: Exception) {
                null
            }

            if (json != null) {
                val answer = json.optString(resultKey, "")
                if (answer.isNotBlank()) {
                    answer
                } else {
                    val error = json.optString("error", "")
                    if (error.isNotBlank()) {
                        "Server error: $error"
                    } else {
                        "Server returned an empty response. HTTP $status"
                    }
                }
            } else {
                "Server error (HTTP $status). " +
                    rawResponse.replace(Regex("<[^>]*>"), " ")
                        .replace(Regex("\\s+"), " ").take(250)
            }
        } catch (e: Exception) {
            "Connection error: ${e.message ?: "Check internet connection."}"
        } finally {
            connection?.disconnect()
        }

        Handler(Looper.getMainLooper()).post {
            callback(result)
        }
    }
}

 // Live Web Search API
fun callHAQSearch(
    query: String,
    language: String,
    callback: (String, List<Pair<String, String>>) -> Unit
) {
    thread {
        var connection: HttpURLConnection? = null
        var answer = ""
        val sources = mutableListOf<Pair<String, String>>()

        try {
            connection = URL("$API_URL/search")
                .openConnection() as HttpURLConnection

            connection.requestMethod = "POST"
            connection.connectTimeout = 30000
            connection.readTimeout = 210000
            connection.doOutput = true

            connection.setRequestProperty(
                "Content-Type",
                "application/json; charset=UTF-8"
            )
            connection.setRequestProperty("Accept", "application/json")

            val body = JSONObject().apply {
                put("query", query)
                put("language", language)
            }

            connection.outputStream.use { output ->
                output.write(body.toString().toByteArray(Charsets.UTF_8))
            }

            val status = connection.responseCode
            val contentType = connection.contentType ?: "Unknown"

            val raw = try {
                val stream = if (status in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }

                stream?.bufferedReader()?.use { it.readText() } ?: ""
            } catch (_: Exception) {
                connection.errorStream?.bufferedReader()?.use {
                    it.readText()
                } ?: ""
            }

            val json = try {
                if (raw.trimStart().startsWith("{")) {
                    JSONObject(raw)
                } else {
                    null
                }
            } catch (_: Exception) {
                null
            }

            if (json == null) {
                val preview = raw
                    .replace(Regex("<[^>]*>"), " ")
                    .replace(Regex("\\s+"), " ")
                    .take(250)

                answer = "Server returned HTML/non-JSON response.\n" +
                    "HTTP Status: $status\n" +
                    "Content-Type: $contentType\n" +
                    "Details: $preview"
            } else {
                answer = json.optString("answer", "")

                val array = json.optJSONArray("sources")
                    ?: JSONArray()

                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val title = item.optString("title", "Source")
                    val url = item.optString("url", "")

                    if (url.startsWith("https://") ||
                        url.startsWith("http://")) {
                        sources.add(title to url)
                    }
                }

                if (answer.isBlank()) {
                    answer = json.optString(
                        "error",
                        "Search failed. HTTP $status"
                    )
                }
            }

        } catch (e: Exception) {
            answer = "Live Search connection error: " +
                (e.message ?: "Please check your internet.")
        } finally {
            connection?.disconnect()
        }

        Handler(Looper.getMainLooper()).post {
            callback(answer, sources)
        }
    }
}


fun getFileName(context: Context, uri: Uri): String {
    var name = "selected_file"

    try {
        context.contentResolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) name = cursor.getString(index) ?: name
            }
        }
    } catch (_: Exception) {
    }

    return name
}

fun uploadFileToHAQAI(
    context: Context,
    uri: Uri,
    language: String,
    task: String,
    question: String,
    callback: (String) -> Unit
) {
    thread {
        var connection: HttpURLConnection? = null

        val result = try {
            val resolver = context.contentResolver
            val mimeType = resolver.getType(uri)
                ?: "application/octet-stream"

            val allowed = listOf(
                "image/jpeg",
                "image/png",
                "image/webp",
                "application/pdf"
            )

            if (mimeType !in allowed) {
                throw Exception("Only JPG, PNG, WEBP and PDF files are supported.")
            }

            val fileBytes = resolver.openInputStream(uri)?.use {
                it.readBytes()
            } ?: throw Exception("Unable to read selected file.")

            if (fileBytes.isEmpty()) {
                throw Exception("Selected file is empty.")
            }

            if (fileBytes.size > 10 * 1024 * 1024) {
                throw Exception("File must be smaller than 10 MB.")
            }

            val boundary = "HAQAI${UUID.randomUUID()}"
            val filename = getFileName(context, uri)
                .replace("\"", "")

            connection = URL("$API_URL/analyze-file")
                .openConnection() as HttpURLConnection

            connection.requestMethod = "POST"
            connection.connectTimeout = 30000
            connection.readTimeout = 210000
            connection.doOutput = true

            connection.setRequestProperty(
                "Content-Type",
                "multipart/form-data; boundary=$boundary"
            )
            connection.setRequestProperty("Accept", "application/json")

            connection.outputStream.use { output ->
                fun writeField(name: String, value: String) {
                    output.write(
                        "--$boundary\r\n".toByteArray(Charsets.UTF_8)
                    )
                    output.write(
                        "Content-Disposition: form-data; name=\"$name\"\r\n\r\n"
                            .toByteArray(Charsets.UTF_8)
                    )
                    output.write(value.toByteArray(Charsets.UTF_8))
                    output.write("\r\n".toByteArray(Charsets.UTF_8))
                }

                writeField("language", language)
                writeField("task", task)
                writeField("question", question)

                output.write(
                    "--$boundary\r\n".toByteArray(Charsets.UTF_8)
                )
                output.write(
                    "Content-Disposition: form-data; name=\"file\"; filename=\"$filename\"\r\n"
                        .toByteArray(Charsets.UTF_8)
                )
                output.write(
                    "Content-Type: $mimeType\r\n\r\n"
                        .toByteArray(Charsets.UTF_8)
                )
                output.write(fileBytes)
                output.write("\r\n".toByteArray(Charsets.UTF_8))
                output.write("--$boundary--\r\n".toByteArray(Charsets.UTF_8))
            }

            val status = connection.responseCode
            val stream = if (status in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }

            val raw = stream?.bufferedReader()?.use { it.readText() } ?: ""
            val json = JSONObject(raw)
            val answer = json.optString("answer", "")

            if (status in 200..299 && answer.isNotBlank()) {
                answer
            } else {
                json.optString("error").ifBlank {
                    "File analysis failed. HTTP $status"
                }
            }
        } catch (e: Exception) {
            "File upload error: ${e.message ?: "Please try again."}"
        } finally {
            connection?.disconnect()
        }

        Handler(Looper.getMainLooper()).post {
            callback(result)
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            MaterialTheme {
                HAQAIApp()
            }
        }
    }
}

@Composable
fun HAQAIApp() {
    val context = LocalContext.current

    val conversations = remember {
        mutableStateListOf<ChatConversation>().apply {
            addAll(loadChatHistory(context))
        }
    }

    var screen by remember { mutableStateOf("home") }
    var selectedLanguage by remember { mutableStateOf(languages[1]) }
    var activeConversationId by remember { mutableStateOf<String?>(null) }

    fun createNewChat() {
        val conversation = ChatConversation(
            id = UUID.randomUUID().toString(),
            title = "New Chat",
            updatedAt = System.currentTimeMillis(),
            messages = listOf(
                ChatMessage(
                    "assistant",
                    "Hello! I am HAQ AI. Ask me anything."
                )
            )
        )

        conversations.add(0, conversation)
        activeConversationId = conversation.id
        saveChatHistory(context, conversations)
        screen = "chat"
    }

    fun updateConversation(id: String, messages: List<ChatMessage>) {
        val index = conversations.indexOfFirst { it.id == id }

        if (index >= 0) {
            val firstQuestion = messages.firstOrNull {
                it.role == "user"
            }?.message

            val title = firstQuestion
                ?.replace(Regex("\\s+"), " ")
                ?.take(35)
                ?.ifBlank { "New Chat" }
                ?: conversations[index].title

            conversations[index] = conversations[index].copy(
                title = title,
                updatedAt = System.currentTimeMillis(),
                messages = messages.toList()
            )

            val sorted = conversations.sortedByDescending { it.updatedAt }
            conversations.clear()
            conversations.addAll(sorted)
            saveChatHistory(context, conversations)
        }
    }

    BackHandler(enabled = screen != "home") {
        screen = if (screen == "chat") "history" else "home"
    }

    when (screen) {
        "home" -> HomeScreen(
            language = selectedLanguage,
            onLanguage = { selectedLanguage = it },
            onChat = { createNewChat() },
            onComplaint = { screen = "complaint" },
            onHistory = { screen = "history" },
            onFileAI = { screen = "fileai" }
        )

        "chat" -> {
            val conversation = conversations.firstOrNull {
                it.id == activeConversationId
            }

            if (conversation != null) {
                ChatScreen(
                    language = selectedLanguage,
                    conversation = conversation,
                    onBack = { screen = "history" },
                    onNewChat = { createNewChat() },
                    onMessagesChanged = {
                        updateConversation(conversation.id, it)
                    }
                )
            } else {
                screen = "history"
            }
        }

        "history" -> HistoryScreen(
            conversations = conversations,
            onBack = { screen = "home" },
            onOpen = {
                activeConversationId = it
                screen = "chat"
            },
            onNewChat = { createNewChat() },
            onDelete = {
                conversations.removeAll { conversation ->
                    conversation.id == it
                }
                saveChatHistory(context, conversations)
            }
        )

        "complaint" -> ComplaintScreen(
            language = selectedLanguage,
            onBack = { screen = "home" }
        )

        "fileai" -> FileAIScreen(
            language = selectedLanguage,
            onBack = { screen = "home" }
        )
    }
}

@Composable
fun LanguageSelector(
    selected: LanguageOption,
    onSelect: (LanguageOption) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }

    OutlinedButton(
        onClick = {
            search = ""
            showDialog = true
        },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("🌍 ${selected.name} • Change language")
    }

    if (showDialog) {
        val filtered = languages.filter {
            it.name.contains(search, ignoreCase = true)
        }

        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Choose your language") },
            text = {
                Column {
                    OutlinedTextField(
                        value = search,
                        onValueChange = { search = it },
                        label = { Text("Search language") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    LazyColumn(modifier = Modifier.height(350.dp)) {
                        items(filtered) { language ->
                            Text(
                                text = language.name,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        onSelect(language)
                                        showDialog = false
                                    }
                                    .padding(14.dp)
                            )
                            HorizontalDivider()
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
fun HomeScreen(
    language: LanguageOption,
    onLanguage: (LanguageOption) -> Unit,
    onChat: () -> Unit,
    onComplaint: () -> Unit,
    onHistory: () -> Unit,
    onFileAI: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        Text("HAQ AI", style = MaterialTheme.typography.headlineLarge)

        Text(
            "Your Global AI Assistant",
            style = MaterialTheme.typography.titleMedium
        )

        LanguageSelector(language, onLanguage)

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("AI Assistant", style = MaterialTheme.typography.titleLarge)
                Text("Ask questions using text or voice. Turn on Live Search for web research.")

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onChat,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Talk to HAQ AI")
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Image & Document AI", style = MaterialTheme.typography.titleLarge)
                Text("Upload photos, bills and PDF documents. Ask AI to read, scan or explain them.")

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onFileAI,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open Image & PDF AI")
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Chat History", style = MaterialTheme.typography.titleLarge)
                Text("Open your previous conversations.")

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedButton(
                    onClick = onHistory,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("View Chat History")
                }
            }
        }

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("Complaint Generator", style = MaterialTheme.typography.titleLarge)
                Text("Create a professional complaint letter.")

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onComplaint,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Create Complaint")
                }
            }
        }

        Text("HAQ AI • Your Global AI Assistant")
    }
}

@Composable
fun HistoryScreen(
    conversations: List<ChatConversation>,
    onBack: () -> Unit,
    onOpen: (String) -> Unit,
    onNewChat: () -> Unit,
    onDelete: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onBack) {
                Text("← Home")
            }

            Text("Chat History", style = MaterialTheme.typography.titleLarge)
        }

        Button(
            onClick = onNewChat,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("+ New Chat")
        }

        Spacer(modifier = Modifier.height(12.dp))

        if (conversations.isEmpty()) {
            Text("No previous chats yet. Start a new conversation!")
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(conversations, key = { it.id }) { conversation ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                conversation.title,
                                style = MaterialTheme.typography.titleMedium
                            )

                            Text(
                                "${conversation.messages.count { it.role == "user" }} messages",
                                style = MaterialTheme.typography.bodySmall
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = { onOpen(conversation.id) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Open Chat")
                                }

                                OutlinedButton(
                                    onClick = { onDelete(conversation.id) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Delete")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatScreen(
    language: LanguageOption,
    conversation: ChatConversation,
    onBack: () -> Unit,
    onNewChat: () -> Unit,
    onMessagesChanged: (List<ChatMessage>) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val uriHandler = LocalUriHandler.current

    var question by remember(conversation.id) { mutableStateOf("") }
    var loading by remember(conversation.id) { mutableStateOf(false) }
    var liveSearch by remember(conversation.id) { mutableStateOf(false) }

    val messages = remember(conversation.id) {
        mutableStateListOf<ChatMessage>().apply {
            addAll(conversation.messages)
        }
    }

    val tts = remember(context) {
        TextToSpeech(context, null)
    }

    DisposableEffect(tts) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()

            if (!spoken.isNullOrBlank()) question = spoken
        }
    }

    fun startVoice() {
        try {
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            intent.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.code)
            intent.putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE,
                language.code
            )
            intent.putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak now")
            voiceLauncher.launch(intent)
        } catch (_: Exception) {
            messages.add(
                ChatMessage("assistant", "Voice recognition is unavailable.")
            )
            onMessagesChanged(messages.toList())
        }
    }

    fun sendQuestion() {
        val text = question.trim()
        if (text.isEmpty() || loading) return

        messages.add(ChatMessage("user", text))
        onMessagesChanged(messages.toList())

        question = ""
        loading = true

        if (liveSearch) {
            callHAQSearch(text, language.name) { answer, sources ->
                val combined = buildString {
                    append(answer)

                    if (sources.isNotEmpty()) {
                        append("\n\n[[HAQ_SOURCES]]\n")
                        sources.forEach { source ->
                            append(source.first)
                            append("|||")
                            append(source.second)
                            append("\n")
                        }
                    }
                }

                messages.add(ChatMessage("assistant", combined))
                onMessagesChanged(messages.toList())
                loading = false

                try {
                    tts.language = Locale.forLanguageTag(language.code)
                    tts.speak(
                        answer,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "haq_search_answer"
                    )
                } catch (_: Exception) {
                }
            }
        } else {
            val body = JSONObject()
            body.put("question", text)
            body.put("language", language.name)

            callHAQAI("/ask", body, "answer") { answer ->
                messages.add(ChatMessage("assistant", answer))
                onMessagesChanged(messages.toList())
                loading = false

                try {
                    tts.language = Locale.forLanguageTag(language.code)
                    tts.speak(
                        answer,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "haq_answer"
                    )
                } catch (_: Exception) {
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onBack) {
                Text("← History")
            }

            Text("HAQ AI Chat", style = MaterialTheme.typography.titleLarge)

            TextButton(onClick = onNewChat) {
                Text("+ New")
            }
        }

        Text("Language: ${language.name}")

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    "🌐 Live Web Search",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    if (liveSearch) "Internet search enabled" else "Normal AI chat",
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Switch(
                checked = liveSearch,
                onCheckedChange = { liveSearch = it },
                enabled = !loading
            )
        }

        HorizontalDivider()

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages) { message ->
                val parts = message.message.split(
                    "\n\n[[HAQ_SOURCES]]\n",
                    limit = 2
                )

                val mainText = parts.first()
                val sourceLines = if (parts.size > 1) {
                    parts[1].lines().filter { it.contains("|||") }
                } else {
                    emptyList()
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            if (message.role == "user") "You" else "HAQ AI",
                            style = MaterialTheme.typography.labelLarge
                        )

                        Text(mainText)

                        if (sourceLines.isNotEmpty()) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 8.dp)
                            )

                            Text(
                                "Web Sources",
                                style = MaterialTheme.typography.titleSmall
                            )

                            sourceLines.forEach { line ->
                                val sourceParts = line.split("|||", limit = 2)

                                if (sourceParts.size == 2) {
                                    val title = sourceParts[0]
                                    val url = sourceParts[1]

                                    Text(
                                        "🔗 $title",
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                try {
                                                    uriHandler.openUri(url)
                                                } catch (_: Exception) {
                                                }
                                            }
                                            .padding(vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        if (message.role == "assistant") {
                            TextButton(
                                onClick = {
                                    clipboard.setText(
                                        AnnotatedString(message.message)
                                    )
                                }
                            ) {
                                Text("Copy")
                            }
                        }
                    }
                }
            }

            if (loading) {
                item {
                    CircularProgressIndicator()
                    Text(
                        if (liveSearch) {
                            "Searching the web and preparing your answer..."
                        } else {
                            "HAQ AI is thinking..."
                        }
                    )
                }
            }
        }

        OutlinedTextField(
            value = question,
            onValueChange = { question = it },
            label = {
                Text(
                    if (liveSearch) {
                        "Search anything on the internet"
                    } else {
                        "Write your question"
                    }
                )
            },
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { startVoice() },
                modifier = Modifier.weight(1f)
            ) {
                Text("🎤 Speak")
            }

            Button(
                onClick = { sendQuestion() },
                modifier = Modifier.weight(1f),
                enabled = !loading && question.isNotBlank()
            ) {
                Text(if (liveSearch) "🔎 Search" else "Send")
            }
        }
    }
}

@Composable
fun FileAIScreen(
    language: LanguageOption,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var selectedName by remember { mutableStateOf("") }
    var selectedTask by remember { mutableStateOf("analyze") }
    var question by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    val filePicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            selectedName = getFileName(context, uri)
            answer = ""
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("← Home")
        }

        Text(
            "Image & Document AI",
            style = MaterialTheme.typography.headlineMedium
        )

        Text("Language: ${language.name}")

        Text(
            "Select a photo or PDF. Maximum file size: 10 MB.",
            style = MaterialTheme.typography.bodyMedium
        )

        Button(
            onClick = {
                filePicker.launch(
                    arrayOf(
                        "image/jpeg",
                        "image/png",
                        "image/webp",
                        "application/pdf"
                    )
                )
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !loading
        ) {
            Text("📁 Choose Image or PDF")
        }

        if (selectedName.isNotBlank()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Selected file", style = MaterialTheme.typography.titleMedium)
                    Text(selectedName)
                }
            }
        }

        Text("What should HAQ AI do?", style = MaterialTheme.typography.titleMedium)

        listOf(
            "analyze" to "Understand Image / Document",
            "scan" to "Scan Bill / Invoice",
            "summarize" to "Summarize PDF",
            "ask" to "Ask Questions About File"
        ).forEach { option ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { selectedTask = option.first }
                    .padding(vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                RadioButton(
                    selected = selectedTask == option.first,
                    onClick = { selectedTask = option.first }
                )
                Text(option.second, modifier = Modifier.padding(top = 12.dp))
            }
        }

        if (selectedTask == "ask") {
            OutlinedTextField(
                value = question,
                onValueChange = { question = it },
                label = { Text("What do you want to know about this file?") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3
            )
        }

        Button(
            onClick = {
                val uri = selectedUri

                if (uri != null && !loading &&
                    (selectedTask != "ask" || question.isNotBlank())
                ) {
                    loading = true
                    answer = ""

                    uploadFileToHAQAI(
                        context = context,
                        uri = uri,
                        language = language.name,
                        task = selectedTask,
                        question = question
                    ) {
                        answer = it
                        loading = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = selectedUri != null &&
                !loading &&
                (selectedTask != "ask" || question.isNotBlank())
        ) {
            Text("✨ Start AI Analysis")
        }

        if (loading) {
            CircularProgressIndicator()
            Text("HAQ AI is reading your file. Please wait...")
        }

        if (answer.isNotBlank()) {
            HorizontalDivider()

            Text(
                "HAQ AI Result",
                style = MaterialTheme.typography.titleLarge
            )

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(answer)
                }
            }

            Button(
                onClick = {
                    clipboard.setText(AnnotatedString(answer))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("📋 Copy Result")
            }

            OutlinedButton(
                onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, answer)
                    }

                    context.startActivity(
                        Intent.createChooser(shareIntent, "Share AI result")
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("📤 Share Result")
            }
        }
    }
}

@Composable
fun ComplaintScreen(
    language: LanguageOption,
    onBack: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val context = LocalContext.current

    var company by remember { mutableStateOf("") }
    var problem by remember { mutableStateOf("") }
    var complaint by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        TextButton(onClick = onBack) {
            Text("← Back")
        }

        Text(
            "Complaint Generator",
            style = MaterialTheme.typography.headlineMedium
        )

        Text("Selected language: ${language.name}")

        OutlinedTextField(
            value = company,
            onValueChange = { company = it },
            label = { Text("Company name") },
            modifier = Modifier.fillMaxWidth()
        )

        OutlinedTextField(
            value = problem,
            onValueChange = { problem = it },
            label = { Text("Describe your problem") },
            modifier = Modifier.fillMaxWidth(),
            minLines = 4
        )

        Button(
            onClick = {
                if (problem.isNotBlank() && !loading) {
                    loading = true
                    complaint = ""

                    val body = JSONObject()
                    body.put("company", company)
                    body.put("problem", problem)
                    body.put("language", language.name)

                    callHAQAI("/complaint", body, "complaint") {
                        complaint = it
                        loading = false
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = problem.isNotBlank() && !loading
        ) {
            Text("Generate Complaint")
        }

        if (loading) {
            CircularProgressIndicator()
            Text("Preparing your complaint...")
        }

        if (complaint.isNotBlank()) {
            HorizontalDivider()

            Text(
                "Your Complaint Letter",
                style = MaterialTheme.typography.titleLarge
            )

            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(complaint)
                }
            }

            Button(
                onClick = {
                    clipboard.setText(AnnotatedString(complaint))
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("📋 Copy Complaint")
            }

            OutlinedButton(
                onClick = {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_TEXT, complaint)
                    }

                    context.startActivity(
                        Intent.createChooser(shareIntent, "Share your complaint")
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("📤 Share Complaint")
            }
        }
    }
}
