
package com.haqai.app

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlin.concurrent.thread

private const val API_URL = "https://haq-ai-1.onrender.com"

data class LanguageOption(val name: String, val code: String)
data class ChatMessage(val role: String, val message: String)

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
            connection.setRequestProperty(
                "Accept",
                "application/json"
            )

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
            } catch (e: Exception) {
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
                val preview = rawResponse
                    .replace(Regex("<[^>]*>"), " ")
                    .replace(Regex("\\s+"), " ")
                    .take(250)

                if (status !in 200..299) {
                    "Server error (HTTP $status). $preview"
                } else {
                    "Server returned a webpage instead of JSON. Please try again. $preview"
                }
            }
        } catch (e: Exception) {
            "Connection error: ${e.message ?: "Please check your internet connection."}"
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
    var screen by remember { mutableStateOf("home") }
    var selectedLanguage by remember { mutableStateOf(languages[1]) }

    BackHandler(enabled = screen != "home") {
        screen = "home"
    }

    when (screen) {
        "home" -> HomeScreen(
            language = selectedLanguage,
            onLanguage = { selectedLanguage = it },
            onChat = { screen = "chat" },
            onComplaint = { screen = "complaint" }
        )

        "chat" -> ChatScreen(
            language = selectedLanguage,
            onBack = { screen = "home" }
        )

        "complaint" -> ComplaintScreen(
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
    onComplaint: () -> Unit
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
            "Your Global Consumer Rights Assistant",
            style = MaterialTheme.typography.titleMedium
        )

        LanguageSelector(language, onLanguage)

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text("AI Assistant", style = MaterialTheme.typography.titleLarge)
                Text("Ask questions using text or voice.")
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
                Text(
                    "Complaint Generator",
                    style = MaterialTheme.typography.titleLarge
                )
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

        Text("HAQ AI • Consumer Rights Assistant")
    }
}

@Composable
fun ChatScreen(
    language: LanguageOption,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    var question by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }

    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                "assistant",
                "Hello! I am HAQ AI. Ask me about your consumer rights."
            )
        )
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

            if (!spoken.isNullOrBlank()) {
                question = spoken
            }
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
        } catch (e: Exception) {
            messages.add(
                ChatMessage("assistant", "Voice recognition is unavailable.")
            )
        }
    }

    fun sendQuestion() {
        val text = question.trim()
        if (text.isEmpty() || loading) return

        messages.add(ChatMessage("user", text))
        question = ""
        loading = true

        val body = JSONObject()
        body.put("question", text)
        body.put("language", language.name)

        callHAQAI("/ask", body, "answer") { answer ->
            messages.add(ChatMessage("assistant", answer))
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
                // Voice playback may not be supported for every language.
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            TextButton(onClick = onBack) {
                Text("← Back")
            }
            Text("HAQ AI Chat", style = MaterialTheme.typography.titleLarge)
        }

        Text("Language: ${language.name}")
        HorizontalDivider()

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages) { message ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            if (message.role == "user") "You" else "HAQ AI",
                            style = MaterialTheme.typography.labelLarge
                        )

                        Text(message.message)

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
                    Text("HAQ AI is thinking...")
                }
            }
        }

        OutlinedTextField(
            value = question,
            onValueChange = { question = it },
            label = { Text("Write your question") },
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
                Text("Send")
            }
        }
    }
}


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
                Text("Copy Complaint")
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
                        Intent.createChooser(
                            shareIntent,
                            "Share your complaint"
                        )
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("📤 Share Complaint")
            }
        }
    }
}

