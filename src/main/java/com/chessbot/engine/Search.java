package com.chessbot.engine;

import com.chessbot.evaluation.Evaluator;
import com.chessbot.utils.Constants;
import com.github.bhlangonijr.chesslib.Board;
import com.github.bhlangonijr.chesslib.Piece;
import com.github.bhlangonijr.chesslib.Side;
import com.github.bhlangonijr.chesslib.move.Move;

import java.util.List;

/**
 * Our own chess search: Negamax formulation of Minimax with alpha-beta
 * pruning, iterative deepening, move ordering and a transposition table.
 * <p>
 * <b>Negamax</b> is Minimax written so that every node uses the same
 * "maximise my score" logic, by negating the score (and swapping alpha/beta)
 * on each recursive call — {@code score(position, side) == -score(position, other side)}
 * for a symmetric zero-sum game like chess. This halves the code compared
 * to writing separate min and max branches.
 * <p>
 * <b>Iterative deepening</b> means we search depth 1, then depth 2, then
 * depth 3, ... instead of jumping straight to the target depth. This looks
 * wasteful but is not: each shallow search is cheap, it fills the
 * transposition table and move-ordering heuristics so the next (deeper)
 * search prunes far more aggressively, and — critically for a 5-minute game
 * — it means we always have a complete, usable answer to fall back on if we
 * run out of time partway through a deeper search.
 */
public class Search {

    private final Evaluator evaluator;
    private final MoveOrdering moveOrdering;
    private final TranspositionTable transpositionTable;

    private long nodeCount;
    private long deadlineMillis;
    private volatile boolean stopRequested;

    public Search(Evaluator evaluator, TranspositionTable transpositionTable) {
        this.evaluator = evaluator;
        this.transpositionTable = transpositionTable;
        this.moveOrdering = new MoveOrdering();
    }

    /**
     * Runs iterative deepening up to {@code maxDepth} plies, stopping early
     * if {@code timeBudgetMillis} runs out. Always returns the best move
     * found by the last depth that finished completely.
     */
    public SearchResult search(Board board, int maxDepth, long timeBudgetMillis) {
        long startTime = System.currentTimeMillis();
        this.deadlineMillis = startTime + Math.max(0, timeBudgetMillis);
        this.nodeCount = 0;
        this.stopRequested = false;

        Move bestMoveOverall = firstLegalMoveFallback(board);
        int bestScoreOverall = 0;
        int depthReached = 0;

        for (int depth = 1; depth <= maxDepth; depth++) {
            try {
                RootResult result = searchRoot(board, depth);
                bestMoveOverall = result.move;
                bestScoreOverall = result.score;
                depthReached = depth;

                // A confirmed forced mate cannot be improved on in any way that matters
                // for move selection, so there's no need to keep burning the clock.
                if (Math.abs(bestScoreOverall) >= Constants.MATE_THRESHOLD) {
                    break;
                }
                if (System.currentTimeMillis() >= deadlineMillis) {
                    break;
                }
            } catch (SearchTimeoutException timeout) {
                // Depth was aborted partway through: the partial result is discarded,
                // bestMoveOverall/bestScoreOverall still hold the last COMPLETED depth.
                break;
            }
        }

        long elapsed = System.currentTimeMillis() - startTime;
        return new SearchResult(bestMoveOverall, bestScoreOverall, depthReached, nodeCount, elapsed);
    }

    /** Lets an external caller (e.g. TimeManager on a hard stop) interrupt an in-flight search. */
    public void requestStop() {
        stopRequested = true;
    }

    public void resetHeuristics() {
        moveOrdering.reset();
    }

    // ------------------------------------------------------------------
    // Root search: like negamax, but also remembers which move was best.
    // ------------------------------------------------------------------

    private record RootResult(Move move, int score) {
    }

    private RootResult searchRoot(Board board, int depth) {
        List<Move> moves = board.legalMoves();
        if (moves.isEmpty()) {
            // No legal moves at the root means the game is already over; nothing sensible to return.
            return new RootResult(null, board.isKingAttacked() ? -Constants.MATE_VALUE : 0);
        }

        TranspositionTable.Entry ttEntry = transpositionTable.probe(board.getZobristKey());
        Move ttMove = ttEntry != null ? ttEntry.bestMove : null;
        moveOrdering.order(board, moves, ttMove, 0);

        int alpha = -Constants.INFINITY;
        int beta = Constants.INFINITY;
        Move bestMove = moves.get(0);
        int bestScore = -Constants.INFINITY;

        for (Move move : moves) {
            board.doMove(move, false);
            int score;
            try {
                score = -negamax(board, depth - 1, -beta, -alpha, 1);
            } finally {
                // Guarantee the board is restored even if a time-out unwinds through here,
                // otherwise the position would be left corrupted for the next iteration/search.
                board.undoMove();
            }

            if (score > bestScore) {
                bestScore = score;
                bestMove = move;
            }
            if (score > alpha) {
                alpha = score;
            }
        }

        transpositionTable.store(board.getZobristKey(), depth, bestScore, BoundType.EXACT, bestMove);
        return new RootResult(bestMove, bestScore);
    }

    // ------------------------------------------------------------------
    // Negamax with alpha-beta pruning.
    // ------------------------------------------------------------------

