package com.jaymecaironi.chatflow.data.socket

import com.jaymecaironi.chatflow.domain.Message
import com.jaymecaironi.chatflow.domain.MessageStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.isActive
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.UUID
import kotlin.random.Random

class OkHttpChatSocket(
    private val url: String,
    private val client: OkHttpClient = OkHttpClient(),
) : ChatSocket {

    private var active: WebSocket? = null

    override fun connect(): Flow<SocketEvent> = flow {
        var attempt = 0
        while (currentCoroutineContext().isActive) {
            try {
                emitAll(openSession())
                attempt = 0
            } catch (t: Throwable) {
                emit(SocketEvent.Error(t))
            }
            emit(SocketEvent.Disconnected)
            attempt++
            val backoff = (1000L * (1 shl minOf(attempt, 5))) + Random.nextLong(500)
            delay(backoff)
        }
    }

    private fun openSession(): Flow<SocketEvent> = callbackFlow {
        val ws = client.newWebSocket(
            Request.Builder().url(url).build(),
            object : WebSocketListener() {
                override fun onOpen(webSocket: WebSocket, response: Response) {
                    active = webSocket
                    trySend(SocketEvent.Connected)
                }

                override fun onMessage(webSocket: WebSocket, text: String) {
                    trySend(
                        SocketEvent.MessageReceived(
                            Message(
                                id = UUID.randomUUID().toString(),
                                senderId = Message.SENDER_BOT,
                                text = text,
                                status = MessageStatus.Delivered,
                            )
                        )
                    )
                }

                override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                    close(t)
                }

                override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                    close()
                }
            }
        )
        awaitClose {
            active = null
            ws.close(1000, "encerrando")
        }
    }

    override suspend fun send(message: Message) {
        active?.send(message.text)
    }
}
