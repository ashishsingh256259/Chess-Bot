package com.chessbot.evaluation;

import com.github.bhlangonijr.chesslib.Board;
import com.github.bhlangonijr.chesslib.Piece;
import com.github.bhlangonijr.chesslib.PieceType;
import com.github.bhlangonijr.chesslib.Side;
import com.chessbot.utils.Constants;

/**
 * Counts material on the board and awards the bishop-pair bonus.
 * Everything is returned from White's perspective (positive = good for White).
 */
public class MaterialEvaluator {

    /** Pure material count: sum of piece values, White minus Black. */
    public int evaluateMaterial(Board board) {
        int score = 0;
        for (Piece piece : Piece.allPieces) {
            if (piece == Piece.NONE) {
                continue;
            }
            int count = Long.bitCount(board.getBitboard(piece));
            if (count == 0) {
                continue;
            }
            int value = valueOf(piece.getPieceType());
            score += piece.getPieceSide() == Side.WHITE ? value * count : -value * count;
        }
        return score;
    }

    /** Small bonus for owning both bishops (they cover complementary colour complexes). */
    public int evaluateBishopPair(Board board) {
        int score = 0;
        if (Long.bitCount(board.getBitboard(Piece.WHITE_BISHOP)) >= 2) {
            score += Constants.BISHOP_PAIR_BONUS;
        }
        if (Long.bitCount(board.getBitboard(Piece.BLACK_BISHOP)) >= 2) {
            score -= Constants.BISHOP_PAIR_BONUS;
        }
        return score;
    }

    public static int valueOf(PieceType type) {
        return switch (type) {
            case PAWN -> Constants.PAWN_VALUE;
            case KNIGHT -> Constants.KNIGHT_VALUE;
            case BISHOP -> Constants.BISHOP_VALUE;
            case ROOK -> Constants.ROOK_VALUE;
            case QUEEN -> Constants.QUEEN_VALUE;
            case KING -> Constants.KING_VALUE;
            default -> 0;
        };
    }
}
