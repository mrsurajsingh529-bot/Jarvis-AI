package com.example.data

import kotlinx.coroutines.flow.Flow

class ChatRepository(private val chatDao: ChatDao) {
    val allChats: Flow<List<ChatEntity>> = chatDao.getAllChats()

    suspend fun insertChat(userMessage: String, response: String) {
        chatDao.insertChat(ChatEntity(userMessage = userMessage, assistantResponse = response))
    }

    suspend fun clearHistory() {
        chatDao.clearAllChats()
    }
}
