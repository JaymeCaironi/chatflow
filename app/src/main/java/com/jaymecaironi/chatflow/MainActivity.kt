package com.jaymecaironi.chatflow

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.jaymecaironi.chatflow.ui.chat.ChatScreen
import com.jaymecaironi.chatflow.ui.chat.ChatViewModel
import com.jaymecaironi.chatflow.ui.theme.ChatFlowTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as ChatFlowApp).container

        setContent {
            ChatFlowTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    ChatScreen(
                        viewModel = viewModel(
                            factory = ChatViewModel.factory(container.chatRepository)
                        )
                    )
                }
            }
        }
    }
}
