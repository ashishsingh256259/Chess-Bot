package com.chessbot.bot;

/**
 * <b>This is the one remaining integration step.</b>
 * <p>
 * The organiser's exact automated-match protocol (how a position is handed
 * to the bot, and how the chosen move is reported back — stdin/stdout text,
 * a REST call, a socket, a file drop, etc.) was not specified, so the
 * engine and bot logic in this project were deliberately built to not
 * depend on it at all: {@link ChessBot#makeMove} only needs a
 * {@link com.chessbot.chess.BoardManager} and returns a plain UCI string.
 * <p>
 * To plug this bot into the real competition harness, implement this
 * interface once the protocol is known — typically it will:
 * <ol>
 *   <li>receive a position (a FEN string or a move history) from the organiser's harness,</li>
 *   <li>load it into a {@link com.chessbot.chess.BoardManager},</li>
 *   <li>call {@link ChessBot#makeMove(com.chessbot.chess.BoardManager)}, and</li>
 *   <li>report the returned UCI string back to the harness in whatever
 *       format it expects.</li>
 * </ol>
 * {@link com.chessbot.Main} currently ships two adapters that work without
 * knowing the organiser's protocol: a local Bot-vs-Bot self-play mode, and a
 * simple "read a FEN, print a UCI move" CLI mode that most simple harnesses
 * (subprocess + stdin/stdout) can already drive directly.
 */
public interface CompetitionAdapter {

    /**
     * Runs the adapter's communication loop for as long as the match/session
     * requires, driving {@code bot} to produce moves.
     */
    void run(ChessBot bot) throws Exception;
}
