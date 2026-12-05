package ui;

import websocket.messages.ServerMessage;

public interface ServerMessageHandler {

    void onServerMessage(ServerMessage message);

}
