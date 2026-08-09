package com.chessbot;

import com.chessbot.bot.ChessBot;
import com.chessbot.bot.SelfPlayRunner;
import com.chessbot.bot.StdioAdapter;
import com.chessbot.chess.BoardManager;
import com.chessbot.engine.SearchResult;
import com.chessbot.evaluation.EvaluationBreakdown;

/**
 * Command-line entry point.
 * <pre>
 *   java -jar chessbot.jar selfplay [gameTimeMs]   Runs a full Bot-vs-Bot game and prints progress.
 *   java -jar chessbot.jar move "&lt;FEN&gt;" [timeMs]   Prints the engine's chosen move (and eval) for one position.
 *   java -jar chessbot.jar stdio                    Runs the simple text protocol adapter (see StdioAdapter).
 * </pre>
 * With no arguments, runs a single self-play game with the standard 5-minute
 * game time, which is the quickest way to see the whole engine working end
 * to end.
 */
public final class Main {

    private Main() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length == 0) {
            runSelfPlay(com.chessbot.utils.Constants.DEFAULT_GAME_TIME_MS);
            return;
        }

        String mode = args[0].toLowerCase();
        switch (mode) {
            case "selfplay" -> {
                long gameTime = args.length > 1 ? Long.parseLong(args[1]) : com.chessbot.utils.Constants.DEFAULT_GAME_TIME_MS;
                runSelfPlay(gameTime);
            }
            case "move" -> {
                if (args.length < 2) {
                    System.err.println("Usage: move \"<FEN>\" [timeMs]");
                    System.exit(1);
                }
                long timeMs = args.length > 2 ? Long.parseLong(args[2]) : 5000L;
                runSingleMove(args[1], timeMs);
            }
            case "stdio" -> new StdioAdapter().run(new ChessBot());
            default -> {
                System.err.println("Unknown mode: " + mode);
                System.err.println("Valid modes: selfplay, move, stdio");
                System.exit(1);
            }
        }
    }

    private static void runSelfPlay(long gameTimeMs) {
        System.out.println("=== Chessbot Self-Play (" + gameTimeMs + " ms per side) ===");
        new SelfPlayRunner(gameTimeMs).playGame();
    }

    private static void runSingleMove(String fen, long timeMs) {
        BoardManager boardManager = new BoardManager(fen);
        ChessBot bot = new ChessBot();

        EvaluationBreakdown breakdown = bot.getEngine().evaluateWithBreakdown(boardManager);
        System.out.println("Position: " + fen);
        System.out.println("Static evaluation -> " + breakdown);

        String move = bot.makeMove(boardManager, timeMs);
        SearchResult result = bot.getLastSearchResult();
        System.out.println("Chosen move: " + move);
        System.out.println("Search result: " + result);
    }
}
