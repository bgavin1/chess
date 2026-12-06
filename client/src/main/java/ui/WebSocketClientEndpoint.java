package ui;

import com.google.gson.Gson;
import jakarta.websocket.*;
import websocket.messages.ServerMessage;
import jakarta.websocket.CloseReason;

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

    @OnError
    public void onError(Session session, Throwable error) {
        System.out.println("WebSocket error: " + error.getMessage());
        error.printStackTrace();
    }

    @OnClose
    public void onClose(Session session, CloseReason reason) {
        System.out.println("Disconnected from server.");
        System.out.println("Close code: " + reason.getCloseCode());
        System.out.println("Close reason: " + reason.getReasonPhrase());
    }

    public Session getSession() {
        return session;
    }

}
