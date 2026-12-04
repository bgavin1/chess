package websocket;

import com.google.gson.Gson;
import io.javalin.websocket.WsConnectContext;
import io.javalin.websocket.WsMessageContext;
import io.javalin.websocket.WsCloseContext;
import model.AuthData;
import model.GameData;
import service.GameService;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

import java.util.Set;

public class WebSocketHandler {
    private final GameService gameService;
    private final ConnectionManager connectionManager;

    public WebSocketHandler(GameService gameService, ConnectionManager connectionManager) {
        this.gameService = gameService;
        this.connectionManager = connectionManager;
    }

    public void onConnect(WsConnectContext connectContext) {

    }

    public void onMessage(WsMessageContext messageContext) {
        UserGameCommand command = new Gson().fromJson(messageContext.message(), UserGameCommand.class);
        if (command.getCommandType() == UserGameCommand.CommandType.CONNECT) {
            try {
                AuthData myAuth = gameService.getAuthenticatedUser(command.getAuthToken());
                GameData myGame = gameService.getGame(command.getGameID());
                Set<Connection> existingConnections = connectionManager.getConnections(myGame.gameID());
                String role = "";
                if (myAuth.username().equals(myGame.whiteUsername())) {
                    role = "White.";
                } else if (myAuth.username().equals(myGame.blackUsername())) {
                    role = "Black.";
                } else {
                    role = "an observer.";
                }
                ServerMessage notification = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION, myAuth.username() + " has joined the game as " + role);
                String notificationJson = new Gson().toJson(notification);
                for (Connection connection : existingConnections) {
                    connection.wsContext().send(notificationJson);
                }
                Connection connection = new Connection(messageContext, myAuth.username(), myGame.gameID());
                connectionManager.addConnection(connection);
                ServerMessage loadGameMessage = new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME, myGame.game());
                String json = new Gson().toJson(loadGameMessage);
                connection.wsContext().send(json);
            } catch (RuntimeException e) {
                ServerMessage error = new ServerMessage(ServerMessage.ServerMessageType.ERROR, e.getMessage());
                String errorJson = new Gson().toJson(error);
                messageContext.send(errorJson);
            }
        } else if (command.getCommandType() == UserGameCommand.CommandType.MAKE_MOVE) {

        } else if (command.getCommandType() == UserGameCommand.CommandType.LEAVE) {

        } else if (command.getCommandType() == UserGameCommand.CommandType.RESIGN) {

        }
    }

    public void onClose(WsCloseContext closeContext) {

    }

}
