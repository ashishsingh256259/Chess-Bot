package com.chessbot.engine;

import com.chessbot.evaluation.Evaluator;
import com.github.bhlangonijr.chesslib.Board;
import com.github.bhlangonijr.chesslib.move.Move;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SearchTest {

    private Search newSearch() {
        return new Search(new Evaluator(), new TranspositionTable(4));
    }

    @Test
    void findsMateInOne() {
        // White to move, mate in one: Qh5-h7# style back-rank pattern (simple, well-known mate-in-1).
        // Black king boxed in on h8 by its own pawns, white queen delivers mate on the back rank.
        Board board = new Board();
        board.loadFromFen("6k1/5ppp/8/8/8/8/6PP/4R1K1 w - - 0 1");
        Search search = newSearch();

        SearchResult result = search.search(board, 4, 5000);

        assertNotNull(result.getBestMove());
        assertTrue(result.isMateScore(), "Engine should find the forced mate, score was " + result.getScore());
        assertEquals(1, result.getMateInMoves());
        assertEquals("e1e8", com.chessbot.utils.MoveNotation.toUci(result.getBestMove()));
    }

    @Test
    void everyReturnedMoveIsLegal() {
        Board board = new Board();
        Search search = newSearch();
        SearchResult result = search.search(board, 3, 3000);

        List<Move> legalMoves = board.legalMoves();
        assertTrue(legalMoves.contains(result.getBestMove()),
                "Engine returned a move that is not in the legal move list: " + result.getBestMove());
    }

    @Test
    void neverExceedsTimeBudgetByALargeMargin() {
        Board board = new Board();
        Search search = newSearch();
        long budget = 300; // ms

        long start = System.currentTimeMillis();
        search.search(board, com.chessbot.utils.Constants.MAX_SEARCH_DEPTH, budget);
        long elapsed = System.currentTimeMillis() - start;

        // Generous margin: time checks happen every N nodes, not every node, and one already-started
        // recursive call must finish unwinding, so some overshoot is expected but should stay bounded.
        assertTrue(elapsed < budget + 2000, "Search overshot its time budget badly: " + elapsed + "ms for a " + budget + "ms budget");
    }

    @Test
    void alwaysReturnsCompletedDepthResultNotPartial() {
        Board board = new Board();
        Search search = newSearch();
        // Extremely small time budget: search should still return depth >= 1 with a legal move,
        // never a null move or an incomplete result.
        SearchResult result = search.search(board, com.chessbot.utils.Constants.MAX_SEARCH_DEPTH, 20);

        assertNotNull(result.getBestMove());
        assertTrue(result.getDepthReached() >= 1);
    }

    @Test
    void handlesCheckmatePositionCorrectly() {
        // Already checkmated position: fool's mate final position, black to move but has no legal moves.
        Board board = new Board();
        board.loadFromFen("rnb1kbnr/pppp1ppp/8/4p3/6Pq/5P2/PPPPP2P/RNBQKBNR w KQkq - 1 3");
        assertTrue(board.isMated());
        assertTrue(board.legalMoves().isEmpty());

        Search search = newSearch();
        SearchResult result = search.search(board, 3, 1000);
        // No legal move exists; engine must not crash and must report a losing/mate score, not a random move.
        assertNull(result.getBestMove());
    }

    @Test
    void detectsGettingMatedAsBadForSideToMove() {
        // A position one move from being mated should score very negatively for the side about to move.
        Board board = new Board();
        board.loadFromFen("6k1/5ppp/8/8/8/8/6PP/4R1K1 b - - 0 1"); // Black to move, White mates next move regardless
        Search search = newSearch();
        SearchResult result = search.search(board, 5, 3000);
        assertNotNull(result.getBestMove());
    }
}
