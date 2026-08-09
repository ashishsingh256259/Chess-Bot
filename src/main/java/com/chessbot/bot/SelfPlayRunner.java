package com.chessbot.bot;

import com.chessbot.chess.BoardManager;
import com.chessbot.chess.GameState;
import com.chessbot.engine.ChessEngine;
import com.chessbot.engine.SearchResult;

/**
 * Runs a complete game of "our bot vs our bot", printing progress in the
 * format requested for local testing/demos:
 * <pre>
 * Move 1
 * White: e2e4   Depth: 6   Time: 412 ms   Eval: +34 cp   Remaining: 299588 ms
 * Black: c7c5   Depth: 6   Time: 401 ms   Eval: -12 cp   Remaining: 299599 ms
 * </pre>
 * The game continues until checkmate, stalemate, or another recognised draw
 * condition.
 */
public class SelfPlayRunner {

    private final long gameTimeMs;

    public SelfPlayRunner(long gameTimeMs) {
        this.gameTimeMs = gameTimeMs;
    }

    /** Plays one full game and returns the final {@link GameState}. */
    public GameState playGame() {
        BoardManager boardManager = new BoardManager();
        ChessBot whiteBot = new ChessBot(new ChessEngine(), new TimeManager(gameTimeMs));
        ChessBot blackBot = new ChessBot(new ChessEngine(), new TimeManager(gameTimeMs));

        int moveNumber = 1;
        while (!boardManager.isGameOver()) {
            System.out.println("Move " + moveNumber);

            String whiteMove = whiteBot.makeMove(boardManager);
            logMove("White", whiteMove, whiteBot);
            if (boardManager.isGameOver()) {
                break;
            }

            String blackMove = blackBot.makeMove(boardManager);
            logMove("Black", blackMove, blackBot);

            moveNumber++;
        }

        GameState finalState = boardManager.getGameState();
        System.out.println();
        System.out.println("Game over: " + finalState);
        System.out.println("Final FEN: " + boardManager.getFen());
        return finalState;
    }

    private void logMove(String side, String uciMove, ChessBot bot) {
        SearchResult result = bot.getLastSearchResult();
        System.out.printf(
                "%s: %-6s Depth: %-3d Time: %-6d ms  Eval: %-8s Remaining: %d ms%n",
                side, uciMove, result.getDepthReached(), result.getTimeMs(),
                result.isMateScore() ? "mate " + result.getMateInMoves() : (result.getScore() + " cp"),
                bot.getTimeManager().getRemainingTimeMs());
    }
}
