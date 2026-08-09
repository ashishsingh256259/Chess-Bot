package com.chessbot.engine;

/**
 * Alpha-beta search does not always learn a position's exact score — it can
 * also learn a bound on it. These three cases are the standard vocabulary
 * for transposition-table entries.
 */
public enum BoundType {
    /** The stored score is the position's exact value. */
    EXACT,
    /** The real score is at most the stored value (search failed low / beta cutoff never happened). */
    UPPER_BOUND,
    /** The real score is at least the stored value (a beta cutoff occurred — fail high). */
    LOWER_BOUND
}
