package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognizerIntent
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.ChatEntity
import com.example.ui.theme.MyApplicationTheme
import com.example.ui.theme.RiyaDarkBackground
import com.example.ui.theme.RiyaPinkAccent
import com.example.ui.theme.RiyaPrimary
import com.example.ui.theme.RiyaSecondary
import com.example.ui.theme.RiyaSurface
import com.example.ui.theme.RiyaSurfaceVariant
import com.example.ui.theme.RiyaTextPrimary
import com.example.ui.theme.RiyaTextSecondary
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale("en", "IN")
            }
        }

        enableEdgeToEdge()
        setContent {
            MyApplicationTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    RiyaMainApp(
                        speakText = { text ->
                            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, null)
                        }
                    )
                }
            }
        }
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}

enum class NavigationTab { HOME, CHAT, HISTORY, SETTINGS }

@Composable
fun RiyaMainApp(speakText: (String) -> Unit) {
    val context = LocalContext.current
    val viewModel: RiyaViewModel = viewModel()
    var currentTab by remember { mutableStateOf(NavigationTab.HOME) }
    val uiState by viewModel.uiState.collectAsState()
    val chatHistory by viewModel.chatHistory.collectAsState()
    val chatMemoryEnabled by viewModel.chatMemoryEnabled.collectAsState()

    val speechLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == android.app.Activity.RESULT_OK) {
            val data = result.data
            val matches = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
            if (!matches.isNullOrEmpty()) {
                val spokenText = matches[0]
                viewModel.handleUserPrompt(context, spokenText, speakText)
            }
        }
    }

    val startVoiceRecognition = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Speak to Riya AI...")
        }
        try {
            speechLauncher.launch(intent)
        } catch (e: Exception) {
            speakText("Yes Boss, listening!")
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar(
                containerColor = RiyaSurface,
                tonalElevation = 8.dp
            ) {
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                    label = { Text("Home") },
                    selected = currentTab == NavigationTab.HOME,
                    onClick = { currentTab = NavigationTab.HOME }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Chat, contentDescription = "Chat") },
                    label = { Text("Chat") },
                    selected = currentTab == NavigationTab.CHAT,
                    onClick = { currentTab = NavigationTab.CHAT }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.History, contentDescription = "History") },
                    label = { Text("History") },
                    selected = currentTab == NavigationTab.HISTORY,
                    onClick = { currentTab = NavigationTab.HISTORY }
                )
                NavigationBarItem(
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                    label = { Text("Settings") },
                    selected = currentTab == NavigationTab.SETTINGS,
                    onClick = { currentTab = NavigationTab.SETTINGS }
                )
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { startVoiceRecognition() },
                containerColor = RiyaPrimary,
                contentColor = Color.White,
                shape = CircleShape,
                modifier = Modifier
                    .size(64.dp)
                    .border(2.dp, RiyaSecondary, CircleShape)
            ) {
                Icon(Icons.Default.Mic, contentDescription = "Voice Assistant Mic", modifier = Modifier.size(32.dp))
            }
        },
        floatingActionButtonPosition = FabPosition.Center
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize().background(RiyaDarkBackground)) {
            when (currentTab) {
                NavigationTab.HOME -> HomeScreen(viewModel, uiState, startVoiceRecognition, speakText)
                NavigationTab.CHAT -> ChatScreen(viewModel, chatHistory, startVoiceRecognition, speakText)
                NavigationTab.HISTORY -> HistoryScreen(viewModel, chatHistory)
                NavigationTab.SETTINGS -> SettingsScreen(viewModel, chatMemoryEnabled)
            }
        }
    }
}

