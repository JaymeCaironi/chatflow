package com.jaymecaironi.chatflow.ui.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jaymecaironi.chatflow.domain.ConnectionStatus
import com.jaymecaironi.chatflow.domain.Message
import com.jaymecaironi.chatflow.domain.MessageStatus
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion

private val hourFormatter = DateTimeFormatter.ofPattern("HH:mm")

@Composable
fun ChatScreen(viewModel: ChatViewModel) {
    // StateFlow -> estado observável de Compose, ciente do ciclo de vida
    // (para de coletar quando a tela sai de STARTED — economiza recursos)
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
    ) {
        ConnectionBanner(state.connection)

        MessageList(
            messages = state.messages,
            modifier = Modifier.weight(1f),
        )

        if (state.isBotTyping) TypingIndicator()

        MessageInput(onSend = viewModel::send)
    }
}

@Composable
private fun ConnectionBanner(status: ConnectionStatus) {
    if (status == ConnectionStatus.CONNECTED) return
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = if (status == ConnectionStatus.CONNECTING) "Conectando…" else "Reconectando…",
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(8.dp),
        )
    }
}

@Composable
private fun MessageList(messages: List<Message>, modifier: Modifier = Modifier) {
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) listState.animateScrollToItem(0)
    }

    LazyColumn(
        state = listState,
        reverseLayout = true,
        modifier = modifier.fillMaxWidth(),
    ) {
        items(
            items = messages.asReversed(),
            key = { it.id },
        ) { message ->
            MessageBubble(message)
        }
    }
}

@Composable
private fun MessageBubble(message: Message) {
    val isMine = message.senderId == Message.SENDER_ME
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start,
    ) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isMine) 16.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 16.dp,
            ),
            color = if (isMine) MaterialTheme.colorScheme.primaryContainer
            else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .widthIn(max = 300.dp)
                // TalkBack lê a bolha como UM item: "texto, hora, status"
                .semantics(mergeDescendants = true) {},
        ) {
            Column(Modifier.padding(10.dp)) {
                Text(text = message.text, style = MaterialTheme.typography.bodyLarge)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = hourFormatter.format(
                            Instant.ofEpochMilli(message.timestamp).atZone(ZoneId.systemDefault())
                        ),
                        style = MaterialTheme.typography.labelSmall,
                    )
                    if (isMine) StatusGlyph(message.status)
                }
            }
        }
    }
}

@Composable
private fun StatusGlyph(status: MessageStatus) {
    val (glyph, description) = when (status) {
        MessageStatus.Sending -> "🕓" to "Enviando"
        MessageStatus.Sent -> " ✓" to "Enviada"
        MessageStatus.Delivered -> " ✓✓" to "Entregue"
        is MessageStatus.Failed -> " !" to "Falhou: ${status.reason}"
    }
    Text(
        text = glyph,
        style = MaterialTheme.typography.labelSmall,
        modifier = Modifier.semantics { contentDescription = description },
    )
}

@Composable
private fun TypingIndicator() {
    Text(
        text = "Digitando…",
        style = MaterialTheme.typography.labelMedium,
        modifier = Modifier
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    )
}

@Composable
private fun MessageInput(onSend: (String) -> Unit) {
    // Estado LOCAL de UI (rascunho digitado): rememberSaveable
    // sobrevive à recomposição, à rotação e ao process death.
    var draft by rememberSaveable { mutableStateOf("") }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedTextField(
            value = draft,
            onValueChange = { draft = it },
            placeholder = { Text("Digite sua mensagem") },
            modifier = Modifier.weight(1f),
        )
        IconButton(
            onClick = {
                onSend(draft)
                draft = ""
            },
            enabled = draft.isNotBlank(),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Send,
                contentDescription = "Enviar mensagem", // acessibilidade: 48dp + descrição
            )
        }
    }
}
