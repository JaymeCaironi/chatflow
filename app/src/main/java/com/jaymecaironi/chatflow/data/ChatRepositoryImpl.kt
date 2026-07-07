package com.jaymecaironi.chatflow.data

import com.jaymecaironi.chatflow.data.socket.ChatSocket
import com.jaymecaironi.chatflow.data.socket.SocketEvent
import com.jaymecaironi.chatflow.domain.ChatRepository
import com.jaymecaironi.chatflow.domain.ConnectionStatus
import com.jaymecaironi.chatflow.domain.Message
import com.jaymecaironi.chatflow.domain.MessageStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

class ChatRepositoryImpl(
    private val socket: ChatSocket,
    private val scope: CoroutineScope,
) : ChatRepository {

    private val _messages = MutableStateFlow<List<Message>>(emptyList())
    override val messages: StateFlow<List<Message>> = _messages.asStateFlow()

    private val _isBotTyping = MutableStateFlow(false)
    override val isBotTyping: StateFlow<Boolean> = _isBotTyping.asStateFlow()

    private val _connection = MutableStateFlow(ConnectionStatus.CONNECTING)
    override val connection: StateFlow<ConnectionStatus> = _connection.asStateFlow()

    fun start() {
        scope.launch {
            socket.connect().collect { event -> reduce(event) }
        }
    }

    override suspend fun send(text: String) {
        val local = Message(
            id = UUID.randomUUID().toString(),
            senderId = Message.SENDER_ME,
            text = text,
            status = MessageStatus.Sending,
        )
        _messages.update { it + local }
        socket.send(local)
    }

    private fun reduce(event: SocketEvent) {
        when (event) {
            is SocketEvent.Connected -> _connection.value = ConnectionStatus.CONNECTED
            is SocketEvent.Disconnected -> _connection.value = ConnectionStatus.RECONNECTING
            is SocketEvent.Typing -> _isBotTyping.value = event.isTyping

            is SocketEvent.MessageAck -> _messages.update { current ->
                current.map { msg ->
                    if (msg.id == event.localId) msg.copy(status = MessageStatus.Sent) else msg
                }
            }

            is SocketEvent.MessageReceived -> _messages.update { current ->
                // deduplicação: transporte é at-least-once
                if (current.any { it.id == event.message.id }) current
                else current + event.message
            }

            is SocketEvent.Error -> _connection.value = ConnectionStatus.RECONNECTING
        }
    }
}
