const state = {
    socket: null,
    username: "",
    connected: false,
};

const elements = {
    connectButton: document.getElementById("connect-button"),
    form: document.getElementById("chat-form"),
    messageInput: document.getElementById("message-input"),
    messageList: document.getElementById("message-list"),
    presenceDot: document.getElementById("presence-dot"),
    sendButton: document.getElementById("send-button"),
    status: document.getElementById("connection-status"),
    usernameInput: document.getElementById("username-input"),
};

const randomGuest = `Guest-${Math.random().toString(36).slice(2, 6)}`;
elements.usernameInput.value = randomGuest;
elements.messageInput.disabled = true;
elements.sendButton.disabled = true;

elements.connectButton.addEventListener("click", () => {
    if (state.connected) {
        disconnect();
        return;
    }

    connect();
});

elements.form.addEventListener("submit", (event) => {
    event.preventDefault();

    const message = elements.messageInput.value.trim();
    if (!message || !state.socket || state.socket.readyState !== WebSocket.OPEN) {
        return;
    }

    state.socket.send(JSON.stringify({ message }));
    elements.messageInput.value = "";
    elements.messageInput.focus();
});

function connect() {
    const username = elements.usernameInput.value.trim() || randomGuest;
    const protocol = window.location.protocol === "https:" ? "wss" : "ws";
    const socketUrl = `${protocol}://${window.location.host}/ws/chat?username=${encodeURIComponent(username)}`;

    setConnectionState(false, "Connecting...");
    const socket = new WebSocket(socketUrl);
    state.socket = socket;

    socket.addEventListener("open", () => {
        setConnectionState(true, "Connected");
    });

    socket.addEventListener("message", (event) => {
        const data = JSON.parse(event.data);
        if (data.type === "SESSION" && data.username) {
            state.username = data.username;
            elements.usernameInput.value = data.username;
        }

        appendMessage(data);
    });

    socket.addEventListener("close", () => {
        appendLocalSystemMessage("Connection closed");
        disconnect(false);
    });

    socket.addEventListener("error", () => {
        appendLocalSystemMessage("Unable to connect to the chat server");
        disconnect(false);
    });
}

function disconnect(shouldCloseSocket = true) {
    if (shouldCloseSocket && state.socket) {
        state.socket.close();
    }

    state.socket = null;
    state.connected = false;
    elements.messageInput.disabled = true;
    elements.sendButton.disabled = true;
    elements.connectButton.textContent = "Connect";
    elements.status.textContent = "Disconnected";
    elements.presenceDot.classList.remove("online");
}

function setConnectionState(connected, label) {
    state.connected = connected;
    elements.status.textContent = label;
    elements.presenceDot.classList.toggle("online", connected);
    elements.connectButton.textContent = connected ? "Disconnect" : "Connect";
    elements.messageInput.disabled = !connected;
    elements.sendButton.disabled = !connected;

    if (connected) {
        elements.messageInput.focus();
    }
}

function appendMessage(event) {
    const item = document.createElement("li");
    const isSystem = event.type !== "CHAT";
    const isSelf = !isSystem && event.username === state.username;

    item.className = `message-item${isSystem ? " system" : ""}${isSelf ? " self" : ""}`;

    const meta = document.createElement("div");
    meta.className = "message-meta";

    const author = document.createElement("span");
    author.className = "message-author";
    author.textContent = isSystem ? "System" : event.username ?? "Anonymous";

    const time = document.createElement("time");
    time.dateTime = event.timestamp;
    time.textContent = new Date(event.timestamp).toLocaleTimeString([], {
        hour: "2-digit",
        minute: "2-digit",
    });

    meta.append(author, time);

    const body = document.createElement("p");
    body.className = "message-body";
    body.textContent = event.message;

    item.append(meta, body);
    elements.messageList.append(item);
    elements.messageList.scrollTop = elements.messageList.scrollHeight;
}

function appendLocalSystemMessage(message) {
    appendMessage({
        type: "SYSTEM",
        message,
        timestamp: new Date().toISOString(),
    });
}
