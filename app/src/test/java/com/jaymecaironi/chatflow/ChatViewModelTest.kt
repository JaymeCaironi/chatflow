package com.jaymecaironi.chatflow

import app.cash.turbine.ReceiveTurbine
import app.cash.turbine.test
import com.jaymecaironi.chatflow.data.ChatRepositoryImpl
import com.jaymecaironi.chatflow.data.socket.ChatSocket
import com.jaymecaironi.chatflow.data.socket.SocketEvent
import com.jaymecaironi.chatflow.domain.Message
import com.jaymecaironi.chatflow.domain.MessageStatus
import com.jaymecaironi.chatflow.ui.chat.ChatUiState
import com.jaymecaironi.chatflow.ui.chat.ChatViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Testes na JVM (milissegundos, sem emulador), possíveis porque:
 *  - o ViewModel depende de INTERFACES (ports & adapters)
 *  - runTest usa relógio VIRTUAL: delays não esperam de verdade
 *  - Turbine transforma Flows em asserções sequenciais
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainDispatcherRule(
    private val dispatcher: TestDispatcher = UnconfinedTestDispatcher(),
) : TestWatcher() {
    override fun starting(description: Description) = Dispatchers.setMain(dispatcher)
    override fun finished(description: Description) = Dispatchers.resetMain()
}

/** Fake determinístico: o teste CONTROLA o que o "servidor" emite. */
class TestChatSocket : ChatSocket {
    // replay: eventos emitidos ANTES do coletor se inscrever são re-entregues
    // na inscrição — elimina a corrida entre o emit do teste e o start() do repository
    private val events = MutableSharedFlow<SocketEvent>(replay = 64)
    val sent = mutableListOf<Message>()

    override fun connect(): Flow<SocketEvent> = flow {
        emit(SocketEvent.Connected)
        emitAll(events)
    }

    override suspend fun send(message: Message) {
        sent += message
    }

    suspend fun emit(event: SocketEvent) = events.emit(event)
}

class ChatViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private fun buildSut(scope: kotlinx.coroutines.CoroutineScope): Pair<ChatViewModel, TestChatSocket> {
        val socket = TestChatSocket()
        val repository = ChatRepositoryImpl(socket, scope).also { it.start() }
        return ChatViewModel(repository) to socket
    }

    @Test
    fun `envio otimista - mensagem aparece como Sending antes de qualquer ack`() = runTest {
        val (viewModel, socket) = buildSut(backgroundScope)

        viewModel.uiState.test {
            viewModel.send("qual meu saldo?")

            val state = awaitUntil { it.messages.isNotEmpty() }
            assertEquals(MessageStatus.Sending, state.messages.first().status)
            assertEquals(1, socket.sent.size) // e foi ao transporte
        }
    }

    @Test
    fun `ack do servidor promove status Sending para Sent`() = runTest {
        val (viewModel, socket) = buildSut(backgroundScope)

        viewModel.uiState.test {
            viewModel.send("oi")
            awaitUntil { it.messages.isNotEmpty() }

            socket.emit(SocketEvent.MessageAck(socket.sent.first().id))

            val state = awaitUntil { it.messages.first().status == MessageStatus.Sent }
            assertEquals(MessageStatus.Sent, state.messages.first().status)
        }
    }

    @Test
    fun `mensagens duplicadas do socket sao deduplicadas por id`() = runTest {
        val (viewModel, socket) = buildSut(backgroundScope)

        viewModel.uiState.test {
            val botMessage = Message(
                id = "bot-1",
                senderId = Message.SENDER_BOT,
                text = "olá!",
                status = MessageStatus.Delivered,
            )
            // transporte at-least-once: a mesma mensagem chega duas vezes
            socket.emit(SocketEvent.MessageReceived(botMessage))
            socket.emit(SocketEvent.MessageReceived(botMessage))

            val state = awaitUntil { it.messages.isNotEmpty() }
            assertEquals(1, state.messages.size)
        }
    }

    @Test
    fun `evento Typing liga o indicador de digitacao`() = runTest {
        val (viewModel, socket) = buildSut(backgroundScope)

        viewModel.uiState.test {
            socket.emit(SocketEvent.Typing(true))
            val state = awaitUntil { it.isBotTyping }
            assertTrue(state.isBotTyping)
        }
    }

    @Test
    fun `mensagem em branco nao e enviada`() = runTest {
        val (viewModel, socket) = buildSut(backgroundScope)

        viewModel.uiState.test {
            viewModel.send("   ")
            awaitItem() // estado inicial
            expectNoEvents()
            assertEquals(0, socket.sent.size)
        }
    }

    /** Consome estados até o predicado ser satisfeito (robusto a emissões intermediárias). */
    private suspend fun ReceiveTurbine<ChatUiState>.awaitUntil(
        predicate: (ChatUiState) -> Boolean,
    ): ChatUiState {
        while (true) {
            val item = awaitItem()
            if (predicate(item)) return item
        }
    }
}