    private int negamax(Board board, int depth, int alpha, int beta, int ply) {
        checkTime();

        int originalAlpha = alpha;
        long zobristKey = board.getZobristKey();

        TranspositionTable.Entry ttEntry = transpositionTable.probe(zobristKey);
        Move ttMove = null;
        if (ttEntry != null) {
            ttMove = ttEntry.bestMove;
            if (ttEntry.depth >= depth) {
                switch (ttEntry.boundType) {
                    case EXACT -> {
                        return ttEntry.score;
                    }
                    case LOWER_BOUND -> alpha = Math.max(alpha, ttEntry.score);
                    case UPPER_BOUND -> beta = Math.min(beta, ttEntry.score);
                }
                if (alpha >= beta) {
                    return ttEntry.score;
                }
            }
        }

        // Draw detection (repetition / fifty-move / insufficient material) takes priority
        // over a plain depth-limit cutoff, otherwise the engine could misjudge drawn lines.
        if (ply > 0 && (board.isRepetition() || board.isInsufficientMaterial()
                || (board.getHalfMoveCounter() >= 100))) {
            return 0;
        }

        if (depth <= 0) {
            return quiescence(board, alpha, beta, ply, 0);
        }

        List<Move> moves = board.legalMoves();
        if (moves.isEmpty()) {
            // Checkmate is scored so that a mate found sooner (smaller ply) is preferred
            // over one found later, by biasing the score with the current ply.
            return board.isKingAttacked() ? -Constants.MATE_VALUE + ply : 0;
        }
        moveOrdering.order(board, moves, ttMove, ply);

        int bestScore = -Constants.INFINITY;
        Move bestMove = moves.get(0);
        boolean isCapture;

        for (Move move : moves) {
            isCapture = board.getPiece(move.getTo()) != Piece.NONE;

            board.doMove(move, false);
            int score;
            try {
                score = -negamax(board, depth - 1, -beta, -alpha, ply + 1);
            } finally {
                board.undoMove();
            }

            if (score > bestScore) {
                bestScore = score;
                bestMove = move;
            }
            if (score > alpha) {
                alpha = score;
            }
            if (alpha >= beta) {
                // Beta cutoff: the opponent already has a better alternative elsewhere in the
                // tree, so they will never let the game reach this node. Remember this quiet
                // move as a "killer" so sibling branches try it early too.
                if (!isCapture) {
                    moveOrdering.recordKillerMove(move, ply);
                    moveOrdering.recordHistoryScore(move, depth);
                }
                break;
            }
        }

        BoundType boundType;
        if (bestScore <= originalAlpha) {
            boundType = BoundType.UPPER_BOUND;
        } else if (bestScore >= beta) {
            boundType = BoundType.LOWER_BOUND;
        } else {
            boundType = BoundType.EXACT;
        }
        transpositionTable.store(zobristKey, depth, bestScore, boundType, bestMove);

        return bestScore;
    }

    // ------------------------------------------------------------------
    // Quiescence search: extends the search along capture sequences only,
    // so the engine doesn't stop mid-exchange and misjudge a hanging piece
    // (the classic alpha-beta "horizon effect").
    // ------------------------------------------------------------------

    private int quiescence(Board board, int alpha, int beta, int ply, int qDepth) {
        checkTime();
        nodeCount++;

        int standPat = perspectiveScore(board);
        if (qDepth >= Constants.MAX_QUIESCENCE_DEPTH) {
            return standPat;
        }

        boolean inCheck = board.isKingAttacked();
        if (!inCheck) {
            if (standPat >= beta) {
                return beta;
            }
            if (standPat > alpha) {
                alpha = standPat;
            }
        }

        List<Move> candidates = inCheck ? board.legalMoves() : capturesOnly(board);
        if (candidates.isEmpty()) {
            return inCheck ? -Constants.MATE_VALUE + ply : alpha;
        }
        moveOrdering.order(board, candidates, null, Math.min(ply, Constants.MAX_SEARCH_DEPTH + Constants.MAX_QUIESCENCE_DEPTH - 1));

        for (Move move : candidates) {
            board.doMove(move, false);
            int score;
            try {
                score = -quiescence(board, -beta, -alpha, ply + 1, qDepth + 1);
            } finally {
                board.undoMove();
            }

            if (score >= beta) {
                return beta;
            }
            if (score > alpha) {
                alpha = score;
            }
        }
        return alpha;
    }

    private List<Move> capturesOnly(Board board) {
        List<Move> captures = new java.util.ArrayList<>();
        for (Move move : board.legalMoves()) {
            if (board.getPiece(move.getTo()) != Piece.NONE || isEnPassant(board, move)) {
                captures.add(move);
            }
        }
        return captures;
    }

    private boolean isEnPassant(Board board, Move move) {
        Piece mover = board.getPiece(move.getFrom());
        return mover.getPieceType() == com.github.bhlangonijr.chesslib.PieceType.PAWN
                && move.getFrom().getFile() != move.getTo().getFile()
                && board.getPiece(move.getTo()) == Piece.NONE;
    }

    /** Static evaluation converted from White's perspective to the side-to-move's perspective (what Negamax needs). */
    private int perspectiveScore(Board board) {
        int whiteScore = evaluator.evaluate(board);
        return board.getSideToMove() == Side.WHITE ? whiteScore : -whiteScore;
    }

    private void checkTime() {
        nodeCount++;
        if (stopRequested) {
            throw new SearchTimeoutException();
        }
        if ((nodeCount & (Constants.TIME_CHECK_NODE_INTERVAL - 1)) == 0
                && System.currentTimeMillis() >= deadlineMillis) {
            throw new SearchTimeoutException();
        }
    }

    private Move firstLegalMoveFallback(Board board) {
        List<Move> moves = board.legalMoves();
        return moves.isEmpty() ? null : moves.get(0);
    }

    public long getNodeCount() {
        return nodeCount;
    }
}
