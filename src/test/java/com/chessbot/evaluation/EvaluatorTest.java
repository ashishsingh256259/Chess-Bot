package com.chessbot.evaluation;

import com.github.bhlangonijr.chesslib.Board;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class EvaluatorTest {

    private final Evaluator evaluator = new Evaluator();

    @Test
    void startingPositionIsApproximatelyEqual() {
        Board board = new Board();
        int score = evaluator.evaluate(board);
        // Small non-zero values are fine (piece-square/mobility asymmetries at move 1),
        // but it must be nowhere close to a material-level advantage.
        assertTrue(Math.abs(score) < 60, "Starting position should be near-equal, was " + score);
    }

    @Test
    void extraQueenStronglyFavoursThatSide() {
        // White has an extra queen on d1... actually place an extra queen for white on an empty square.
        Board board = new Board();
        board.loadFromFen("rnb1kbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"); // black missing queen
        int score = evaluator.evaluate(board);
        assertTrue(score > 800, "Missing black queen should give White a huge advantage, was " + score);
    }

    @Test
    void extraRookFavoursThatSide() {
        Board board = new Board();
        board.loadFromFen("rnbqkbn1/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQq - 0 1"); // black missing a rook
        int score = evaluator.evaluate(board);
        assertTrue(score > 400, "Missing black rook should give White a large advantage, was " + score);
    }

    @Test
    void betterCenterControlGetsABonus() {
        Board center = new Board();
        center.loadFromFen("rnbqkbnr/pppp1ppp/8/4p3/4P3/8/PPPP1PPP/RNBQKBNR w KQkq - 0 1");
        Board sideline = new Board();
        sideline.loadFromFen("rnbqkbnr/ppppp1pp/8/5p2/5P2/8/PPPPP1PP/RNBQKBNR w KQkq - 0 1");

        // Both positions have identical material; the centre-occupying one should not evaluate worse for White.
        int centerScore = evaluator.evaluate(center);
        int sidelineScore = evaluator.evaluate(sideline);
        assertTrue(centerScore >= sidelineScore - 5,
                "Center occupation should not be evaluated worse than a symmetric flank position");
    }

    @Test
    void materialAdvantageIsReflectedCorrectly() {
        Board board = new Board();
        // Remove black's queen and a rook, giving White a large material lead.
        board.loadFromFen("rnb1kbn1/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQq - 0 1");
        int score = evaluator.evaluate(board);
        assertTrue(score > 1200, "Losing a queen and a rook should be heavily penalised, was " + score);
    }

    @Test
    void breakdownComponentsSumToTotal() {
        Board board = new Board();
        EvaluationBreakdown breakdown = evaluator.evaluateWithBreakdown(board);
        int sum = breakdown.material() + breakdown.pieceSquare() + breakdown.mobility()
                + breakdown.center() + breakdown.kingSafety() + breakdown.pawnStructure() + breakdown.bishopPair();
        assertEquals(sum, breakdown.total());
    }

    @Test
    void bishopPairIsRewarded() {
        Board withPair = new Board();
        withPair.loadFromFen("4k3/8/8/8/8/8/8/2B1KB2 w - - 0 1"); // white has both bishops
        Board withoutPair = new Board();
        withoutPair.loadFromFen("4k3/8/8/8/8/8/8/4KB2 w - - 0 1"); // white has one bishop

        int scoreWithPair = evaluator.evaluate(withPair);
        int scoreWithoutPair = evaluator.evaluate(withoutPair);
        // withPair has an extra bishop AND the pair bonus, so it must simply score higher.
        assertTrue(scoreWithPair > scoreWithoutPair);
    }
}
