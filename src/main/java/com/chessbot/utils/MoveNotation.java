package com.chessbot.utils;

import com.github.bhlangonijr.chesslib.Piece;
import com.github.bhlangonijr.chesslib.Side;
import com.github.bhlangonijr.chesslib.Square;
import com.github.bhlangonijr.chesslib.move.Move;

import java.util.regex.Pattern;

/**
 * Small helper around UCI-style move text ("e2e4", "e7e8q").
 * <p>
 * Chesslib already has {@code Board.fromUci}/{@code Board.toUci}, but those
 * require a board instance. This class provides stateless helpers for
 * validating and formatting move strings, and is the single place the rest
 * of the codebase goes to talk about "the UCI format" so that format is not
 * duplicated all over the place.
 */
public final class MoveNotation {

    private static final Pattern UCI_PATTERN =
            Pattern.compile("^[a-h][1-8][a-h][1-8][qrbn]?$");

    private MoveNotation() {
    }

    /** True if the text looks like a syntactically valid UCI move (does not check legality). */
    public static boolean isValidUciFormat(String text) {
        if (text == null) {
            return false;
        }
        return UCI_PATTERN.matcher(text.trim().toLowerCase()).matches();
    }

    /**
     * Builds a chesslib {@link Move} straight from UCI text, without needing a board.
     * Promotion piece defaults to queen when a promotion square is reached but no
     * piece letter was supplied (matches common UCI engine behaviour).
     */
    public static Move fromUci(String uci, Side sideToMove) {
        if (!isValidUciFormat(uci)) {
            throw new IllegalArgumentException("Not a valid UCI move: " + uci);
        }
        String text = uci.trim().toLowerCase();
        Square from = Square.fromValue(text.substring(0, 2).toUpperCase());
        Square to = Square.fromValue(text.substring(2, 4).toUpperCase());

        Piece promotion = Piece.NONE;
        if (text.length() == 5) {
            promotion = promotionPieceFor(text.charAt(4), sideToMove);
        }
        return new Move(from, to, promotion);
    }

    /** Renders a chesslib {@link Move} back to UCI text (e.g. "e7e8q"). */
    public static String toUci(Move move) {
        StringBuilder sb = new StringBuilder();
        sb.append(move.getFrom().toString().toLowerCase());
        sb.append(move.getTo().toString().toLowerCase());
        if (move.getPromotion() != null && move.getPromotion() != Piece.NONE) {
            sb.append(Character.toLowerCase(move.getPromotion().getFenSymbol().charAt(0)));
        }
        return sb.toString();
    }

    private static Piece promotionPieceFor(char letter, Side side) {
        boolean white = side == Side.WHITE;
        return switch (Character.toLowerCase(letter)) {
            case 'q' -> white ? Piece.WHITE_QUEEN : Piece.BLACK_QUEEN;
            case 'r' -> white ? Piece.WHITE_ROOK : Piece.BLACK_ROOK;
            case 'b' -> white ? Piece.WHITE_BISHOP : Piece.BLACK_BISHOP;
            case 'n' -> white ? Piece.WHITE_KNIGHT : Piece.BLACK_KNIGHT;
            default -> throw new IllegalArgumentException("Unknown promotion piece: " + letter);
        };
    }
}
