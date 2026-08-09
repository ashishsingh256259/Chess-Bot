package com.chessbot.engine;

import com.chessbot.chess.BoardManager;
import com.chessbot.evaluation.Evaluator;
import com.chessbot.evaluation.EvaluationBreakdown;
import com.chessbot.utils.Constants;

/**
 * Public entry point into "our own chess intelligence": wires together the
 * evaluator, the search, and the transposition table, and exposes a single
 * simple method — {@link #findBestMove} — that the bot layer calls.
 * <p>
 * This is the class a college viva demo would point at to say "this is our
 * engine, not a library": everything it depends on ({@link Evaluator},
 * {@link Search}, {@link TranspositionTable}) is implemented from scratch
 * in this project. Only board representation and move legality come from
 * chesslib.
 */
public class ChessEngine {

    private final Evaluator evaluator;
    private final TranspositionTable transpositionTable;
    private final Search search;
    private final int maxDepth;

    public ChessEngine() {
        this(Constants.MAX_SEARCH_DEPTH, Constants.DEFAULT_TT_SIZE_MB);
    }

    public ChessEngine(int maxDepth, int ttSizeMb) {
        this.maxDepth = maxDepth;
        this.evaluator = new Evaluator();
        this.transpositionTable = new TranspositionTable(ttSizeMb);
        this.search = new Search(evaluator, transpositionTable);
    }

    /**
     * Searches the given position for the best move within the given time
     * budget, using iterative deepening. Always returns a legal move (as
     * long as one exists) even if the time budget is very small.
     */
    public SearchResult findBestMove(BoardManager boardManager, long timeBudgetMillis) {
        return search.search(boardManager.raw(), maxDepth, timeBudgetMillis);
    }

    /** Static evaluation of the current position, from White's perspective, with no search. */
    public int evaluate(BoardManager boardManager) {
        return evaluator.evaluate(boardManager.raw());
    }

    /** Itemised evaluation breakdown, useful for debugging/demos. */
    public EvaluationBreakdown evaluateWithBreakdown(BoardManager boardManager) {
        return evaluator.evaluateWithBreakdown(boardManager.raw());
    }

    /** Clears the transposition table and move-ordering heuristics — call this between separate games. */
    public void newGame() {
        transpositionTable.clear();
        search.resetHeuristics();
    }

    public TranspositionTable getTranspositionTable() {
        return transpositionTable;
    }

    public Search getSearch() {
        return search;
    }
}
