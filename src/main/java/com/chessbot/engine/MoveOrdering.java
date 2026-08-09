package com.chessbot.engine;

import com.chessbot.evaluation.MaterialEvaluator;
import com.chessbot.utils.Constants;
import com.github.bhlangonijr.chesslib.Board;
import com.github.bhlangonijr.chesslib.Piece;
import com.github.bhlangonijr.chesslib.PieceType;
import com.github.bhlangonijr.chesslib.move.Move;

import java.util.List;

/**
 * Alpha-beta pruning is only as good as the order moves are tried in: a
 * search that happens to try the best move first prunes enormously more
 * than one that tries it last. This class scores every candidate move so
 * the search can try the most promising ones first, using (in priority
 * order):
 * <ol>
 *   <li>the best move remembered from the transposition table for this position</li>
 *   <li>promotions (favouring queen promotions)</li>
 *   <li>captures, ranked by MVV-LVA (Most Valuable Victim – Least Valuable Attacker)</li>
 *   <li>killer moves — quiet moves that caused a beta cutoff at the same ply in a sibling branch</li>
 *   <li>the history heuristic — quiet moves that have caused cutoffs elsewhere in the tree, most recently</li>
 * </ol>
 */
public class MoveOrdering {

    private static final int TT_MOVE_SCORE = 1_000_000;
    private static final int PROMOTION_BASE_SCORE = 900_000;
    private static final int CAPTURE_BASE_SCORE = 100_000;
    private static final int KILLER_1_SCORE = 80_000;
    private static final int KILLER_2_SCORE = 79_000;

    private static final int MAX_PLY = Constants.MAX_SEARCH_DEPTH + Constants.MAX_QUIESCENCE_DEPTH + 4;

    // Two killer-move slots per ply: quiet moves that recently caused a cutoff at this depth.
    private final Move[][] killerMoves = new Move[MAX_PLY][2];
    // History heuristic: [fromSquareIndex][toSquareIndex] -> accumulated "how often has this quiet move been good".
    private final int[][] historyScore = new int[64][64];

    /** Returns the move list sorted best-first, using the heuristics above. */
    public List<Move> order(Board board, List<Move> moves, Move ttMove, int ply) {
        moves.sort((a, b) -> Integer.compare(scoreMove(board, b, ttMove, ply), scoreMove(board, a, ttMove, ply)));
        return moves;
    }

    private int scoreMove(Board board, Move move, Move ttMove, int ply) {
        if (ttMove != null && move.equals(ttMove)) {
            return TT_MOVE_SCORE;
        }
        if (move.getPromotion() != null && move.getPromotion() != Piece.NONE) {
            return PROMOTION_BASE_SCORE + MaterialEvaluator.valueOf(move.getPromotion().getPieceType());
        }

        Piece captured = capturedPiece(board, move);
        if (captured != Piece.NONE) {
            Piece attacker = board.getPiece(move.getFrom());
            int victimValue = MaterialEvaluator.valueOf(captured.getPieceType());
            int attackerValue = attacker == Piece.NONE ? 0 : MaterialEvaluator.valueOf(attacker.getPieceType());
            // Multiply victim value so it always dominates the attacker term (classic MVV-LVA scaling).
            return CAPTURE_BASE_SCORE + victimValue * 16 - attackerValue;
        }

        if (ply < MAX_PLY) {
            if (move.equals(killerMoves[ply][0])) {
                return KILLER_1_SCORE;
            }
            if (move.equals(killerMoves[ply][1])) {
                return KILLER_2_SCORE;
            }
        }

        return historyScore[move.getFrom().ordinal()][move.getTo().ordinal()];
    }

    /** Returns the captured piece for a move, correctly handling en passant (where the target square is empty). */
    private Piece capturedPiece(Board board, Move move) {
        Piece direct = board.getPiece(move.getTo());
        if (direct != Piece.NONE) {
            return direct;
        }
        Piece mover = board.getPiece(move.getFrom());
        if (mover != Piece.NONE && mover.getPieceType() == PieceType.PAWN
                && move.getFrom().getFile() != move.getTo().getFile()) {
            // Diagonal pawn move onto an empty square can only be en passant.
            return mover.getPieceSide() == com.github.bhlangonijr.chesslib.Side.WHITE
                    ? Piece.BLACK_PAWN : Piece.WHITE_PAWN;
        }
        return Piece.NONE;
    }

    /** Called by the search after a quiet move causes a beta cutoff, so future siblings try it early too. */
    public void recordKillerMove(Move move, int ply) {
        if (ply >= MAX_PLY) {
            return;
        }
        if (!move.equals(killerMoves[ply][0])) {
            killerMoves[ply][1] = killerMoves[ply][0];
            killerMoves[ply][0] = move;
        }
    }

    /** Called by the search after a quiet move causes a beta cutoff, to reinforce the history heuristic. */
    public void recordHistoryScore(Move move, int depth) {
        historyScore[move.getFrom().ordinal()][move.getTo().ordinal()] += depth * depth;
    }

    /** Clears killer moves and history between separate games (keeping them across moves of the same game is fine/useful). */
    public void reset() {
        for (Move[] plyKillers : killerMoves) {
            plyKillers[0] = null;
            plyKillers[1] = null;
        }
        for (int[] row : historyScore) {
            java.util.Arrays.fill(row, 0);
        }
    }
}
