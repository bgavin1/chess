package websocket;

import chess.ChessGame;
import chess.ChessPiece;
import chess.ChessPosition;
import chess.InvalidMoveException;
import com.google.gson.Gson;
import io.javalin.websocket.WsConnectContext;
import io.javalin.websocket.WsMessageContext;
import io.javalin.websocket.WsCloseContext;
import model.AuthData;
import model.GameData;
import service.GameService;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

import java.util.Map;
import java.util.Set;

import static java.lang.Character.getNumericValue;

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
        UserGameCommand command = new Gson().fromJson(
                messageContext.message(), UserGameCommand.class);

        switch (command.getCommandType()) {
            case CONNECT -> handleConnect(command, messageContext);
            case MAKE_MOVE -> handleMakeMove(command, messageContext);
            case LEAVE -> handleLeave(command, messageContext);
            case RESIGN -> handleResign(command, messageContext);
        }
    }

    private void handleConnect(UserGameCommand command, WsMessageContext messageContext) {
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
            ServerMessage notification = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                    myAuth.username() + " has joined the game as " + role);
            String notificationJson = new Gson().toJson(notification);
            for (Connection connection : existingConnections) {
                connection.wsContext().send(notificationJson);
            }
            Connection connection = new Connection(messageContext, myAuth.username(), myGame.gameID());
            connectionManager.addConnection(connection);
            System.out.println("Connections for game: " +
                    connectionManager.getConnections(myGame.gameID()).size());
            ServerMessage loadGameMessage = new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME, myGame.game());
            String json = new Gson().toJson(loadGameMessage);
            connection.wsContext().send(json);
        } catch (RuntimeException e) {
            ServerMessage error = new ServerMessage(ServerMessage.ServerMessageType.ERROR, e.getMessage());
            String errorJson = new Gson().toJson(error);
            messageContext.send(errorJson);
        }
    }

    private void handleMakeMove(UserGameCommand command, WsMessageContext messageContext) {
        try {
            AuthData myAuth = gameService.getAuthenticatedUser(command.getAuthToken());
            GameData myGame = gameService.getGame(command.getGameID());
            boolean isWhiteTurn = myGame.game().getTeamTurn() == ChessGame.TeamColor.WHITE;
            boolean correctPlayer;
            if (isWhiteTurn) {
                correctPlayer = myAuth.username().equals(myGame.whiteUsername());
            } else {
                correctPlayer = myAuth.username().equals(myGame.blackUsername());
            }
            if (myAuth.username().equals(myGame.whiteUsername()) || myAuth.username().equals(myGame.blackUsername())) {
                if (correctPlayer) {
                    processMove(myAuth, myGame, command, messageContext);
                } else {
                    ServerMessage error = new ServerMessage(
                            ServerMessage.ServerMessageType.ERROR,
                            "It is not your turn.");
                    String errorJson = new Gson().toJson(error);
                    messageContext.send(errorJson);
                }
            } else {
                ServerMessage error = new ServerMessage(
                        ServerMessage.ServerMessageType.ERROR,
                        "Observers cannot make moves.");
                String errorJson = new Gson().toJson(error);
                messageContext.send(errorJson);
            }
        } catch (RuntimeException e) {
            ServerMessage error = new ServerMessage(
                    ServerMessage.ServerMessageType.ERROR, e.getMessage());
            String errorJson = new Gson().toJson(error);
            messageContext.send(errorJson);
        }
    }

    private void processMove(AuthData myAuth, GameData myGame, UserGameCommand command, WsMessageContext messageContext) {
        try {
            if (myGame.game().isInCheckmate(myGame.game().getTeamTurn())
                    || myGame.game().isInStalemate(myGame.game().getTeamTurn())
                    || myGame.game().isGameOver()) {
                ServerMessage gameEndError = new ServerMessage(ServerMessage.ServerMessageType.ERROR,
                        "ERROR: The game has ended. No more moves can be made.");
                String gameEndErrorJson = new Gson().toJson(gameEndError);
                messageContext.send(gameEndErrorJson);
            } else {
                ChessPiece myPiece = myGame.game().getBoard().getPiece(command.getMove().getStartPosition());
                myGame.game().makeMove(command.getMove());
                gameService.updateGame(myGame);
                Set<Connection> existingConnections = connectionManager.getConnections(myGame.gameID());
                ServerMessage loadGameMessage = new ServerMessage(ServerMessage.ServerMessageType.LOAD_GAME, myGame.game());
                String json = new Gson().toJson(loadGameMessage);
                ServerMessage notification = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                        myAuth.username() + " has moved his " + myPiece.getPieceType()
                                + " from " + chessPositionToString(command.getMove().getStartPosition())
                                + " to " + chessPositionToString(command.getMove().getEndPosition()));
                String notificationJson = new Gson().toJson(notification);
                for (Connection connection : existingConnections) {
                    if (!connection.wsContext().equals(messageContext)) {
                        connection.wsContext().send(notificationJson);
                    }
                    connection.wsContext().send(json);
                }
                if (myGame.game().isInCheckmate(myGame.game().getTeamTurn())) {
                    ServerMessage checkmateNotification = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                            myAuth.username() + " has won!");
                    String checkmateJson = new Gson().toJson(checkmateNotification);
                    for (Connection connection : existingConnections) {
                        connection.wsContext().send(checkmateJson);
                    }
                } else if (myGame.game().isInCheck(myGame.game().getTeamTurn())) {
                    ServerMessage checkNotification = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                            myAuth.username() + " has the other player in check.");
                    String checkJson = new Gson().toJson(checkNotification);
                    for (Connection connection : existingConnections) {
                        connection.wsContext().send(checkJson);
                    }
                } else if (myGame.game().isInStalemate(myGame.game().getTeamTurn())) {
                    ServerMessage stalemateNotification = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                            "The game has reached a stalemate");
                    String stalemateJson = new Gson().toJson(stalemateNotification);
                    for (Connection connection : existingConnections) {
                        connection.wsContext().send(stalemateJson);
                    }
                }
            }

        } catch (InvalidMoveException e) {
            ServerMessage error = new ServerMessage(
                    ServerMessage.ServerMessageType.ERROR, e.getMessage());
            String errorJson = new Gson().toJson(error);
            messageContext.send(errorJson);
        }
    }

    public String chessPositionToString(ChessPosition position) {
        String row = String.valueOf(position.getRow());
        Integer col = position.getColumn();
        Map<Integer, Character> alphabet = Map.of(
                1, 'a', 2, 'b',
                3, 'c', 4, 'd',
                5, 'e', 6, 'f',
                7, 'g', 8, 'h');
        Character letterCol = alphabet.get(col);

        return letterCol + row;
    }


    private void handleLeave(UserGameCommand command, WsMessageContext messageContext) {
        try {
            AuthData myAuth = gameService.getAuthenticatedUser(command.getAuthToken());
            GameData myGame = gameService.getGame(command.getGameID());
            Set<Connection> existingConnections = connectionManager.getConnections(myGame.gameID());
            ServerMessage leaveNotification = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                    myAuth.username() + " has left the game.");
            String leaveJson = new Gson().toJson(leaveNotification);
            if (myAuth.username().equals(myGame.whiteUsername())) {
                GameData updatedGame = new GameData(myGame.gameID(), null, myGame.blackUsername(), myGame.gameName(), myGame.game());
                gameService.updateGame(updatedGame);
            } else if (myAuth.username().equals(myGame.blackUsername())) {
                GameData updatedGame = new GameData(myGame.gameID(), myGame.whiteUsername(), null, myGame.gameName(), myGame.game());
                gameService.updateGame(updatedGame);
            }
            Connection connectionToRemove = null;
            for (Connection connection : existingConnections) {
                if (connection.username().equals(myAuth.username())) {
                    connectionToRemove = connection;
                }
            }
            if (connectionToRemove != null) {
                connectionManager.removeConnection(connectionToRemove);
            }
            for (Connection connection : existingConnections) {
                connection.wsContext().send(leaveJson);
            }

        } catch (RuntimeException e) {
            ServerMessage error = new ServerMessage(
                    ServerMessage.ServerMessageType.ERROR, e.getMessage());
            String errorJson = new Gson().toJson(error);
            messageContext.send(errorJson);
        }
    }


    private void handleResign(UserGameCommand command, WsMessageContext messageContext) {
        try {
            AuthData myAuth = gameService.getAuthenticatedUser(command.getAuthToken());
            GameData myGame = gameService.getGame(command.getGameID());
            if (myAuth.username().equals(myGame.whiteUsername()) || myAuth.username().equals(myGame.blackUsername())) {
                if (!myGame.game().isGameOver()) {
                    myGame.game().endGame();
                    gameService.updateGame(myGame);
                    Set<Connection> existingConnections = connectionManager.getConnections(myGame.gameID());
                    ServerMessage resignNotification = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                            myAuth.username() + " has resigned.");
                    String resignJson = new Gson().toJson(resignNotification);
                    for (Connection connection : existingConnections) {
                        connection.wsContext().send(resignJson);
                    }
                } else {
                    ServerMessage error = new ServerMessage(ServerMessage.ServerMessageType.ERROR, "Game has already ended.");
                    String errorJson = new Gson().toJson(error);
                    messageContext.send(errorJson);
                }
            } else {
                ServerMessage error = new ServerMessage(ServerMessage.ServerMessageType.ERROR, "Observers cannot resign.");
                String errorJson = new Gson().toJson(error);
                messageContext.send(errorJson);
            }
        } catch (RuntimeException e) {
            ServerMessage error = new ServerMessage(
                    ServerMessage.ServerMessageType.ERROR, e.getMessage());
            String errorJson = new Gson().toJson(error);
            messageContext.send(errorJson);
        }
    }


    public void onClose(WsCloseContext closeContext) {
        Connection myConnection = connectionManager.searchAllConnections(closeContext);
        if (myConnection != null) {
            Set<Connection> existingConnections = connectionManager.getConnections(myConnection.gameID());
            ServerMessage leaveNotification = new ServerMessage(ServerMessage.ServerMessageType.NOTIFICATION,
                    myConnection.username() + " has disconnected.");
            String leaveJson = new Gson().toJson(leaveNotification);
            connectionManager.removeConnection(myConnection);
            for (Connection connection : existingConnections) {
                connection.wsContext().send(leaveJson);

            }
        }
    }



}





