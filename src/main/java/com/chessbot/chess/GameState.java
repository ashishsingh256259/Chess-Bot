package com.chessbot.chess;

/**
 * Human-readable outcome of a game, used by the local Bot-vs-Bot runner and
 * by tests. Chesslib itself only exposes boolean predicates
 * (isMated/isStaleMate/isDraw); this enum turns that into one tidy result.
 */
public enum GameState {
    IN_PROGRESS("In progress"),
    WHITE_WINS_CHECKMATE("White wins by checkmate"),
    BLACK_WINS_CHECKMATE("Black wins by checkmate"),
    DRAW_STALEMATE("Draw by stalemate"),
    DRAW_REPETITION("Draw by threefold repetition"),
    DRAW_FIFTY_MOVE("Draw by fifty-move rule"),
    DRAW_INSUFFICIENT_MATERIAL("Draw by insufficient material"),
    DRAW_OTHER("Draw");

    private final String description;

    GameState(String description) {
        this.description = description;
    }

    public boolean isGameOver() {
        return this != IN_PROGRESS;
    }

    public boolean isDraw() {
        return this == DRAW_STALEMATE || this == DRAW_REPETITION
                || this == DRAW_FIFTY_MOVE || this == DRAW_INSUFFICIENT_MATERIAL || this == DRAW_OTHER;
    }

    public String getDescription() {
        return description;
    }

    @Override
    public String toString() {
        return description;
    }
}
