# ktor_chat_server

Real-time team chat built with Ktor WebSockets and a lightweight Slack-lite browser UI.

## Demo Description

`ktor_chat_server` is a portfolio-friendly sample that shows how to build a Kotlin backend with Ktor and pair it with a no-framework frontend for live chat. The server keeps active sessions in memory, broadcasts messages to all connected browsers, and emits join/leave notices so the room feels alive immediately.

## Screenshots

### UI Expectations

- A glassmorphism-style chat card centered on the page with a soft gradient background
- A connection bar with a display-name field and online/offline status pill
- A scrollable message list that visually distinguishes system notices and your own messages
- A bottom composer with message input and send button, plus automatic scrolling to the latest event

## Architecture

```mermaid
flowchart LR
    BrowserA["Browser Client A"] -->|WebSocket connect| Ktor["Ktor Netty Server"]
    BrowserB["Browser Client B"] -->|WebSocket connect| Ktor
    Ktor -->|register session| Room["In-memory ChatRoom"]
    Room -->|broadcast JSON events| BrowserA
    Room -->|broadcast JSON events| BrowserB
```

Architecture flow:

1. The browser loads the static HTML, CSS, and JavaScript assets served by Ktor.
2. The client opens a WebSocket connection to `/ws/chat` with a requested username.
3. `ChatRoom` assigns a unique in-memory participant session and sends a session event back to that client.
4. Every incoming chat payload is validated, normalized, and broadcast to all active sessions as JSON.
5. When a socket closes, the participant is removed from memory and a leave notification is broadcast.

## Tech Stack

- Kotlin 2.2.20
- Ktor 3.4.1
- Gradle 8.14.3 wrapper
- Netty engine
- kotlinx.serialization for JSON
- Plain HTML, CSS, and vanilla JavaScript frontend

## Features

- Real-time chat over WebSockets
- Broadcast delivery to every connected client
- Join and leave system notifications
- In-memory participant/session management
- Username de-duplication for overlapping display names
- Responsive Slack-lite interface with auto-scroll

## How To Run

### Prerequisites

- JDK 21

### Commands

```bash
./gradlew run
```

The server starts on `http://localhost:8080` by default. If port `8080` is already occupied, it automatically falls back to `http://localhost:8081`. You can override the port explicitly with the `PORT` environment variable.

## How To Connect

### Browser

Open the reported local URL, usually [http://localhost:8080](http://localhost:8080) or [http://localhost:8081](http://localhost:8081), in two tabs and connect with different display names.

### WebSocket Example

```javascript
const port = "8080"; // change to 8081 if the server fell back to that port
const socket = new WebSocket(`ws://localhost:${port}/ws/chat?username=Alice`);

socket.addEventListener("message", (event) => {
  console.log(JSON.parse(event.data));
});

socket.addEventListener("open", () => {
  socket.send(JSON.stringify({ message: "Hello from Alice" }));
});
```

## Future Improvements

- Persist message history in a database or cache
- Add chat rooms and private channels
- Add authentication and user presence tracking
- Add rate limiting and moderation controls
- Add containerization and deployment manifests
