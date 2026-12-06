package ui;

import chess.*;
import com.google.gson.Gson;
import jakarta.websocket.DeploymentException;
import websocket.commands.UserGameCommand;
import websocket.messages.ServerMessage;

import java.io.IOException;
import java.util.*;

import static java.lang.Character.getNumericValue;

public class GameplayUI implements ServerMessageHandler {

    private ChessGame currentGame;
    private ChessGame.TeamColor perspective;
    private WebSocketFacade webSocketFacade;
    private String authToken;
    private Integer gameID;
    private final Scanner scanner;

    public GameplayUI(ChessGame.TeamColor perspective, String authToken, Integer gameID, String serverUrl, Scanner scanner) {
        this.perspective = perspective;
        this.webSocketFacade = new WebSocketFacade(serverUrl, this);
        this.authToken = authToken;
        this.gameID = gameID;
        this.scanner = scanner;

    }


    @Override
    public void onServerMessage(ServerMessage message) {
        switch (message.getServerMessageType()) {
            case LOAD_GAME:
            currentGame = message.getGame();
            drawBoard(currentGame.getBoard(), perspective, List.of());
            break;

            case NOTIFICATION:
                System.out.println(message.getMessage());
            break;

            case ERROR:
                System.out.println(message.getErrorMessage());
            break;

        }

    }

    public void run() {
            String choice = "";
            while (!choice.equals("LEAVE")) {
                System.out.println("Please enter a command:");
                System.out.println("- Help");
                System.out.println("- Leave");
                System.out.println("- Redraw Chess Board: type 'Redraw'");
                System.out.println("- Make Move: type 'Move'");
                System.out.println("- Resign");
                System.out.println("- Highlight Legal Moves: type 'Highlight'");
                choice = scanner.nextLine().toUpperCase();
                if (choice.equals("LEAVE")) {
                    leave();
                } else if (choice.equals("REDRAW")) {
                    redraw();
                } else if (choice.equals("MOVE")) {
                    makeMove();
                } else if (choice.equals("RESIGN")) {
                    resign();
                } else if (choice.equals("HIGHLIGHT")) {
                    highlightMoves();
                } else if (choice.equals("HELP")) {
                    help();
                } else {
                    System.out.println("Invalid command. Try again");
                }
            }


    }

    public void startGame() throws DeploymentException, IOException {
        connect();
        sendConnectCommand();
        run();
    }

    public void connect() throws DeploymentException, IOException {
        webSocketFacade.connect();
    }

    public void sendConnectCommand() throws IOException {
        UserGameCommand command = new UserGameCommand(UserGameCommand.CommandType.CONNECT, authToken, gameID);
        String json = new Gson().toJson(command);
        webSocketFacade.sendCommand(json);
    }

    public void leave() {
        try {
            UserGameCommand command = new UserGameCommand(UserGameCommand.CommandType.LEAVE, authToken, gameID);
            String json = new Gson().toJson(command);
            webSocketFacade.sendCommand(json);
            webSocketFacade.disconnect();
        } catch (IOException e) {
            System.out.println("Leave failed: " + e.getMessage());
        }
    }

    public void redraw() {
        drawBoard(currentGame.getBoard(), perspective, List.of());
    }

