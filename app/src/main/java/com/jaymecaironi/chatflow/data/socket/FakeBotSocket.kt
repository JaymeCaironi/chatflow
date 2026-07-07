package com.jaymecaironi.chatflow.data.socket

import com.jaymecaironi.chatflow.domain.Message
import com.jaymecaironi.chatflow.domain.MessageStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import java.util.UUID

/**
 * Adapter de demonstração: simula o gateway de chat do banco,
 * incluindo ack de entrega, typing indicator e um "NLU" mínimo
 * por palavra-chave com jornadas transacionais simuladas
 * (saldo, fatura, pix).
 */
class FakeBotSocket : ChatSocket {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val events = MutableSharedFlow<SocketEvent>(extraBufferCapacity = 64)

    override fun connect(): Flow<SocketEvent> = flow {
        emit(SocketEvent.Connected)
        emitAll(events)
    }

    override suspend fun send(message: Message) {
        scope.launch {
            delay(250)
            events.emit(SocketEvent.MessageAck(message.id))

            events.emit(SocketEvent.Typing(true))
            delay(1200)
            events.emit(SocketEvent.Typing(false))
            events.emit(SocketEvent.MessageReceived(replyTo(message.text)))
        }
    }

    private fun replyTo(userText: String): Message {
        val normalized = userText.lowercase()
        val reply = when {
            "Saldo" in normalized ->
                "Olá. Seu saldo disponível no momento é R$ 10.080,88. Posso ajudar com mais alguma coisa?"
            "Fatura" in normalized ->
                "Olá. Sua fatura atual é de R$ 2.408,20, com vencimento em 10/02. Você deseja pagar agora?"
            "Pix" in normalized ->
                "Claro, vamos lá! Para fazer um Pix, me informe o valor e a chave do destinatário. " +
                    "(teste simulação de mensagem de PIX)"
            "Atendente" in normalized || "humano" in normalized ->
                "Sem problemas! Irei transferir você para um de nossos atendentes… (Simulado de transferencia)"
            else ->
                "Você disse: \"$userText\". Experimente perguntar por 'Aaldo', 'Fatura', " +
                    "'Pix' ou peça um 'Atendente'."
        }
        return Message(
            id = UUID.randomUUID().toString(),
            senderId = Message.SENDER_BOT,
            text = reply,
            status = MessageStatus.Delivered,
        )
    }
}
