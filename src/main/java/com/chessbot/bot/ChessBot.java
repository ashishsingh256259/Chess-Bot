package com.chessbot.bot;

import com.chessbot.chess.BoardManager;
import com.chessbot.engine.ChessEngine;
import com.chessbot.engine.SearchResult;
import com.chessbot.utils.MoveNotation;

/**
 * The autonomous player: given the current board, decides whose turn it is,
 * asks the engine for the best move within the time it has left, and
 * returns that move as a UCI string ("e2e4", "e7e8q", ...).
 * <p>
 * This class deliberately knows nothing about <i>how</i> the competition
 * organiser talks to bots — that communication layer is expected to sit on
 * top of this class (see {@link CompetitionAdapter} and the README's
 * "Integrating with the competition" section) so the engine itself stays
 * reusable regardless of what that protocol turns out to be.
 */
public class ChessBot {

    private final ChessEngine engine;
    private final TimeManager timeManager;
    private int moveNumber;

    public ChessBot() {
        this(new ChessEngine(), new TimeManager());
    }

    public ChessBot(ChessEngine engine, TimeManager timeManager) {
        this.engine = engine;
        this.timeManager = timeManager;
        this.moveNumber = 0;
    }

    /**
     * Computes and returns this bot's next move for the given position, in
     * UCI notation. Also applies the move to the given {@link BoardManager}
     * so the caller's board stays in sync.
     *
     * @throws IllegalStateException if the game is already over
     */
    public String makeMove(BoardManager boardManager) {
        return makeMove(boardManager, timeManager.allocateTimeForMove(moveNumber));
    }

    /**
     * Like {@link #makeMove(BoardManager)}, but with an explicit time budget
     * for this move instead of letting {@link TimeManager} compute one —
     * used when a protocol (e.g. {@link StdioAdapter}'s {@code go movetime})
     * dictates the budget directly.
     */
    public String makeMove(BoardManager boardManager, long explicitBudgetMillis) {
        if (boardManager.isGameOver()) {
            throw new IllegalStateException("Cannot make a move: game is already over (" + boardManager.getGameState() + ")");
        }

        long budget = explicitBudgetMillis;
        long startTime = System.currentTimeMillis();

        SearchResult result = engine.findBestMove(boardManager, budget);

        long actualTime = System.currentTimeMillis() - startTime;
        timeManager.recordMoveTimeUsed(actualTime);
        moveNumber++;

        if (result.getBestMove() == null) {
            throw new IllegalStateException("Engine returned no move for a position that is not game-over");
        }

        String uci = MoveNotation.toUci(result.getBestMove());
        boolean applied = boardManager.doMove(result.getBestMove());
        if (!applied) {
            throw new IllegalStateException("Engine produced an illegal move: " + uci);
        }
        this.lastSearchResult = result;
        return uci;
    }

    private SearchResult lastSearchResult;

    /** Diagnostics for the last move this bot made — used by the Bot-vs-Bot logger. */
    public SearchResult getLastSearchResult() {
        return lastSearchResult;
    }

    public TimeManager getTimeManager() {
        return timeManager;
    }

    public ChessEngine getEngine() {
        return engine;
    }

    /** Resets internal state (move counter, TT, heuristics) for a fresh game. */
    public void newGame() {
        engine.newGame();
        moveNumber = 0;
    }
}
