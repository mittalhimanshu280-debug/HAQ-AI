
package com.haqai.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import kotlin.concurrent.thread

private val Green = Color(0xFF0B5D3B)
private val Cream = Color(0xFFF6F8F4)

data class ChatMessage(
    val role: String,
    val message: String
)

data class Feature(
    val id: String,
    val emoji: String,
    val hiTitle: String,
    val enTitle: String,
    val hiDesc: String,
    val enDesc: String,
    val phase: Int
)

val features = listOf(
    Feature("bill", "🧾", "बिल समझें", "Understand Bills",
        "बिजली, मोबाइल और शॉपिंग बिल की जाँच",
        "Electricity, mobile & shopping bills", 3),
    Feature("warranty", "🛡️", "वारंटी चेक", "Warranty Check",
        "वारंटी और गारंटी की स्थिति जानें",
        "Check warranty & guarantee status", 3),
    Feature("refund", "💰", "रिटर्न और रिफंड", "Return & Refund",
        "रिफंड पाने में मदद", "Help getting your refund", 3),
    Feature("complaint", "✍️", "शिकायत ड्राफ्ट", "Complaint Draft",
        "उपभोक्ता शिकायत तैयार करें",
        "Draft a consumer complaint", 4),
    Feature("track", "📅", "फॉलो-अप ट्रैक", "Follow-up Tracker",
        "शिकायत की स्थिति ट्रैक करें",
        "Track your complaint status", 5)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(primary = Green)) {
                HaqApp()
            }
        }
    }
}

@Composable
fun HaqApp() {
    var hindi by remember { mutableStateOf(true) }
    var screen by remember { mutableStateOf("home") }

    BackHandler(enabled = screen != "home") {
        screen = "home"
    }

    Surface(Modifier.fillMaxSize(), color = Cream) {
        when (screen) {
            "home" -> HomeScreen(hindi, { hindi = !hindi }) {
                screen = it
            }
            "voice" -> VoiceScreen(hindi) {
                screen = "home"
            }
            else -> features.firstOrNull { it.id == screen }?.let {
                FeatureScreen(it, hindi) { screen = "home" }
            }
        }
    }
}

