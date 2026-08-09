package com.chessbot.chess;

import com.github.bhlangonijr.chesslib.Board;
import com.github.bhlangonijr.chesslib.Side;
import com.github.bhlangonijr.chesslib.move.Move;
import com.chessbot.utils.MoveNotation;

import java.util.List;

/**
 * Thin, purpose-built wrapper around chesslib's {@link Board}.
 * <p>
 * Chesslib already implements the chess <b>rules</b> correctly (legal move
 * generation, check/checkmate/stalemate detection, FEN, etc.), so this class
 * does not re-implement any of that. Its job is only to:
 * <ul>
 *   <li>expose the subset of chesslib we actually need with UCI-friendly
 *       method signatures ({@code e2e4} style strings in and out), and</li>
 *   <li>be the single seam between "our engine" and "the rules library",
 *       so nothing else in the codebase needs to import chesslib directly
 *       unless it truly needs board internals for evaluation.</li>
 * </ul>
 * All chess-rule intelligence (legality, mate detection, FEN) is chesslib's.
 * All move-<b>selection</b> intelligence is ours (see the {@code engine} package).
 */
public class BoardManager {

    public static final String STANDARD_START_FEN =
            "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";

    private final Board board;

    /** Starts a fresh game from the standard starting position. */
    public BoardManager() {
        this.board = new Board();
    }

    /** Starts a game from an arbitrary FEN position. */
    public BoardManager(String fen) {
        this.board = new Board();
        this.board.loadFromFen(fen);
    }

    /** Wraps an already-constructed chesslib board (used internally, e.g. by the engine). */
    public BoardManager(Board board) {
        this.board = board;
    }

    // ------------------------------------------------------------------
    // FEN
    // ------------------------------------------------------------------

    public void loadFen(String fen) {
        board.loadFromFen(fen);
    }

    public String getFen() {
        return board.getFen();
    }

    // ------------------------------------------------------------------
    // Move generation / application
    // ------------------------------------------------------------------

    /** All legal moves in the current position, as UCI strings (e.g. "g1f3", "e7e8q"). */
    public List<String> legalMovesUci() {
        return board.legalMoves().stream().map(MoveNotation::toUci).toList();
    }

    /** All legal moves in the current position, as chesslib {@link Move} objects. */
    public List<Move> legalMoves() {
        return board.legalMoves();
    }

    public boolean isLegalUci(String uci) {
        return legalMovesUci().contains(uci.trim().toLowerCase());
    }

    /**
     * Applies a move given in UCI notation (e.g. "e2e4", "e7e8q").
     * <p>
     * Note: chesslib's {@code Board.doMove(move, fullValidation)} deliberately does
     * <b>not</b> check that a move matches the piece's actual movement pattern — its
     * own javadoc says it only checks that the resulting position is valid (its
     * example: "it is totally fine to move the king by two or more squares... as
     * long as the position obtained after the move does not violate any chess
     * constraint"). So true legality here is checked the reliable way: against
     * chesslib's own {@code legalMoves()} list, which *is* fully rule-correct.
     *
     * @return true if the move was legal and applied, false otherwise (board unchanged).
     */
    public boolean doMoveUci(String uci) {
        if (!MoveNotation.isValidUciFormat(uci)) {
            return false;
        }
        Move candidate = MoveNotation.fromUci(uci, board.getSideToMove());
        for (Move legal : board.legalMoves()) {
            if (legal.equals(candidate)) {
                return board.doMove(legal, false);
            }
        }
        return false;
    }

    /** Applies a chesslib {@link Move} directly (used by the search, which already has Move objects). */
    public boolean doMove(Move move) {
        return board.doMove(move, false);
    }

    /** Applies a move without the (relatively expensive) full legality re-check. Only for moves we generated ourselves. */
    public boolean doMoveFast(Move move) {
        return board.doMove(move, false);
    }

    public void undoMove() {
        board.undoMove();
    }

    // ------------------------------------------------------------------
    // Game state queries
    // ------------------------------------------------------------------

    public Side getSideToMove() {
        return board.getSideToMove();
    }

    public boolean isCheck() {
        return board.isKingAttacked();
    }

    public boolean isCheckmate() {
        return board.isMated();
    }

    public boolean isStalemate() {
        return board.isStaleMate();
    }

    /** Draw by the rules chesslib understands: 50-move rule, repetition, insufficient material. */
    public boolean isDraw() {
        return board.isDraw();
    }

    public boolean isGameOver() {
        return isCheckmate() || isStalemate() || isDraw();
    }

    /** Human-readable reason the game ended, or "In progress" if it hasn't. */
    public GameState getGameState() {
        if (isCheckmate()) {
            Side winner = getSideToMove().flip();
            return winner == Side.WHITE ? GameState.WHITE_WINS_CHECKMATE : GameState.BLACK_WINS_CHECKMATE;
        }
        if (isStalemate()) {
            return GameState.DRAW_STALEMATE;
        }
        if (board.isRepetition()) {
            return GameState.DRAW_REPETITION;
        }
        if (board.isInsufficientMaterial()) {
            return GameState.DRAW_INSUFFICIENT_MATERIAL;
        }
        if (board.getHalfMoveCounter() != null && board.getHalfMoveCounter() >= 100) {
            return GameState.DRAW_FIFTY_MOVE;
        }
        if (isDraw()) {
            return GameState.DRAW_OTHER;
        }
        return GameState.IN_PROGRESS;
    }

    // ------------------------------------------------------------------
    // Misc
    // ------------------------------------------------------------------

    /** Direct access to the underlying chesslib board, for evaluation code that genuinely needs it. */
    public Board raw() {
        return board;
    }

    public long getZobristKey() {
        return board.getZobristKey();
    }

    public com.github.bhlangonijr.chesslib.Piece getPiece(com.github.bhlangonijr.chesslib.Square square) {
        return board.getPiece(square);
    }

    public BoardManager copy() {
        return new BoardManager(board.clone());
    }

    @Override
    public String toString() {
        return board.toString();
    }
}
