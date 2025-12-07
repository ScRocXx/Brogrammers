package com.example.hackss.ui // MAKE SURE THIS MATCHES YOUR PACKAGE NAME

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import java.util.Locale

// --- COLORS ---
val CyberBlack = Color(0xFF0D0D0D)
val CyberAmber = Color(0xFFFFC107)
val AlertRed = Color(0xFFFF1744)
val TerminalGreen = Color(0xFF00E676)

@Composable
fun PathfinderScreen(
    // Pass in your ViewModel or LLM helper here if you have one
    onSendPrompt: (String) -> Unit = {}
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    var chatLog by remember { mutableStateOf(listOf("SYSTEM: Pathfinder OS v1.0 Online...", "SYSTEM: Awaiting Input.")) }
    var isListening by remember { mutableStateOf(false) }

    // --- MICROPHONE PERMISSION LOGIC ---
    val speechRecognizer = remember { SpeechRecognizer.createSpeechRecognizer(context) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted: Boolean ->
        if (isGranted) {
            Toast.makeText(context, "Mic Access Granted", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Mic Permission Denied", Toast.LENGTH_SHORT).show()
        }
    }

    // --- SPEECH RECOGNITION INTENT ---
    val speechIntent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
        putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
    }

    speechRecognizer.setRecognitionListener(object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {}
        override fun onBeginningOfSpeech() { isListening = true }
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() { isListening = false }
        override fun onError(error: Int) { isListening = false }
        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            if (!matches.isNullOrEmpty()) {
                inputText = matches[0]
            }
        }
        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}
    })

    // --- THE UI ---
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CyberBlack)
            .padding(16.dp)
    ) {
        // HEADER
        Text(
            text = "PATHFINDER TERMINAL",
            color = CyberAmber,
            fontSize = 24.sp,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // CHAT LOG (SCROLLABLE AREA)
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .border(2.dp, CyberAmber)
                .padding(8.dp)
        ) {
            items(chatLog) { log ->
                Text(
                    text = log,
                    color = TerminalGreen,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // INPUT AREA
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // MICROPHONE BUTTON
            Button(
                onClick = {
                    if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    } else {
                        speechRecognizer.startListening(speechIntent)
                        Toast.makeText(context, "Listening...", Toast.LENGTH_SHORT).show()
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = if (isListening) AlertRed else CyberAmber),
                shape = RoundedCornerShape(4.dp),
                modifier = Modifier.size(60.dp)
            ) {
                Text(text = if (isListening) "REC" else "MIC", color = Color.Black, fontSize = 10.sp)
            }

            Spacer(modifier = Modifier.width(8.dp))

            // TEXT FIELD
            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = TerminalGreen,
                    unfocusedTextColor = TerminalGreen,
                    focusedBorderColor = TerminalGreen,
                    unfocusedBorderColor = CyberAmber
                ),
                modifier = Modifier.weight(1f)
            )

            Spacer(modifier = Modifier.width(8.dp))

            // SEND BUTTON
            Button(
                onClick = {
                    if (inputText.isNotBlank()) {
                        chatLog = chatLog + "> $inputText" // Add user text to log
                        onSendPrompt(inputText) // TRIGGER THE LLM
                        inputText = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = CyberAmber),
                shape = RoundedCornerShape(4.dp)
            ) {
                Text("SEND", color = Color.Black)
            }
        }
    }
}
