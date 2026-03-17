package com.example.ktorchat.chat

import kotlinx.serialization.Serializable

@Serializable
data class ClientChatMessage(
    val message: String,
)

@Serializable
data class ServerChatEvent(
    val type: ChatEventType,
    val message: String,
    val username: String? = null,
    val activeUsers: Int,
    val timestamp: String,
)

@Serializable
enum class ChatEventType {
    SESSION,
    SYSTEM,
    CHAT,
}
