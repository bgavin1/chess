package ui;

import com.google.gson.Gson;
import jakarta.websocket.ClientEndpoint;
import jakarta.websocket.OnClose;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import websocket.messages.ServerMessage;

@ClientEndpoint
public class WebSocketClientEndpoint {
    private Session session;
    private final Gson gson = new Gson();
    private final ServerMessageHandler messageHandler;

    public WebSocketClientEndpoint(ServerMessageHandler messageHandler) {
        this.messageHandler = messageHandler;
    }

    @OnOpen
    public void onOpen(Session session) {
        this.session = session;
        System.out.println("Connected to server!");
    }

    @OnMessage
    public void onMessage(String jsonString) {
        ServerMessage newMessage = gson.fromJson(jsonString, ServerMessage.class);
        messageHandler.onServerMessage(newMessage);
        System.out.println("Message from server: " + newMessage.getServerMessageType());
    }

    @OnClose
    public void onClose(Session session) {
        System.out.println("Disconnected from server.");
    }

    public Session getSession() {
        return session;
    }

}
