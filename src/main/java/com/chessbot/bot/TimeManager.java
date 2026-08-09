package com.chessbot.bot;

import com.chessbot.utils.Constants;

/**
 * Decides how many milliseconds the engine is allowed to spend on the
 * current move, given how much time is left on the clock.
 * <p>
 * The competition uses a 5-minute game, so the engine must never search
 * "as deep as it wants" — it has to budget the clock across the whole
 * game. The strategy here is the standard one used by simple engines:
 * <ol>
 *   <li>divide the remaining time by an estimate of how many moves are left,</li>
 *   <li>subtract a small safety overhead so we never return the move late,</li>
 *   <li>clamp the result so no single move can eat an unreasonable slice of
 *       the remaining clock (protects against the "moves left" estimate
 *       being wrong in very long games), and</li>
 *   <li>never allocate more than what's actually left.</li>
 * </ol>
 */
public class TimeManager {

    private long remainingTimeMs;
    private final int assumedMovesRemaining;
    private final int moveOverheadMs;

    public TimeManager() {
        this(Constants.DEFAULT_GAME_TIME_MS, Constants.ASSUMED_MOVES_REMAINING, Constants.MOVE_OVERHEAD_MS);
    }

    public TimeManager(long totalGameTimeMs) {
        this(totalGameTimeMs, Constants.ASSUMED_MOVES_REMAINING, Constants.MOVE_OVERHEAD_MS);
    }

    public TimeManager(long totalGameTimeMs, int assumedMovesRemaining, int moveOverheadMs) {
        this.remainingTimeMs = totalGameTimeMs;
        this.assumedMovesRemaining = assumedMovesRemaining;
        this.moveOverheadMs = moveOverheadMs;
    }

    /**
     * Computes the time budget (in ms) for the move about to be searched,
     * based on time remaining and how many moves have already been played
     * this game (early moves get less, since the position is more standard
     * and the game will still need time later; this also naturally leaves
     * more time for critical middlegame decisions).
     */
    public long allocateTimeForMove(int moveNumber) {
        if (remainingTimeMs <= moveOverheadMs) {
            return Constants.MIN_MOVE_TIME_MS;
        }

        // Assume fewer moves remain as the game goes on, so the divisor shrinks,
        // which naturally gives more time per move later in the game.
        int movesLeftEstimate = Math.max(5, assumedMovesRemaining - Math.min(moveNumber, assumedMovesRemaining - 5));

        long usableTime = remainingTimeMs - moveOverheadMs;
        long baseAllocation = usableTime / movesLeftEstimate;

        long hardCap = (long) (usableTime * Constants.MAX_TIME_FRACTION_OF_REMAINING);
        long allocation = Math.min(baseAllocation, hardCap);

        return Math.max(Constants.MIN_MOVE_TIME_MS, allocation);
    }

    /** Call after a move completes with how long it actually took, so the clock stays accurate. */
    public void recordMoveTimeUsed(long actualTimeMs) {
        remainingTimeMs -= actualTimeMs;
        if (remainingTimeMs < 0) {
            remainingTimeMs = 0;
        }
    }

    public long getRemainingTimeMs() {
        return remainingTimeMs;
    }

    public void setRemainingTimeMs(long remainingTimeMs) {
        this.remainingTimeMs = remainingTimeMs;
    }

    public boolean isOutOfTime() {
        return remainingTimeMs <= 0;
    }
}
