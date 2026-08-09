package com.chessbot.evaluation;

import com.github.bhlangonijr.chesslib.Board;
import com.github.bhlangonijr.chesslib.Piece;
import com.github.bhlangonijr.chesslib.PieceType;
import com.github.bhlangonijr.chesslib.Side;
import com.github.bhlangonijr.chesslib.Square;

/**
 * Classic piece-square tables (PST): a static bonus/penalty per piece type
 * and square, encouraging sensible piece placement (knights toward the
 * centre, king toward safety in the opening/middlegame, etc.).
 * <p>
 * Tables are written from White's point of view with rank 1 as the first
 * row (matching how they're usually printed in chess literature) and are
 * mirrored vertically for Black.
 */
public class PieceSquareEvaluator {

    // Each table is indexed [rank 0..7][file 0..7], rank 0 = rank 1 (White's back rank).
    private static final int[][] PAWN_TABLE = {
            {0, 0, 0, 0, 0, 0, 0, 0},
            {5, 10, 10, -20, -20, 10, 10, 5},
            {5, -5, -10, 0, 0, -10, -5, 5},
            {0, 0, 0, 20, 20, 0, 0, 0},
            {5, 5, 10, 25, 25, 10, 5, 5},
            {10, 10, 20, 30, 30, 20, 10, 10},
            {50, 50, 50, 50, 50, 50, 50, 50},
            {0, 0, 0, 0, 0, 0, 0, 0}
    };

    private static final int[][] KNIGHT_TABLE = {
            {-50, -40, -30, -30, -30, -30, -40, -50},
            {-40, -20, 0, 5, 5, 0, -20, -40},
            {-30, 5, 10, 15, 15, 10, 5, -30},
            {-30, 0, 15, 20, 20, 15, 0, -30},
            {-30, 5, 15, 20, 20, 15, 5, -30},
            {-30, 0, 10, 15, 15, 10, 0, -30},
            {-40, -20, 0, 0, 0, 0, -20, -40},
            {-50, -40, -30, -30, -30, -30, -40, -50}
    };

    private static final int[][] BISHOP_TABLE = {
            {-20, -10, -10, -10, -10, -10, -10, -20},
            {-10, 5, 0, 0, 0, 0, 5, -10},
            {-10, 10, 10, 10, 10, 10, 10, -10},
            {-10, 0, 10, 10, 10, 10, 0, -10},
            {-10, 5, 5, 10, 10, 5, 5, -10},
            {-10, 0, 5, 10, 10, 5, 0, -10},
            {-10, 0, 0, 0, 0, 0, 0, -10},
            {-20, -10, -10, -10, -10, -10, -10, -20}
    };

    private static final int[][] ROOK_TABLE = {
            {0, 0, 0, 5, 5, 0, 0, 0},
            {-5, 0, 0, 0, 0, 0, 0, -5},
            {-5, 0, 0, 0, 0, 0, 0, -5},
            {-5, 0, 0, 0, 0, 0, 0, -5},
            {-5, 0, 0, 0, 0, 0, 0, -5},
            {-5, 0, 0, 0, 0, 0, 0, -5},
            {5, 10, 10, 10, 10, 10, 10, 5},
            {0, 0, 0, 0, 0, 0, 0, 0}
    };

    private static final int[][] QUEEN_TABLE = {
            {-20, -10, -10, -5, -5, -10, -10, -20},
            {-10, 0, 5, 0, 0, 0, 0, -10},
            {-10, 5, 5, 5, 5, 5, 0, -10},
            {0, 0, 5, 5, 5, 5, 0, -5},
            {-5, 0, 5, 5, 5, 5, 0, -5},
            {-10, 0, 5, 5, 5, 5, 0, -10},
            {-10, 0, 0, 0, 0, 0, 0, -10},
            {-20, -10, -10, -5, -5, -10, -10, -20}
    };

    // King safety table for opening/middlegame: reward staying behind the pawn shield.
    private static final int[][] KING_MIDDLEGAME_TABLE = {
            {20, 30, 10, 0, 0, 10, 30, 20},
            {20, 20, 0, 0, 0, 0, 20, 20},
            {-10, -20, -20, -20, -20, -20, -20, -10},
            {-20, -30, -30, -40, -40, -30, -30, -20},
            {-30, -40, -40, -50, -50, -40, -40, -30},
            {-30, -40, -40, -50, -50, -40, -40, -30},
            {-30, -40, -40, -50, -50, -40, -40, -30},
            {-30, -40, -40, -50, -50, -40, -40, -30}
    };

    // King table for the endgame: reward centralisation instead of hiding.
    private static final int[][] KING_ENDGAME_TABLE = {
            {-50, -30, -30, -30, -30, -30, -30, -50},
            {-30, -30, 0, 0, 0, 0, -30, -30},
            {-30, -10, 20, 30, 30, 20, -10, -30},
            {-30, -10, 30, 40, 40, 30, -10, -30},
            {-30, -10, 30, 40, 40, 30, -10, -30},
            {-30, -10, 20, 30, 30, 20, -10, -30},
            {-30, -20, -10, 0, 0, -10, -20, -30},
            {-50, -40, -30, -20, -20, -30, -40, -50}
    };

    /**
     * Sums piece-square values for every piece on the board.
     *
     * @param endgame true once queens are off / material is low, so the king table switches
     */
    public int evaluate(Board board, boolean endgame) {
        int score = 0;
        for (Piece piece : Piece.allPieces) {
            if (piece == Piece.NONE) {
                continue;
            }
            long bitboard = board.getBitboard(piece);
            while (bitboard != 0L) {
                int squareIndex = Long.numberOfTrailingZeros(bitboard);
                bitboard &= bitboard - 1; // clear lowest set bit
                Square square = Square.squareAt(squareIndex);
                int value = valueAt(piece, square, endgame);
                score += piece.getPieceSide() == Side.WHITE ? value : -value;
            }
        }
        return score;
    }

    private int valueAt(Piece piece, Square square, boolean endgame) {
        int rank = square.getRank().ordinal(); // 0 = rank 1
        int file = square.getFile().ordinal(); // 0 = file a
        // Black uses the same table mirrored vertically (rank 8 <-> rank 1).
        int lookupRank = piece.getPieceSide() == Side.WHITE ? rank : 7 - rank;

        return switch (piece.getPieceType()) {
            case PAWN -> PAWN_TABLE[lookupRank][file];
            case KNIGHT -> KNIGHT_TABLE[lookupRank][file];
            case BISHOP -> BISHOP_TABLE[lookupRank][file];
            case ROOK -> ROOK_TABLE[lookupRank][file];
            case QUEEN -> QUEEN_TABLE[lookupRank][file];
            case KING -> endgame ? KING_ENDGAME_TABLE[lookupRank][file] : KING_MIDDLEGAME_TABLE[lookupRank][file];
            default -> 0;
        };
    }
}
