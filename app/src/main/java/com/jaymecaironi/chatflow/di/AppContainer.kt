package com.jaymecaironi.chatflow.di

import com.jaymecaironi.chatflow.data.ChatRepositoryImpl
import com.jaymecaironi.chatflow.data.socket.ChatSocket
import com.jaymecaironi.chatflow.data.socket.FakeBotSocket
import com.jaymecaironi.chatflow.domain.ChatRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val socket: ChatSocket = FakeBotSocket()

    val chatRepository: ChatRepository =
        ChatRepositoryImpl(socket, appScope).also { it.start() }
}