@Composable
fun HomeScreen(
    hindi: Boolean,
    onToggleLang: () -> Unit,
    go: (String) -> Unit
) {
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        "HAQ AI",
                        fontSize = 28.sp,
                        fontWeight = FontWeight.Bold,
                        color = Green
                    )
                    Text(
                        if (hindi) "आपके हक़, अब आपके हाथ में।"
                        else "Your rights, now in your hands.",
                        fontSize = 14.sp,
                        color = Color.DarkGray
                    )
                }
                OutlinedButton(onClick = onToggleLang) {
                    Text(if (hindi) "English" else "हिंदी")
                }
            }
        }

        item {
            Card(
                Modifier.fillMaxWidth().clickable { go("voice") },
                colors = CardDefaults.cardColors(containerColor = Green),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(
                    Modifier.padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(56.dp).clip(CircleShape)
                            .background(Color.White),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("🎤", fontSize = 28.sp)
                    }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(
                            if (hindi) "HAQ AI से बात करें"
                            else "Talk to HAQ AI",
                            color = Color.White,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            if (hindi) "लिखें या बोलकर पूछें"
                            else "Type or speak your question",
                            color = Color(0xFFCDE8DA),
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        items(features) { f ->
            Card(
                Modifier.fillMaxWidth().clickable { go(f.id) },
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                elevation = CardDefaults.cardElevation(2.dp)
            ) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(f.emoji, fontSize = 32.sp)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(
                            if (hindi) f.hiTitle else f.enTitle,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            if (hindi) f.hiDesc else f.enDesc,
                            fontSize = 13.sp,
                            color = Color.Gray
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun FeatureScreen(f: Feature, hindi: Boolean, back: () -> Unit) {
    Column(
        Modifier.fillMaxSize().statusBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(Modifier.fillMaxWidth()) {
            TextButton(onClick = back) {
                Text(if (hindi) "← वापस" else "← Back")
            }
        }

        Spacer(Modifier.height(48.dp))
        Text(f.emoji, fontSize = 72.sp)
        Spacer(Modifier.height(16.dp))

        Text(
            if (hindi) f.hiTitle else f.enTitle,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold,
            color = Green
        )

        Spacer(Modifier.height(8.dp))

        Text(
            if (hindi) f.hiDesc else f.enDesc,
            textAlign = TextAlign.Center,
            color = Color.Gray
        )

        Spacer(Modifier.height(24.dp))

        Text(
            if (hindi) "यह फीचर Phase ${f.phase} में आएगा।"
            else "This feature arrives in Phase ${f.phase}.",
            textAlign = TextAlign.Center,
            fontSize = 16.sp
        )
    }
}

@Composable
fun VoiceScreen(hindi: Boolean, back: () -> Unit) {
    val ctx = LocalContext.current
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    var input by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }

    val messages = remember {
        mutableStateListOf(
            ChatMessage(
                "assistant",
                if (hindi)
                    "नमस्ते! मैं HAQ AI हूँ। अपने उपभोक्ता अधिकारों से जुड़ा सवाल पूछिए।"
                else
                    "Hello! I am HAQ AI. Ask me anything about your consumer rights."
            )
        )
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            input = result.data?.getStringArrayListExtra(
                RecognizerIntent.EXTRA_RESULTS
            )?.firstOrNull() ?: input
        }
    }

    fun listen() {
        val intent = Intent(
            RecognizerIntent.ACTION_RECOGNIZE_SPEECH
        ).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE,
                if (hindi) "hi-IN" else "en-IN"
            )
            putExtra(
                RecognizerIntent.EXTRA_PROMPT,
                if (hindi) "अपनी समस्या बताइए"
                else "Tell your problem"
            )
        }

        try {
            launcher.launch(intent)
        } catch (e: Exception) {
            Toast.makeText(
                ctx,
                if (hindi) "वॉइस सपोर्ट उपलब्ध नहीं है"
                else "Voice not available",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    fun sendMessage() {
        val question = input.trim()

        if (question.isBlank() || loading) return

        messages.add(ChatMessage("user", question))
        input = ""
        loading = true
        error = ""

        val language = if (hindi) "Hindi" else "English"

        thread {
            var connection: HttpURLConnection? = null

            try {
                connection = (URL(
                    "https://haq-ai-1.onrender.com/ask"
                ).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 30000
                    readTimeout = 210000
                    doOutput = true
                    setRequestProperty(
                        "Content-Type",
                        "application/json; charset=UTF-8"
                    )
                }

                val body = JSONObject()
                    .put("question", question)
                    .put("language", language)
                    .toString()

                connection.outputStream.use {
                    it.write(body.toByteArray(Charsets.UTF_8))
                }

                val status = connection.responseCode

                val stream = if (status in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }

                val responseText = stream?.bufferedReader()?.use {
                    it.readText()
                } ?: "{}"

                val json = JSONObject(responseText)

                if (status in 200..299) {
                    val result = json.optString("answer", "")

                    mainHandler.post {
                        messages.add(
                            ChatMessage(
                                "assistant",
                                result.ifBlank {
                                    if (hindi) "जवाब नहीं मिला।"
                                    else "No answer received."
                                }
                            )
                        )
                        loading = false
                    }
                } else {
                    mainHandler.post {
                        error = json.optString(
                            "error",
                            "Server error: $status"
                        )
                        loading = false
                    }
                }

            } catch (e: Exception) {
                mainHandler.post {
                    error = if (hindi)
                        "कनेक्शन में समस्या है। दोबारा कोशिश करें।"
                    else
                        "Connection problem. Please try again."

                    loading = false
                }
            } finally {
                connection?.disconnect()
            }
        }
    }

    Column(
        Modifier.fillMaxSize()
            .statusBarsPadding()
            .imePadding()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = back) {
                Text(if (hindi) "← वापस" else "← Back")
            }

            Spacer(Modifier.width(8.dp))

            Column {
                Text(
                    "HAQ AI",
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Bold,
                    color = Green
                )
                Text(
                    if (hindi) "आपका अधिकार सहायक"
                    else "Your consumer rights assistant",
                    fontSize = 12.sp,
                    color = Color.Gray
                )
            }
        }

        HorizontalDivider()

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(messages) { message ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = if (message.role == "user")
                        Arrangement.End else Arrangement.Start
                ) {
                    Card(
                        modifier = Modifier.widthIn(max = 310.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (message.role == "user")
                                Green else Color.White
                        )
                    ) {
                        Text(
                            message.message,
                            modifier = Modifier.padding(14.dp),
                            color = if (message.role == "user")
                                Color.White else Color.DarkGray,
                            fontSize = 15.sp,
                            lineHeight = 22.sp
                        )
                    }
                }
            }

            if (loading) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Green,
                            strokeWidth = 2.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            if (hindi) "HAQ AI जवाब तैयार कर रहा है..."
                            else "HAQ AI is thinking...",
                            color = Color.Gray,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        if (error.isNotBlank()) {
            Text(
                error,
                color = MaterialTheme.colorScheme.error,
                fontSize = 13.sp,
                modifier = Modifier.padding(6.dp)
            )
        }

        HorizontalDivider()

        Row(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                modifier = Modifier.weight(1f),
                placeholder = {
                    Text(
                        if (hindi) "अपना सवाल लिखें..."
                        else "Type your question..."
                    )
                },
                shape = RoundedCornerShape(24.dp),
                maxLines = 4
            )

            Spacer(Modifier.width(6.dp))

            IconButton(
                onClick = { listen() },
                modifier = Modifier.size(48.dp)
                    .background(Green, CircleShape)
            ) {
                Text("🎤", fontSize = 22.sp)
            }

            Spacer(Modifier.width(4.dp))

            Button(
                onClick = { sendMessage() },
                enabled = input.isNotBlank() && !loading,
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(
                    horizontal = 12.dp,
                    vertical = 12.dp
                )
            ) {
                Text(if (hindi) "भेजें" else "Send")
            }
        }
    }
}
