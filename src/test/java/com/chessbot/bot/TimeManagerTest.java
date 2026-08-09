package com.chessbot.bot;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TimeManagerTest {

    @Test
    void allocatesPositiveTimeAtGameStart() {
        TimeManager timeManager = new TimeManager(5 * 60 * 1000L);
        long allocation = timeManager.allocateTimeForMove(0);
        assertTrue(allocation > 0);
        assertTrue(allocation < 5 * 60 * 1000L, "Should never allocate the entire remaining game time to one move");
    }

    @Test
    void neverAllocatesMoreThanRemainingTime() {
        TimeManager timeManager = new TimeManager(1000L); // only 1 second left in the whole game
        long allocation = timeManager.allocateTimeForMove(30);
        assertTrue(allocation <= 1000L);
    }

    @Test
    void recordingUsedTimeReducesRemaining() {
        TimeManager timeManager = new TimeManager(60_000L);
        timeManager.recordMoveTimeUsed(5_000L);
        assertEquals(55_000L, timeManager.getRemainingTimeMs());
    }

    @Test
    void remainingTimeNeverGoesNegative() {
        TimeManager timeManager = new TimeManager(1_000L);
        timeManager.recordMoveTimeUsed(5_000L);
        assertEquals(0L, timeManager.getRemainingTimeMs());
        assertTrue(timeManager.isOutOfTime());
    }

    @Test
    void allocationRespectsMinimumTime() {
        TimeManager timeManager = new TimeManager(10L); // almost no time left
        long allocation = timeManager.allocateTimeForMove(10);
        assertTrue(allocation > 0, "Must always allocate at least a minimal amount so a move can be produced");
    }

    @Test
    void doesNotAssumeEveryMoveGetsTheSameBudget() {
        TimeManager timeManager = new TimeManager(60_000L);
        long earlyAllocation = timeManager.allocateTimeForMove(0);
        timeManager.recordMoveTimeUsed(earlyAllocation);
        long laterAllocation = timeManager.allocateTimeForMove(20);
        // Not asserting a specific direction (depends on remaining time), just that the
        // manager is actually responsive to move number / remaining time, not a constant.
        assertNotEquals(earlyAllocation, laterAllocation);
    }
}
