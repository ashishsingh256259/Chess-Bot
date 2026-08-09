package com.chessbot.evaluation;

import com.github.bhlangonijr.chesslib.Board;
import com.github.bhlangonijr.chesslib.PieceType;
import com.github.bhlangonijr.chesslib.Side;
import com.github.bhlangonijr.chesslib.move.Move;
import com.chessbot.utils.Constants;

import java.util.List;

/**
 * Rewards having more useful options on the board. More legal moves for a
 * side generally correlates with a more active, flexible position.
 * <p>
 * To keep this cheap (mobility is evaluated at every leaf node), pawn moves
 * are excluded from the count — pawn structure is already scored separately
 * by {@link PawnStructureEvaluator}, and counting every single pawn push
 * mostly adds noise rather than signal.
 */
public class MobilityEvaluator {

    public int evaluate(Board board) {
        Side original = board.getSideToMove();

        int whiteMobility = countUsefulMoves(board, Side.WHITE, original);
        int blackMobility = countUsefulMoves(board, Side.BLACK, original);

        return (whiteMobility - blackMobility) * Constants.MOBILITY_WEIGHT;
    }

    private int countUsefulMoves(Board board, Side side, Side original) {
        List<Move> moves;
        if (side == original) {
            moves = board.legalMoves();
        } else {
            // Cheaply approximate the other side's mobility with pseudo-legal moves
            // (flipping side-to-move and doing a full legal-move generation for both
            // sides on every leaf would roughly double evaluation cost for a
            // heuristic that does not need to be exact).
            board.setSideToMove(side);
            moves = board.pseudoLegalMoves();
            board.setSideToMove(original);
        }

        int count = 0;
        for (Move move : moves) {
            if (board.getPiece(move.getFrom()).getPieceType() != PieceType.PAWN) {
                count++;
            }
        }
        return count;
    }
}
