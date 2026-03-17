package com.example.ktorchat.plugins

import com.example.ktorchat.chat.ChatRoom
import io.ktor.server.application.Application
import io.ktor.server.http.content.staticResources
import io.ktor.server.response.respondResource
import io.ktor.server.response.respondText
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.websocket.webSocket
import io.ktor.websocket.Frame

fun Application.configureRouting(chatRoom: ChatRoom) {
    routing {
        get("/") {
            call.respondResource("static/index.html")
        }

        get("/health") {
            call.respondText("ok")
        }

        staticResources("/", "static")

        webSocket("/ws/chat") {
            val participant = chatRoom.join(
                requestedUsername = call.request.queryParameters["username"],
                socket = this,
            )

            try {
                for (frame in incoming) {
                    if (frame is Frame.Text) {
                        chatRoom.handleIncoming(participant, frame)
                    }
                }
            } finally {
                chatRoom.leave(participant)
            }
        }
    }
}
