package websocket;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import io.javalin.websocket.WsConnectContext;
import io.javalin.websocket.WsMessageContext;
import io.javalin.websocket.WsCloseContext;
import websocket.commands.UserGameCommand;

public class WebSocketHandler {

    public void onConnect(WsConnectContext connectContext) {

    }

    public void onMessage(WsMessageContext messageContext) {
        UserGameCommand command = new Gson().fromJson(messageContext.message(), UserGameCommand.class);
        if (command.getCommandType() == UserGameCommand.CommandType.CONNECT) {

        } else if (command.getCommandType() == UserGameCommand.CommandType.MAKE_MOVE) {

        } else if (command.getCommandType() == UserGameCommand.CommandType.LEAVE) {

        } else if (command.getCommandType() == UserGameCommand.CommandType.RESIGN) {

        }
    }

    public void onClose(WsCloseContext closeContext) {

    }

}
