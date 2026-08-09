package com.chessbot.evaluation;

import com.github.bhlangonijr.chesslib.Board;
import com.github.bhlangonijr.chesslib.Piece;
import com.github.bhlangonijr.chesslib.Side;
import com.github.bhlangonijr.chesslib.Square;
import com.chessbot.utils.Constants;

/**
 * A deliberately conservative king-safety heuristic: it does not try to
 * simulate mating attacks, only to discourage two well-known dangers —
 * a king with no pawn shield, and a king sitting on a square the opponent
 * already attacks.
 */
public class KingSafetyEvaluator {

    public int evaluate(Board board, boolean endgame) {
        if (endgame) {
            // King activity in the endgame is already rewarded by the piece-square
            // table; piling on more king-safety terms here would fight that table.
            return 0;
        }
        int score = 0;
        score += evaluateSide(board, Side.WHITE);
        score -= evaluateSide(board, Side.BLACK);
        return score;
    }

    private int evaluateSide(Board board, Side side) {
        Square kingSquare = board.getKingSquare(side);
        if (kingSquare == null) {
            return 0;
        }
        int score = pawnShieldScore(board, side, kingSquare);

        // Penalise a king sitting on a square already attacked by the opponent.
        if (board.squareAttackedBy(kingSquare, side.flip()) != 0L) {
            score -= Constants.KING_EXPOSED_PENALTY;
        }

        // Mild penalty for every enemy piece attacking a square directly around the king.
        score -= Constants.KING_ATTACK_ZONE_PENALTY * countAttacksNearKing(board, side, kingSquare);

        return score;
    }

    private int pawnShieldScore(Board board, Side side, Square kingSquare) {
        int kingFile = kingSquare.getFile().ordinal();
        int kingRank = kingSquare.getRank().ordinal();
        int shieldRank = side == Side.WHITE ? kingRank + 1 : kingRank - 1;
        if (shieldRank < 0 || shieldRank > 7) {
            return 0;
        }
        Piece friendlyPawn = side == Side.WHITE ? Piece.WHITE_PAWN : Piece.BLACK_PAWN;
        int shieldCount = 0;
        for (int file = Math.max(0, kingFile - 1); file <= Math.min(7, kingFile + 1); file++) {
            Square shieldSquare = squareAt(file, shieldRank);
            if (board.getPiece(shieldSquare) == friendlyPawn) {
                shieldCount++;
            }
        }
        return shieldCount * Constants.KING_SHIELD_BONUS;
    }

    private int countAttacksNearKing(Board board, Side side, Square kingSquare) {
        int kingFile = kingSquare.getFile().ordinal();
        int kingRank = kingSquare.getRank().ordinal();
        int attacks = 0;
        for (int file = Math.max(0, kingFile - 1); file <= Math.min(7, kingFile + 1); file++) {
            for (int rank = Math.max(0, kingRank - 1); rank <= Math.min(7, kingRank + 1); rank++) {
                Square square = squareAt(file, rank);
                if (square == kingSquare) {
                    continue;
                }
                if (board.squareAttackedBy(square, side.flip()) != 0L) {
                    attacks++;
                }
            }
        }
        return attacks;
    }

    private Square squareAt(int file, int rank) {
        return Square.squareAt(rank * 8 + file);
    }
}
