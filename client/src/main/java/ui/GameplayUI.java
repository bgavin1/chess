package ui;

import chess.ChessBoard;
import chess.ChessPiece;
import chess.ChessPosition;
import com.google.gson.Gson;
import jakarta.websocket.DeploymentException;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;
import chess.ChessGame;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class GameplayUI implements ServerMessageHandler {

    private ChessGame currentGame;
    private ChessGame.TeamColor perspective;
    private WebSocketFacade webSocketFacade;
    private String authToken;
    private Integer gameID;

    public GameplayUI(ChessGame.TeamColor perspective, String authToken, Integer gameID, String serverUrl) {
        this.perspective = perspective;
        this.webSocketFacade = new WebSocketFacade(serverUrl, this);
        this.authToken = authToken;
        this.gameID = gameID;
    }


    @Override
    public void onServerMessage(ServerMessage message) {
        switch (message.getServerMessageType()) {
            case LOAD_GAME:
            currentGame = message.getGame();
            drawBoard(currentGame.getBoard(), perspective);
            break;

            case NOTIFICATION:
            break;

            case ERROR:
            break;

        }

    }

    public void startGame() throws DeploymentException, IOException {
        connect();
        sendConnectCommand();
    }

    public void connect() throws DeploymentException, IOException {
        webSocketFacade.connect();
    }

    public void sendConnectCommand() throws IOException {
        UserGameCommand command = new UserGameCommand(UserGameCommand.CommandType.CONNECT, authToken, gameID);
        String json = new Gson().toJson(command);
        webSocketFacade.sendCommand(json);
    }

    public void drawBoard(ChessBoard board, ChessGame.TeamColor perspective) {
        List<Character> columns = new ArrayList<>(List.of('a', 'b', 'c', 'd', 'e', 'f', 'g', 'h'));
        int rowStart;
        int rowEnd;
        int rowChange;
        int colStart;
        int colEnd;
        int colChange;

        if (perspective == ChessGame.TeamColor.WHITE) {
            rowStart = 8;
            rowEnd = 1;
            rowChange = -1;
            colStart = 1;
            colEnd = 8;
            colChange = 1;
        } else {
            columns = columns.reversed();
            rowStart = 1;
            rowEnd = 8;
            rowChange = 1;
            colStart = 8;
            colEnd = 1;
            colChange = -1;
        }
        System.out.print("   ");
        for (char item : columns) {
            System.out.print(" " + item + " ");
        }
        System.out.println();
        for (int row = rowStart;  rowChange * (row - rowEnd) <= 0; row += rowChange) {
            System.out.print(" " + row + " ");
            for (int col = colStart; colChange * (col - colEnd) <= 0; col += colChange) {

                if ((row + col) % 2 == 0) {
                    System.out.print("\u001B[43m");
                } else {
                    System.out.print("\u001B[47m");
                }
                ChessPosition myPosition = new ChessPosition(row, col);
                ChessPiece myPiece = board.getPiece(myPosition);
                String myPieceLetter = getPieceSymbol(myPiece);
                if (myPiece != null) {
                    if (myPiece.getTeamColor() == ChessGame.TeamColor.WHITE) {
                        System.out.print("\u001B[31m");
                    } else {
                        System.out.print("\u001B[34m");
                    }
                }
                System.out.print(" " + myPieceLetter + " ");
                System.out.print("\u001B[0m");
            }
            System.out.print(" " + row + " ");
            System.out.println();
        }
        System.out.print("   ");
        for (char item : columns) {
            System.out.print(" " + item + " ");
        }
        System.out.println();
    }

    public String getPieceSymbol(ChessPiece piece) {
        if (piece == null) {
            return " ";
        } else if (piece.getPieceType() == ChessPiece.PieceType.KING) {
            return "K";
        } else if (piece.getPieceType() == ChessPiece.PieceType.QUEEN) {
            return "Q";
        } else if (piece.getPieceType() == ChessPiece.PieceType.BISHOP) {
            return "B";
        } else if (piece.getPieceType() == ChessPiece.PieceType.KNIGHT) {
            return "N";
        } else if (piece.getPieceType() == ChessPiece.PieceType.ROOK) {
            return "R";
        } else {
            return "P";
        }
    }

}
