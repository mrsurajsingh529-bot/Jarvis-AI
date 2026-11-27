package com.example

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ChatDatabase
import com.example.data.ChatEntity
import com.example.data.ChatRepository
import com.example.utils.DeviceController
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "RiyaViewModel"

sealed interface RiyaUiState {
    data object Idle : RiyaUiState
    data object Listening : RiyaUiState
    data object Thinking : RiyaUiState
    data class Responding(val text: String) : RiyaUiState
    data class Error(val message: String) : RiyaUiState
}

class RiyaViewModel(application: Application) : AndroidViewModel(application) {
    private val chatDao = ChatDatabase.getDatabase(application).chatDao()
    private val repository = ChatRepository(chatDao)

    val chatHistory: StateFlow<List<ChatEntity>> = repository.allChats
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    private val _uiState = MutableStateFlow<RiyaUiState>(RiyaUiState.Idle)
    val uiState: StateFlow<RiyaUiState> = _uiState.asStateFlow()

    private val _chatMemoryEnabled = MutableStateFlow(true)
    val chatMemoryEnabled: StateFlow<Boolean> = _chatMemoryEnabled.asStateFlow()

    fun setChatMemoryEnabled(enabled: Boolean) {
        _chatMemoryEnabled.value = enabled
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
        }
    }

    fun handleUserPrompt(context: Context, prompt: String, onSpeak: (String) -> Unit) {
        if (prompt.isBlank()) return

        viewModelScope.launch {
            _uiState.value = RiyaUiState.Thinking

            val lower = prompt.lowercase()
            val responseText: String = when {
                lower.contains("kholo") || lower.contains("open") -> {
                    val appName = lower.replace("riya", "").replace("kholo", "").replace("open", "").trim()
                    DeviceController.openApp(context, appName)
                }
                lower.contains("youtube par") || lower.contains("youtube search") || lower.contains("on youtube") -> {
                    val query = prompt.replace(Regex("(?i)riya|youtube par|youtube search|on youtube"), "").trim()
                    DeviceController.searchYouTube(context, query)
                }
                lower.contains("google par") || lower.contains("google search") || lower.contains("search") || lower.contains("weather") -> {
                    val query = prompt.replace(Regex("(?i)riya|google par|google search|search"), "").trim()
                    DeviceController.searchWeb(context, query)
                }
                lower.contains("phone ki information") || lower.contains("device info") || lower.contains("battery") || lower.contains("storage") -> {
                    DeviceController.getDeviceInfo(context)
                }
                lower.contains("hello") || lower.contains("hi") || lower.contains("hey") -> {
                    "Yes Boss! How can I help you today? ❤️"
                }
                lower.contains("kaise ho") || lower.contains("how are you") -> {
                    "Main ekdum fit hoon Boss! Aap bataiye, kya help karu?"
                }
                else -> {
                    "Yes Boss, ho gaya! Aapne pucha: '$prompt'. Main Riya AI hoon, aapki har command par taiyar!"
                }
            }

            _uiState.value = RiyaUiState.Responding(responseText)
            onSpeak(responseText)

            if (_chatMemoryEnabled.value) {
                try {
                    repository.insertChat(prompt, responseText)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to save chat to DB", e)
                }
            }
        }
    }
}
