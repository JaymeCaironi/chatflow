package com.jaymecaironi.chatflow.domain

data class Message(
    val id: String,
    val senderId: String,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val status: MessageStatus = MessageStatus.Sending,
) {
    companion object {
        const val SENDER_ME = "me"
        const val SENDER_BOT = "bot"
    }
}

sealed interface MessageStatus {
    data object Sending : MessageStatus
    data object Sent : MessageStatus
    data object Delivered : MessageStatus
    data class Failed(val reason: String) : MessageStatus
}

enum class ConnectionStatus { CONNECTING, CONNECTED, RECONNECTING }
