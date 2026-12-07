package ui;

import chess.ChessGame;
import chess.ChessPiece;
import chess.ChessPosition;
import jakarta.websocket.DeploymentException;
import model.CreateGameResult;
import model.GameResultData;
import model.ListGamesResult;
import model.LoginResult;
import chess.ChessBoard;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;

import static org.junit.jupiter.params.shadow.com.univocity.parsers.conversions.Conversions.toUpperCase;

public class PostLoginUI {

    private final ServerFacade serverFacade;
    private final Scanner scanner;
    private final String username;
    private final String authToken;

    public PostLoginUI(ServerFacade serverFacade, Scanner scanner, String username, String authToken) {
        this.serverFacade = serverFacade;
        this.scanner = scanner;
        this.username = username;
        this.authToken = authToken;
    }

    public void run() {
        String choice = "";
        while (!choice.equals("LOGOUT")) {
            System.out.printf("Welcome, %s! ", username);
            System.out.println("Please enter a command:");
            System.out.println("- Help");
            System.out.println("- Logout");
            System.out.println("- Create a Game: type 'Create'");
            System.out.println("- List all Games: type 'List'");
            System.out.println("- Play a Game: type 'Play'");
            System.out.println("- Observe a Game: type 'Observe'");
            choice = scanner.nextLine().toUpperCase();
            if (choice.equals("LOGOUT")) {
                logout();
            } else if (choice.equals("CREATE")) {
                createGame();
            } else if (choice.equals("LIST")) {
                listGames();
            } else if (choice.equals("PLAY")) {
                playGame();
            } else if (choice.equals("OBSERVE")) {
                observeGame();
            } else if (choice.equals("HELP")) {
                help();
            } else {
                System.out.println("Invalid command. Try again");
            }
        }
    }

    public void help() {
        System.out.println("Logout: Logs you out");
        System.out.println("Create a Game: Starts a new game");
        System.out.println("List all Games: Shows you a list of all ongoing games");
        System.out.println("Play a Game: Join an existing game");
        System.out.println("Observe a Game: Lets you watch an ongoing game");
        System.out.println();
    }

    public void logout() {
        try {
            serverFacade.logout(authToken);
        } catch (RuntimeException e) {
            System.out.println("Logout failed: " + e.getMessage());
        }
    }

    public void createGame() {
        System.out.println("Name your game: ");
        String gameName = scanner.nextLine();

        try {
            CreateGameResult result = serverFacade.createGame(gameName, authToken);
            System.out.println("Game created!");
        } catch (RuntimeException e) {
            System.out.println("Create Game failure: " + e.getMessage());
        }
    }

    public ListGamesResult listGames() {
        try {
            ListGamesResult result = serverFacade.listGames(authToken);

            int number = 1;
            for (GameResultData game : result.games()) {
                String white = (game.whiteUsername() == null ? "Available" : game.whiteUsername());
                String black = (game.blackUsername() == null ? "Available" : game.blackUsername());

                System.out.println(number + ". " + game.gameName()
                        + "- White: " + white + ", Black: " + black);
                number++;
            }
            return result;
        } catch (RuntimeException e) {
            System.out.println("Failure to list games: " + e.getMessage());
            return null;
        }
    }

    public void playGame() {
        try {
            ListGamesResult result = listGames();
            System.out.println("What number is your game in the list? ");
            int number;
            try {
                number = Integer.parseInt(scanner.nextLine());
            } catch (NumberFormatException e) {
                throw new RuntimeException("Please enter a valid game number");
            }
            System.out.println("What color would you like to be? ");
            String playerColor = scanner.nextLine().toUpperCase();

            List<GameResultData> games = new ArrayList<>(result.games());
            if (number > games.size() || number < 1) {
                throw new RuntimeException("Invalid list number chosen");
            }
            Integer gameID = games.get(number - 1).gameID();

            serverFacade.playGame(playerColor, gameID, authToken);
            System.out.println("Game joined!");
            ChessGame.TeamColor color = ChessGame.TeamColor.valueOf(playerColor);
            GameplayUI gameplayUI = new GameplayUI(color, authToken, gameID, "ws://localhost:8080/ws", scanner);
            gameplayUI.startGame();
        } catch (RuntimeException e) {
            System.out.println(e.getMessage());
        } catch (DeploymentException | IOException e) {
            System.out.println("WebSocket connection failed: " + e.getMessage());
        }
    }

    public void observeGame() {
        try {
            ChessGame game = new ChessGame();
            ListGamesResult result = listGames();
            System.out.println("What number is your game in the list? ");
            int number = Integer.parseInt(scanner.nextLine());

            List<GameResultData> games = new ArrayList<>(result.games());
            Integer gameID = games.get(number - 1).gameID();

            serverFacade.observeGame(gameID);
            System.out.println("Game selected: " + games.get(number - 1).gameName());
            GameplayUI gameplayUI = new GameplayUI(ChessGame.TeamColor.WHITE, authToken, gameID,
                    "ws://localhost:8080/ws", scanner);
            gameplayUI.startGame();
        } catch (RuntimeException e) {
            System.out.println("Failure to observe game: invalid list number chosen");

        } catch (DeploymentException f) {
            System.out.println("Deployment Exception");

        } catch (IOException f) {
            System.out.println("IO Exception");

        }
    }



}
