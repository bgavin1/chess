package ui;

import chess.ChessBoard;
import chess.ChessGame;
import chess.ChessPiece;
import chess.ChessPosition;

import java.util.ArrayList;
import java.util.List;

public class BoardPrinter {

    public static void drawBoard(ChessBoard board, ChessGame.TeamColor perspective, List<ChessPosition> highlightedPositions) {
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

    public static String getPieceSymbol(ChessPiece piece) {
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
