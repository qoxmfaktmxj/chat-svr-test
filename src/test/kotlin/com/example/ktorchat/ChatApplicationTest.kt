package com.example.ktorchat

import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.client.plugins.websocket.DefaultClientWebSocketSession
import io.ktor.client.plugins.websocket.webSocketSession
import io.ktor.client.request.get
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpStatusCode
import io.ktor.server.testing.testApplication
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.withTimeout
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.seconds

class ChatApplicationTest {
    @Test
    fun `root serves the chat ui`() = testApplication {
        application {
            module()
        }

        val response = client.get("/")

        assertEquals(HttpStatusCode.OK, response.status)
        assertTrue(response.bodyAsText().contains("Slack-lite team room"))
    }

    @Test
    fun `websocket broadcasts chat messages`() = testApplication {
        application {
            module()
        }

        val socketClient = createClient {
            install(WebSockets)
        }

        val alice = socketClient.webSocketSession("/ws/chat?username=Alice")
        val bob = socketClient.webSocketSession("/ws/chat?username=Bob")

        repeat(3) { assertIs<Frame.Text>(alice.incoming.receive()) }
        repeat(2) { assertIs<Frame.Text>(bob.incoming.receive()) }

        alice.send(Frame.Text("""{"message":"Hello from Alice"}"""))

        val aliceEvent = alice.awaitMessageContaining("Hello from Alice")
        val bobEvent = bob.awaitMessageContaining("Hello from Alice")

        assertTrue(aliceEvent.contains("Hello from Alice"))
        assertTrue(bobEvent.contains("Hello from Alice"))
    }

    private suspend fun DefaultClientWebSocketSession.awaitMessageContaining(expected: String): String {
        var matched = ""

        withTimeout(5.seconds) {
            while (matched.isEmpty()) {
                val text = assertIs<Frame.Text>(incoming.receive()).readText()
                if (text.contains(expected)) {
                    matched = text
                }
            }
        }

        return matched
    }
}
