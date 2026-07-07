package com.jaymecaironi.chatflow

import android.app.Application
import com.jaymecaironi.chatflow.di.AppContainer

class ChatFlowApp : Application() {
    val container: AppContainer by lazy { AppContainer() }
}
