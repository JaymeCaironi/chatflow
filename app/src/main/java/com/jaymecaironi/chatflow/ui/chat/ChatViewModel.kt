package com.jaymecaironi.chatflow.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.jaymecaironi.chatflow.domain.ChatRepository
import com.jaymecaironi.chatflow.domain.ConnectionStatus
import com.jaymecaironi.chatflow.domain.Message
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ChatUiState(
    val messages: List<Message> = emptyList(),
    val isBotTyping: Boolean = false,
    val connection: ConnectionStatus = ConnectionStatus.CONNECTING,
)

class ChatViewModel(private val repository: ChatRepository) : ViewModel() {

    val uiState: StateFlow<ChatUiState> = combine(
        repository.messages,
        repository.isBotTyping,
        repository.connection,
    ) { messages, typing, connection ->
        ChatUiState(messages = messages, isBotTyping = typing, connection = connection)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = ChatUiState(),
    )

    fun send(text: String) {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch { repository.send(trimmed) }
    }

    companion object {
        fun factory(repository: ChatRepository) = viewModelFactory {
            initializer { ChatViewModel(repository) }
        }
    }
}
