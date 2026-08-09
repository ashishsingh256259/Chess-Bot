package com.chessbot.utils;

/**
 * Central place for tunable numbers used across the engine.
 * <p>
 * Keeping these in one file makes the engine easy to explain in a viva:
 * every "why did it play that move" question usually traces back to a
 * weight defined here.
 */
public final class Constants {

    private Constants() {
        // utility class, never instantiated
    }

    // ------------------------------------------------------------------
    // Material values (centipawns). Standard textbook values.
    // ------------------------------------------------------------------
    public static final int PAWN_VALUE = 100;
    public static final int KNIGHT_VALUE = 320;
    public static final int BISHOP_VALUE = 330;
    public static final int ROOK_VALUE = 500;
    public static final int QUEEN_VALUE = 900;
    public static final int KING_VALUE = 20000;

    // ------------------------------------------------------------------
    // Evaluation component weights.
    // Material and piece-square are already in centipawns, so their
    // "weight" is effectively 1. The remaining heuristics are scaled
    // down deliberately so they nudge the engine rather than dominate it.
    // ------------------------------------------------------------------
    public static final int MOBILITY_WEIGHT = 2;       // per legal move difference
    public static final int CENTER_CONTROL_BONUS = 10;  // per side occupying/attacking d4/e4/d5/e5
    public static final int BISHOP_PAIR_BONUS = 30;
    public static final int DOUBLED_PAWN_PENALTY = 12;
    public static final int ISOLATED_PAWN_PENALTY = 15;
    public static final int PASSED_PAWN_BASE_BONUS = 15;
    public static final int PAWN_ADVANCE_BONUS = 4;
    public static final int KING_SHIELD_BONUS = 8;
    public static final int KING_EXPOSED_PENALTY = 15;
    public static final int KING_ATTACK_ZONE_PENALTY = 6;

    // ------------------------------------------------------------------
    // Search.
    // ------------------------------------------------------------------
    /** Score representing "checkmate delivered right now". Distance to mate is subtracted from this. */
    public static final int MATE_VALUE = 1_000_000;
    /** Anything with |score| above this is considered a forced mate line. */
    public static final int MATE_THRESHOLD = MATE_VALUE - 1000;
    public static final int INFINITY = 2_000_000;
    public static final int MAX_SEARCH_DEPTH = 64;
    /** Depth (in plies) added on top of the normal search for tactical quiescence at leaf nodes. */
    public static final int MAX_QUIESCENCE_DEPTH = 16;
    /** How many nodes between clock checks during search (avoids calling System.currentTimeMillis() every node). */
    public static final int TIME_CHECK_NODE_INTERVAL = 2048;

    // ------------------------------------------------------------------
    // Time management (milliseconds).
    // ------------------------------------------------------------------
    public static final int DEFAULT_GAME_TIME_MS = 5 * 60 * 1000; // 5 minute game, per constraints
    public static final int MOVE_OVERHEAD_MS = 100;   // safety buffer subtracted from every allocation
    public static final int MIN_MOVE_TIME_MS = 50;
    public static final int ASSUMED_MOVES_REMAINING = 40; // used to size the "time bank" divisor
    /** Never let a single move eat more than this fraction of the remaining clock. */
    public static final double MAX_TIME_FRACTION_OF_REMAINING = 0.25;

    // ------------------------------------------------------------------
    // Transposition table.
    // ------------------------------------------------------------------
    public static final int DEFAULT_TT_SIZE_MB = 64;
}
