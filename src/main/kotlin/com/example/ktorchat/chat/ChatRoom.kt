package com.example.ktorchat.chat

import io.ktor.websocket.Frame
import io.ktor.websocket.WebSocketSession
import io.ktor.websocket.readText
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

class ChatRoom(
    private val json: Json = Json {
        ignoreUnknownKeys = true
    },
) {
    private val stateLock = Mutex()
    private val broadcastLock = Mutex()
    private val sessions = linkedMapOf<String, ChatParticipant>()

    suspend fun join(requestedUsername: String?, socket: WebSocketSession): ChatParticipant {
        val participant = stateLock.withLock {
            val username = nextAvailableUsername(requestedUsername)
            ChatParticipant(
                id = UUID.randomUUID().toString(),
                username = username,
                socket = socket,
            ).also { sessions[it.id] = it }
        }

        socket.sendSerialized(
            ServerChatEvent(
                type = ChatEventType.SESSION,
                message = "Connected as ${participant.username}",
                username = participant.username,
                activeUsers = activeUserCount(),
                timestamp = now(),
            ),
        )

        broadcastSystem("${participant.username} joined the room")
        return participant
    }

    suspend fun handleIncoming(participant: ChatParticipant, frame: Frame.Text) {
        val payload = runCatching {
            json.decodeFromString<ClientChatMessage>(frame.readText())
        }.getOrNull() ?: return

        val message = payload.message.cleanedMessage() ?: return
        broadcast(
            ServerChatEvent(
                type = ChatEventType.CHAT,
                message = message,
                username = participant.username,
                activeUsers = activeUserCount(),
                timestamp = now(),
            ),
        )
    }

    suspend fun leave(participant: ChatParticipant) {
        val removed = stateLock.withLock {
            sessions.remove(participant.id)
        } ?: return

        broadcastSystem("${removed.username} left the room")
    }

    suspend fun activeUserCount(): Int = stateLock.withLock { sessions.size }

    private suspend fun broadcastSystem(message: String) {
        broadcast(
            ServerChatEvent(
                type = ChatEventType.SYSTEM,
                message = message,
                activeUsers = activeUserCount(),
                timestamp = now(),
            ),
        )
    }

    private suspend fun broadcast(event: ServerChatEvent) {
        val payload = json.encodeToString(event)
        val recipients = stateLock.withLock { sessions.values.toList() }
        val staleIds = mutableListOf<String>()

        broadcastLock.withLock {
            recipients.forEach { participant ->
                val sendResult = runCatching {
                    participant.socket.send(Frame.Text(payload))
                }

                if (sendResult.isFailure) {
                    staleIds += participant.id
                }
            }
        }

        if (staleIds.isNotEmpty()) {
            stateLock.withLock {
                staleIds.forEach(sessions::remove)
            }
        }
    }

    private fun nextAvailableUsername(requestedUsername: String?): String {
        val baseName = requestedUsername.cleanedUsername()
        if (sessions.values.none { it.username == baseName }) {
            return baseName
        }

        var suffix = 2
        while (sessions.values.any { it.username == "$baseName-$suffix" }) {
            suffix += 1
        }
        return "$baseName-$suffix"
    }

    private fun String?.cleanedUsername(): String {
        val compact = this
            ?.trim()
            ?.replace(Regex("\\s+"), " ")
            ?.take(20)
            .orEmpty()

        return if (compact.isBlank()) {
            "Guest-${UUID.randomUUID().toString().take(4)}"
        } else {
            compact
        }
    }

    private fun String.cleanedMessage(): String? {
        val compact = trim().replace(Regex("\\s+"), " ").take(500)
        return compact.ifBlank { null }
    }

    private fun now(): String = Instant.now().toString()

    private suspend fun WebSocketSession.sendSerialized(event: ServerChatEvent) {
        send(Frame.Text(json.encodeToString(event)))
    }
}

data class ChatParticipant(
    val id: String,
    val username: String,
    val socket: WebSocketSession,
)
