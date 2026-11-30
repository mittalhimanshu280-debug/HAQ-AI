package com.haqai.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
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

private val Green = Color(0xFF0B5D3B)
private val Cream = Color(0xFFF6F8F4)

data class Feature(
    val id: String, val emoji: String,
    val hiTitle: String, val enTitle: String,
    val hiDesc: String, val enDesc: String,
    val phase: Int
)

val features = listOf(
    Feature("bill", "🧾", "बिल समझें", "Understand Bills",
        "बिजली, मोबाइल और शॉपिंग बिल की जाँच", "Electricity, mobile & shopping bills", 3),
    Feature("warranty", "🛡️", "वारंटी चेक", "Warranty Check",
        "वारंटी और गारंटी की स्थिति जानें", "Check warranty & guarantee status", 3),
    Feature("refund", "💰", "रिटर्न और रिफंड", "Return & Refund",
        "रिफंड पाने में मदद", "Help getting your refund", 3),
    Feature("complaint", "✍️", "शिकायत ड्राफ्ट", "Complaint Draft",
        "उपभोक्ता शिकायत तैयार करें", "Draft a consumer complaint", 4),
    Feature("track", "📅", "फॉलो-अप ट्रैक", "Follow-up Tracker",
        "शिकायत की स्थिति ट्रैक करें", "Track your complaint status", 5)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { MaterialTheme(colorScheme = lightColorScheme(primary = Green)) { HaqApp() } }
    }
}

@Composable
fun HaqApp() {
    var hindi by remember { mutableStateOf(true) }
    var screen by remember { mutableStateOf("home") }
    BackHandler(enabled = screen != "home") { screen = "home" }
    Surface(Modifier.fillMaxSize(), color = Cream) {
        when (screen) {
            "home" -> HomeScreen(hindi, { hindi = !hindi }) { screen = it }
            "voice" -> VoiceScreen(hindi) { screen = "home" }
            else -> features.firstOrNull { it.id == screen }?.let {
                FeatureScreen(it, hindi) { screen = "home" }
            }
        }
    }
}

@Composable
fun HomeScreen(hindi: Boolean, onToggleLang: () -> Unit, go: (String) -> Unit) {
    LazyColumn(
        Modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("HAQ AI", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Green)
                    Text(
                        if (hindi) "आपके हक़, अब आपके हाथ में।" else "Aapke haq, ab aapke haath mein.",
                        fontSize = 14.sp, color = Color.DarkGray
                    )
                }
                OutlinedButton(onClick = onToggleLang) { Text(if (hindi) "English" else "हिंदी") }
            }
        }
        item {
            Card(
                Modifier.fillMaxWidth().clickable { go("voice") },
                colors = CardDefaults.cardColors(containerColor = Green),
                shape = RoundedCornerShape(20.dp)
            ) {
                Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(56.dp).clip(CircleShape).background(Color.White),
                        contentAlignment = Alignment.Center) { Text("🎤", fontSize = 28.sp) }
                    Spacer(Modifier.width(16.dp))
                    Column {
                        Text(if (hindi) "बोलकर समस्या बताएँ" else "Tell your problem by voice",
                            color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        Text(if (hindi) "हिंदी में बोलिए, हम सुनेंगे" else "Speak in Hindi, we'll listen",
                            color = Color(0xFFCDE8DA), fontSize = 13.sp)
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
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(f.emoji, fontSize = 32.sp)
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(if (hindi) f.hiTitle else f.enTitle, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                        Text(if (hindi) f.hiDesc else f.enDesc, fontSize = 13.sp, color = Color.Gray)
                    }
                }
            }
        }
    }
}

@Composable
fun FeatureScreen(f: Feature, hindi: Boolean, back: () -> Unit) {
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth()) { TextButton(onClick = back) { Text(if (hindi) "← वापस" else "← Back") } }
        Spacer(Modifier.height(48.dp))
        Text(f.emoji, fontSize = 72.sp)
        Spacer(Modifier.height(16.dp))
        Text(if (hindi) f.hiTitle else f.enTitle, fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Green)
        Spacer(Modifier.height(8.dp))
        Text(if (hindi) f.hiDesc else f.enDesc, textAlign = TextAlign.Center, color = Color.Gray)
        Spacer(Modifier.height(24.dp))
        Text(
            if (hindi) "यह फीचर Phase ${f.phase} में आएगा।" else "This feature arrives in Phase ${f.phase}.",
            textAlign = TextAlign.Center, fontSize = 16.sp
        )
    }
}

@Composable
fun VoiceScreen(hindi: Boolean, back: () -> Unit) {
    val ctx = LocalContext.current
    var text by remember { mutableStateOf("") }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        if (r.resultCode == Activity.RESULT_OK) {
            text = r.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull() ?: ""
        }
    }
    fun listen() {
        val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, if (hindi) "अपनी समस्या बताइए" else "Tell your problem")
        }
        try { launcher.launch(i) } catch (e: Exception) {
            Toast.makeText(ctx, if (hindi) "वॉइस सपोर्ट उपलब्ध नहीं है" else "Voice not available", Toast.LENGTH_LONG).show()
        }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth()) { TextButton(onClick = back) { Text(if (hindi) "← वापस" else "← Back") } }
        Spacer(Modifier.height(32.dp))
        Text(if (hindi) "अपनी समस्या बोलकर बताइए" else "Speak your problem",
            fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Green)
        Spacer(Modifier.height(32.dp))
        Box(Modifier.size(110.dp).clip(CircleShape).background(Green).clickable { listen() },
            contentAlignment = Alignment.Center) { Text("🎤", fontSize = 48.sp) }
        Spacer(Modifier.height(12.dp))
        Text(if (hindi) "माइक दबाइए" else "Tap the mic", color = Color.Gray)
        Spacer(Modifier.height(32.dp))
        OutlinedTextField(
            value = text, onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth().heightIn(min = 140.dp),
            label = { Text(if (hindi) "आपकी समस्या" else "Your problem") }
        )
        Spacer(Modifier.height(16.dp))
        Button(onClick = {
            Toast.makeText(ctx, if (hindi) "AI जोड़ना Phase 2 में होगा" else "AI comes in Phase 2", Toast.LENGTH_SHORT).show()
        }, enabled = text.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
            Text(if (hindi) "आगे बढ़ें" else "Continue")
        }
    }
}
