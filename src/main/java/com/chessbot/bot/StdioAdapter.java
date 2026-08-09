package com.chessbot.bot;

import com.chessbot.chess.BoardManager;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/**
 * A minimal, self-contained text protocol over stdin/stdout, for harnesses
 * that launch the bot as a subprocess and talk to it via plain text (a very
 * common setup for college-competition auto-play harnesses). It is
 * intentionally simple, not a re-implementation of any existing engine
 * protocol.
 * <p>
 * Supported commands (one per line, read from stdin):
 * <ul>
 *   <li>{@code position fen <FEN>} — load an arbitrary position</li>
 *   <li>{@code position startpos moves <uci1> <uci2> ...} — start position plus a move list</li>
 *   <li>{@code go movetime <ms>} — search for at most {@code <ms>} milliseconds and print
 *       {@code bestmove <uci>} to stdout</li>
 *   <li>{@code quit} — exit</li>
 * </ul>
 * If the organiser's real protocol turns out to be different, this class
 * (and only this class) needs to change — see {@link CompetitionAdapter}.
 */
public class StdioAdapter implements CompetitionAdapter {

    @Override
    public void run(ChessBot bot) throws IOException {
        BoardManager boardManager = new BoardManager();
        BufferedReader reader = new BufferedReader(new InputStreamReader(System.in, StandardCharsets.UTF_8));

        String line;
        while ((line = reader.readLine()) != null) {
            line = line.trim();
            if (line.isEmpty()) {
                continue;
            }
            if (line.equals("quit")) {
                break;
            } else if (line.startsWith("position fen ")) {
                boardManager.loadFen(line.substring("position fen ".length()).trim());
            } else if (line.startsWith("position startpos")) {
                boardManager.loadFen(BoardManager.STANDARD_START_FEN);
                int movesIdx = line.indexOf("moves");
                if (movesIdx >= 0) {
                    String[] moves = line.substring(movesIdx + "moves".length()).trim().split("\\s+");
                    for (String move : moves) {
                        if (!move.isBlank()) {
                            boardManager.doMoveUci(move);
                        }
                    }
                }
            } else if (line.startsWith("go")) {
                long moveTime = extractMoveTime(line, bot.getTimeManager().getRemainingTimeMs());
                if (boardManager.isGameOver()) {
                    System.out.println("bestmove none");
                } else {
                    String move = bot.makeMove(boardManager, moveTime);
                    System.out.println("bestmove " + move);
                }
                System.out.flush();
            }
        }
    }

    private long extractMoveTime(String line, long fallback) {
        String[] parts = line.split("\\s+");
        for (int i = 0; i < parts.length - 1; i++) {
            if (parts[i].equals("movetime")) {
                try {
                    return Long.parseLong(parts[i + 1]);
                } catch (NumberFormatException ignored) {
                    // fall through to fallback
                }
            }
        }
        return fallback;
    }
}
