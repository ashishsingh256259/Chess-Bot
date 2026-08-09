package com.chessbot.engine;

import com.github.bhlangonijr.chesslib.move.Move;

/**
 * Everything the search learned about the current position at the point it
 * stopped: the best move it found, that move's score, and some stats useful
 * for logging (see the Bot-vs-Bot mode) and for tests.
 */
public class SearchResult {

    private final Move bestMove;
    private final int score;
    private final int depthReached;
    private final long nodesSearched;
    private final long timeMs;

    public SearchResult(Move bestMove, int score, int depthReached, long nodesSearched, long timeMs) {
        this.bestMove = bestMove;
        this.score = score;
        this.depthReached = depthReached;
        this.nodesSearched = nodesSearched;
        this.timeMs = timeMs;
    }

    public Move getBestMove() {
        return bestMove;
    }

    public int getScore() {
        return score;
    }

    public int getDepthReached() {
        return depthReached;
    }

    public long getNodesSearched() {
        return nodesSearched;
    }

    public long getTimeMs() {
        return timeMs;
    }

    public boolean isMateScore() {
        return Math.abs(score) >= com.chessbot.utils.Constants.MATE_THRESHOLD;
    }

    /** Positive means our side mates; negative means we get mated. Null if not a mate score. */
    public Integer getMateInMoves() {
        if (!isMateScore()) {
            return null;
        }
        int pliesToMate = com.chessbot.utils.Constants.MATE_VALUE - Math.abs(score);
        int movesToMate = (pliesToMate + 1) / 2;
        return score > 0 ? movesToMate : -movesToMate;
    }

    @Override
    public String toString() {
        String scoreText = isMateScore()
                ? "mate " + getMateInMoves()
                : String.format("%+d cp", score);
        return String.format("bestMove=%s score=%s depth=%d nodes=%d time=%dms",
                bestMove, scoreText, depthReached, nodesSearched, timeMs);
    }
}
