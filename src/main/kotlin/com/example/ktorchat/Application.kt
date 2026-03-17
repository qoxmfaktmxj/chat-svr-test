package com.example.ktorchat

import com.example.ktorchat.chat.ChatRoom
import com.example.ktorchat.plugins.configureHTTP
import com.example.ktorchat.plugins.configureMonitoring
import com.example.ktorchat.plugins.configureRouting
import com.example.ktorchat.plugins.configureSerialization
import com.example.ktorchat.plugins.configureSockets
import io.ktor.server.engine.embeddedServer
import io.ktor.server.netty.Netty
import io.ktor.server.application.Application
import java.net.InetSocketAddress
import java.net.ServerSocket

fun main() {
    val port = resolvePort()

    embeddedServer(
        factory = Netty,
        port = port,
        host = "0.0.0.0",
        module = Application::module,
    ).start(wait = true)
}

fun Application.module() {
    val chatRoom = ChatRoom()

    configureMonitoring()
    configureHTTP()
    configureSerialization()
    configureSockets()
    configureRouting(chatRoom)
}

private fun resolvePort(): Int {
    val configuredPort = System.getenv("PORT")?.toIntOrNull()
    if (configuredPort != null) {
        return configuredPort
    }

    return if (isPortAvailable(8080)) 8080 else 8081
}

private fun isPortAvailable(port: Int): Boolean =
    runCatching {
        ServerSocket().use { serverSocket ->
            serverSocket.reuseAddress = true
            serverSocket.bind(InetSocketAddress("0.0.0.0", port))
        }
        true
    }.getOrDefault(false)
