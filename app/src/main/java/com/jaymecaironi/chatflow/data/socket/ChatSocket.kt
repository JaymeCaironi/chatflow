package com.jaymecaironi.chatflow.data.socket

import com.jaymecaironi.chatflow.domain.Message
import kotlinx.coroutines.flow.Flow

interface ChatSocket {
    fun connect(): Flow<SocketEvent>
    suspend fun send(message: Message)
}

sealed interface SocketEvent {
    data object Connected : SocketEvent
    data object Disconnected : SocketEvent
    data class MessageReceived(val message: Message) : SocketEvent
    data class MessageAck(val localId: String) : SocketEvent
    data class Typing(val isTyping: Boolean) : SocketEvent
    data class Error(val cause: Throwable) : SocketEvent
}