    public void makeMove() {
        try {
            System.out.println("Which piece are you moving? (ex: 'e4'): ");
            String startPositionString = scanner.nextLine();
            ChessPosition startPosition = convertToPosition(startPositionString);
            System.out.println("Where are you moving to? (ex: 'f5'): ");
            String endPositionString = scanner.nextLine();
            ChessPosition endPosition = convertToPosition(endPositionString);

            ChessPiece myPiece = currentGame.getBoard().getPiece(startPosition);
            ChessGame.TeamColor myColor = myPiece.getTeamColor();
            ChessPiece.PieceType promotionPiece = null;
            boolean validInput = false;

            if (myPiece.getPieceType() == ChessPiece.PieceType.PAWN &&
                    myColor == ChessGame.TeamColor.WHITE &&
                    endPosition.getRow() == 8) {

                while (!validInput) {
                    System.out.println("What piece would you like to promote your pawn to? (Type 'QUEEN', 'ROOK', 'BISHOP', or 'KNIGHT'): ");
                    String promotionInput = scanner.nextLine().toUpperCase();
                    if (promotionInput.equals("QUEEN") || promotionInput.equals("ROOK") || promotionInput.equals("BISHOP") || promotionInput.equals("KNIGHT")) {
                        promotionPiece = ChessPiece.PieceType.valueOf(promotionInput);
                        validInput = true;
                    } else {
                        System.out.println("Invalid piece type. Try again");
                    }
                }
            } else if (myPiece.getPieceType() == ChessPiece.PieceType.PAWN &&
                    myColor == ChessGame.TeamColor.BLACK &&
                    endPosition.getRow() == 1) {

                while (!validInput) {
                    System.out.println("What piece would you like to promote your pawn to? (Type 'QUEEN', 'ROOK', 'BISHOP', or 'KNIGHT'): ");
                    String promotionInput = scanner.nextLine().toUpperCase();
                    if (promotionInput.equals("QUEEN") || promotionInput.equals("ROOK") || promotionInput.equals("BISHOP") || promotionInput.equals("KNIGHT")) {
                        promotionPiece = ChessPiece.PieceType.valueOf(promotionInput);
                        validInput = true;
                    } else {
                        System.out.println("Invalid piece type. Try again");
                    }
                }
            }
            ChessMove move = new ChessMove(startPosition, endPosition, promotionPiece);
            UserGameCommand command = new UserGameCommand(UserGameCommand.CommandType.MAKE_MOVE, authToken, gameID, move);
            String json = new Gson().toJson(command);
            webSocketFacade.sendCommand(json);
        } catch (IOException e) {
            System.out.println("Leave failed: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }

    public ChessPosition convertToPosition(String input) {
        if (input.length() != 2) {
            throw new IllegalArgumentException("Invalid chess position");
        }
        Map<Character, Integer> alphabet = Map.of(
                'a', 1, 'b', 2,
                'c', 3, 'd', 4,
                'e', 5, 'f', 6,
                'g', 7, 'h', 8);
        input = input.toLowerCase();
        Character letter = input.charAt(0);
        Integer row = getNumericValue(input.charAt(1));
        Integer col = alphabet.get(letter);

        if (col == null || col > 8 || col < 1 || row > 8 || row < 1) {
            throw new IllegalArgumentException("Invalid chess position");
        }

        return new ChessPosition(row, col);
    }

    public void resign() {
        try {
            UserGameCommand command = new UserGameCommand(UserGameCommand.CommandType.RESIGN, authToken, gameID);
            String json = new Gson().toJson(command);
            webSocketFacade.sendCommand(json);
        } catch (IOException e) {
            System.out.println("Leave failed: " + e.getMessage());
        }
    }

    public void highlightMoves() {
        try {
            System.out.println("Which piece would you like to see the moves for? (ex: 'e4'): ");
            String piece = scanner.nextLine();
            ChessPosition myPosition = convertToPosition(piece);
            Collection<ChessMove> myMoves = currentGame.validMoves(myPosition);
            if (myMoves == null) {
                System.out.println("Empty square chosen");
                highlightMoves();
                return;
            }
            List<ChessPosition> endMoves = new ArrayList<>();
            for (ChessMove move : myMoves) {
                endMoves.add(move.getEndPosition());
            }
            drawBoard(currentGame.getBoard(), perspective, endMoves);
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }

    public void help() {
        System.out.println("Leave: removes you from the game");
        System.out.println("Redraw: redraws the board in its current state");
        System.out.println("Make Move: Moves one of your pieces to a legal spot");
        System.out.println("Resign: If you think you cannot win, this ends the game");
        System.out.println("Highlight Legal Moves: Shows you all legal moves available to a certain piece");
        System.out.println();
    }

    public void drawBoard(ChessBoard board, ChessGame.TeamColor perspective, List<ChessPosition> highlightedPositions) {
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
                ChessPosition myPosition = new ChessPosition(row, col);
                ChessPiece myPiece = board.getPiece(myPosition);
                String myPieceLetter = getPieceSymbol(myPiece);

                if (highlightedPositions.contains(myPosition)) {
                    if ((row + col) % 2 == 0) {
                        System.out.print("\u001B[42m");
                    } else {
                        System.out.print("\u001B[102m");
                    }
                } else {
                    if ((row + col) % 2 == 0) {
                        System.out.print("\u001B[47m");
                    } else {
                        System.out.print("\u001B[43m");
                    }
                }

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