@Composable
fun HomeScreen(
    viewModel: RiyaViewModel,
    uiState: RiyaUiState,
    onMicClick: () -> Unit,
    speakText: (String) -> Unit
) {
    val context = LocalContext.current
    var textInput by remember { mutableStateOf("") }

    val infiniteTransition = rememberInfiniteTransition(label = "ring_pulse")
    val scale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Star, contentDescription = null, tint = Color(0xFFFFD700), modifier = Modifier.size(28.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Riya AI",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = "Always with you ❤️",
                color = RiyaTextSecondary,
                fontSize = 12.sp
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Box(
            modifier = Modifier
                .size(180.dp)
                .scale(scale)
                .border(
                    width = 4.dp,
                    brush = Brush.sweepGradient(listOf(RiyaPrimary, RiyaSecondary, RiyaPinkAccent, RiyaPrimary)),
                    shape = CircleShape
                )
                .padding(8.dp)
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.img_riya_avatar),
                contentDescription = "Riya Avatar",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        val statusText = when (uiState) {
            is RiyaUiState.Thinking -> "Riya is thinking... 💭"
            is RiyaUiState.Responding -> uiState.text
            is RiyaUiState.Listening -> "Listening... Say 'Hey Riya'"
            else -> "Hello Boss! Tap Mic or type below."
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = RiyaSurfaceVariant),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(
                text = statusText,
                color = RiyaTextPrimary,
                fontSize = 14.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(12.dp).fillMaxWidth()
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            QuickChip(label = "YouTube", icon = Icons.Default.PlayArrow) {
                viewModel.handleUserPrompt(context, "YouTube kholo", speakText)
            }
            QuickChip(label = "Chrome", icon = Icons.Default.Public) {
                viewModel.handleUserPrompt(context, "Chrome kholo", speakText)
            }
            QuickChip(label = "WhatsApp", icon = Icons.Default.Chat) {
                viewModel.handleUserPrompt(context, "WhatsApp kholo", speakText)
            }
            QuickChip(label = "Device Info", icon = Icons.Default.PhoneAndroid) {
                viewModel.handleUserPrompt(context, "phone ki information batao", speakText)
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = textInput,
                onValueChange = { textInput = it },
                placeholder = { Text("Ask Riya anything (e.g. Weather in Delhi)...", color = RiyaTextSecondary) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RiyaPrimary,
                    unfocusedBorderColor = RiyaSurfaceVariant,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                singleLine = true
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    if (textInput.isNotBlank()) {
                        viewModel.handleUserPrompt(context, textInput, speakText)
                        textInput = ""
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .background(RiyaPrimary, CircleShape)
            ) {
                Icon(Icons.Default.Send, contentDescription = "Send", tint = Color.White)
            }
        }
    }
}

@Composable
fun QuickChip(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        color = RiyaSurface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, RiyaPrimary.copy(alpha = 0.5f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = RiyaSecondary, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(label, color = Color.White, fontSize = 12.sp)
        }
    }
}

@Composable
fun ChatScreen(
    viewModel: RiyaViewModel,
    chatHistory: List<ChatEntity>,
    onMicClick: () -> Unit,
    speakText: (String) -> Unit
) {
    val context = LocalContext.current
    var input by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp)
    ) {
        Text("Riya AI Chat", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            reverseLayout = true
        ) {
            items(chatHistory) { chat ->
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.End)
                            .background(RiyaPrimary.copy(alpha = 0.8f), RoundedCornerShape(16.dp, 16.dp, 0.dp, 16.dp))
                            .padding(12.dp)
                    ) {
                        Text(chat.userMessage, color = Color.White, fontSize = 14.sp)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Box(
                        modifier = Modifier
                            .align(Alignment.Start)
                            .background(RiyaSurfaceVariant, RoundedCornerShape(16.dp, 16.dp, 16.dp, 0.dp))
                            .padding(12.dp)
                    ) {
                        Text(chat.assistantResponse, color = RiyaTextPrimary, fontSize = 14.sp)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Type message...", color = RiyaTextSecondary) },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = RiyaPrimary,
                    unfocusedBorderColor = RiyaSurfaceVariant,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                singleLine = true
            )
            Spacer(modifier = Modifier.width(8.dp))
            IconButton(
                onClick = {
                    if (input.isNotBlank()) {
                        viewModel.handleUserPrompt(context, input, speakText)
                        input = ""
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .background(RiyaSecondary, CircleShape)
            ) {
                Icon(Icons.Default.Send, contentDescription = "Send", tint = Color.Black)
            }
        }
    }
}

@Composable
fun HistoryScreen(viewModel: RiyaViewModel, chatHistory: List<ChatEntity>) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Chat Memory & History", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            TextButton(onClick = { viewModel.clearHistory() }) {
                Text("Clear All", color = RiyaPinkAccent)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (chatHistory.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No chat history yet. Start talking to Riya AI!", color = RiyaTextSecondary)
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(chatHistory) { chat ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = RiyaSurface)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Q: ${chat.userMessage}", color = RiyaSecondary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Riya: ${chat.assistantResponse}", color = Color.White, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(viewModel: RiyaViewModel, chatMemoryEnabled: Boolean) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp)
    ) {
        Text("Riya AI Settings", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(16.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = RiyaSurface)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Chat Memory", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Text("Purani baatcheet save rakhein", color = RiyaTextSecondary, fontSize = 12.sp)
                }
                Switch(
                    checked = chatMemoryEnabled,
                    onCheckedChange = { viewModel.setChatMemoryEnabled(it) },
                    colors = SwitchDefaults.colors(checkedThumbColor = RiyaPrimary)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = RiyaSurface)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("About Riya AI", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text("Version 1.0.0\nYour Smart Android Voice Assistant.", color = RiyaTextSecondary, fontSize = 14.sp)
            }
        }
    }
}
