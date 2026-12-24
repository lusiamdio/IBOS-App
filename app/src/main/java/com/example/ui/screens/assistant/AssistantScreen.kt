package com.example.ui.screens.assistant

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.domain.model.AssistantLanguage
import com.example.domain.model.AssistantMode
import com.example.domain.model.ChatMessage
import com.example.ui.components.AmberTag
import com.example.ui.components.EmeraldTag
import com.example.ui.components.IbosCard
import com.example.ui.components.RoseTag
import com.example.ui.components.SegmentedToggle
import com.example.ui.theme.AppBackground
import com.example.ui.theme.BorderHairline
import com.example.ui.theme.JetBlack
import com.example.ui.theme.MutedSurface
import com.example.ui.theme.MutedText
import com.example.ui.theme.Obsidian
import com.example.ui.theme.Rose
import com.example.ui.theme.SurfaceWhite
import com.google.android.gms.location.LocationServices
import java.util.Locale

@Composable
fun AssistantScreen(
    mode: AssistantMode,
    language: AssistantLanguage,
    messages: List<ChatMessage>,
    isBusy: Boolean,
    errorMessage: String?,
    onBack: () -> Unit,
    onModeChange: (AssistantMode) -> Unit,
    onLanguageChange: (AssistantLanguage) -> Unit,
    onSendPrompt: (String, String) -> Unit
) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }
    var langMenuOpen by remember { mutableStateOf(false) }
    var isListening by remember { mutableStateOf(false) }
    var isSpeaking by remember { mutableStateOf(false) }
    var locationCoords by remember { mutableStateOf("-26.2041, 28.0473") } // Johannesburg default
    val listState = rememberLazyListState()

    val tts = remember {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale.forLanguageTag("en-ZA")
                instance?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) { isSpeaking = true }
                    override fun onDone(utteranceId: String?) { isSpeaking = false }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) { isSpeaking = false }
                })
            }
        }
        instance
    }

    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    val locPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) {
            try {
                LocationServices.getFusedLocationProviderClient(context).lastLocation
                    .addOnSuccessListener { loc ->
                        if (loc != null) {
                            locationCoords = "${"%.4f".format(loc.latitude)}, ${"%.4f".format(loc.longitude)}"
                        }
                    }
            } catch (_: SecurityException) {}
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) Toast.makeText(context, "Microphone permission required for voice input", Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(mode) {
        if (mode == AssistantMode.SUPPLIERS) {
            val hasLoc = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (hasLoc) {
                try {
                    LocationServices.getFusedLocationProviderClient(context).lastLocation
                        .addOnSuccessListener { loc ->
                            if (loc != null) locationCoords = "${"%.4f".format(loc.latitude)}, ${"%.4f".format(loc.longitude)}"
                        }
                } catch (_: SecurityException) {}
            } else {
                locPermLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
            }
        }
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(messages.lastIndex)
    }

    BackHandler(onBack = onBack)

    Box(modifier = Modifier.fillMaxSize().background(AppBackground)) {
        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
                    Text("Voice Advisor", style = MaterialTheme.typography.titleLarge, color = JetBlack)
                }
                Box {
                    OutlinedButton(onClick = { langMenuOpen = true }, shape = RoundedCornerShape(10.dp)) {
                        Icon(Icons.Default.Language, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(language.code.uppercase())
                    }
                    DropdownMenu(expanded = langMenuOpen, onDismissRequest = { langMenuOpen = false }) {
                        AssistantLanguage.entries.forEach { l ->
                            DropdownMenuItem(
                                text = { Text("${l.displayName} (${l.code})") },
                                onClick = {
                                    onLanguageChange(l)
                                    langMenuOpen = false
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            SegmentedToggle(
                options = AssistantMode.entries.map { it.label },
                selectedIndex = mode.ordinal,
                onSelect = { onModeChange(AssistantMode.entries[it]) }
            )

            if (errorMessage != null) {
                Spacer(Modifier.height(8.dp))
                RoseTag(errorMessage)
            }

            Spacer(Modifier.height(10.dp))

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (messages.size < 2) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            InsightCard("Sales Insight", "Review top margin items and peak checkout hours.", "Which SKUs generate the best margin for my store?") {
                                onSendPrompt(it, locationCoords)
                            }
                            InsightCard("Export Ready", "Prepare your SARS Section 12E summary for submission.", "Summarize my SARS SBC Section 12E tax obligations.") {
                                onSendPrompt(it, locationCoords)
                            }
                            InsightCard("Risk Alert", "Identify reorder exposure before the weekend rush.", "Which low-stock items should I restock first?") {
                                onSendPrompt(it, locationCoords)
                            }
                        }
                    }
                }

                items(messages, key = { it.id }) { msg ->
                    val isUser = msg.role == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isUser) Obsidian else SurfaceWhite,
                            border = if (isUser) null else BorderStroke(1.dp, BorderHairline),
                            modifier = Modifier.fillMaxWidth(0.86f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = msg.text,
                                    color = if (isUser) SurfaceWhite else JetBlack,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                if (!isUser) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        IconButton(
                                            onClick = {
                                                tts.language = Locale.forLanguageTag(language.code)
                                                tts.speak(msg.text, TextToSpeech.QUEUE_FLUSH, null, msg.id)
                                                isSpeaking = true
                                            }
                                        ) {
                                            Icon(Icons.Default.VolumeUp, contentDescription = "Read aloud", tint = MutedText, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (isBusy) {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp), color = Obsidian)
                            Text("Thinking...", style = MaterialTheme.typography.bodySmall, color = MutedText)
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                IconButton(
                    onClick = {
                        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (!hasMic) {
                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                            Toast.makeText(context, "Speech recognition unavailable on this device", Toast.LENGTH_SHORT).show()
                        } else {
                            val sr = SpeechRecognizer.createSpeechRecognizer(context)
                            sr.setRecognitionListener(object : RecognitionListener {
                                override fun onReadyForSpeech(params: Bundle?) { isListening = true }
                                override fun onBeginningOfSpeech() {}
                                override fun onRmsChanged(rmsdB: Float) {}
                                override fun onBufferReceived(buffer: ByteArray?) {}
                                override fun onEndOfSpeech() { isListening = false }
                                override fun onError(error: Int) { isListening = false; sr.destroy() }
                                override fun onResults(results: Bundle?) {
                                    isListening = false
                                    val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                                    if (!spoken.isNullOrBlank()) {
                                        onSendPrompt(spoken, locationCoords)
                                    }
                                    sr.destroy()
                                }
                                override fun onPartialResults(partialResults: Bundle?) {}
                                override fun onEvent(eventType: Int, params: Bundle?) {}
                            })
                            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                putExtra(RecognizerIntent.EXTRA_LANGUAGE, language.code)
                            }
                            sr.startListening(intent)
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Mic,
                        contentDescription = "Voice dictation",
                        tint = if (isListening) Rose else Obsidian
                    )
                }

                OutlinedTextField(
                    value = input,
                    onValueChange = { input = it },
                    placeholder = { Text(if (isListening) "Listening..." else "Ask about stock, prices, tax...") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = {
                        if (input.isNotBlank()) {
                            onSendPrompt(input, locationCoords)
                            input = ""
                        }
                    },
                    enabled = !isBusy && input.isNotBlank()
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send", tint = Obsidian)
                }
            }
        }

        // Floating Stop Voice Output pill
        AnimatedVisibility(
            visible = isSpeaking,
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 64.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = Rose,
                shadowElevation = 6.dp,
                modifier = Modifier.clickable {
                    tts.stop()
                    isSpeaking = false
                }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.Stop, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(16.dp))
                    Text("Stop Voice Output", color = SurfaceWhite, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun InsightCard(tag: String, subtitle: String, prompt: String, onTap: (String) -> Unit) {
    IbosCard(padding = 14.dp, modifier = Modifier.clickable { onTap(prompt) }) {
        when (tag) {
            "Risk Alert" -> RoseTag(tag)
            "Export Ready" -> AmberTag(tag)
            else -> EmeraldTag(tag)
        }
        Spacer(Modifier.height(6.dp))
        Text(prompt, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold), color = JetBlack)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MutedText)
    }
}
