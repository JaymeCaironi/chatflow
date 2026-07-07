package com.jaymecaironi.chatflow.domain

import kotlinx.coroutines.flow.StateFlow

interface ChatRepository {
    val messages: StateFlow<List<Message>>
    val isBotTyping: StateFlow<Boolean>
    val connection: StateFlow<ConnectionStatus>

    suspend fun send(text: String)
}
