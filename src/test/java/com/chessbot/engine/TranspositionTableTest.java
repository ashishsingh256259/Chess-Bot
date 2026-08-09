package com.chessbot.engine;

import com.github.bhlangonijr.chesslib.Board;
import com.github.bhlangonijr.chesslib.move.Move;
import com.github.bhlangonijr.chesslib.Square;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TranspositionTableTest {

    @Test
    void storesAndRetrievesAnEntry() {
        TranspositionTable table = new TranspositionTable(1);
        Board board = new Board();
        long key = board.getZobristKey();
        Move move = new Move(Square.E2, Square.E4);

        assertNull(table.probe(key));
        table.store(key, 5, 42, BoundType.EXACT, move);

        TranspositionTable.Entry entry = table.probe(key);
        assertNotNull(entry);
        assertEquals(5, entry.depth);
        assertEquals(42, entry.score);
        assertEquals(BoundType.EXACT, entry.boundType);
        assertEquals(move, entry.bestMove);
    }

    @Test
    void depthPreferredReplacementKeepsDeeperResult() {
        TranspositionTable table = new TranspositionTable(1);
        Board board = new Board();
        long key = board.getZobristKey();
        Move shallowMove = new Move(Square.E2, Square.E4);
        Move deepMove = new Move(Square.D2, Square.D4);

        table.store(key, 8, 100, BoundType.EXACT, deepMove);
        table.store(key, 2, 999, BoundType.EXACT, shallowMove); // shallower: should not overwrite

        TranspositionTable.Entry entry = table.probe(key);
        assertEquals(8, entry.depth);
        assertEquals(deepMove, entry.bestMove);
    }

    @Test
    void differentPositionsDoNotCollideMeaningfully() {
        TranspositionTable table = new TranspositionTable(1);
        Board board1 = new Board();
        Board board2 = new Board();
        board2.doMove("e4");

        table.store(board1.getZobristKey(), 3, 10, BoundType.EXACT, null);
        table.store(board2.getZobristKey(), 3, -10, BoundType.EXACT, null);

        assertEquals(10, table.probe(board1.getZobristKey()).score);
        assertEquals(-10, table.probe(board2.getZobristKey()).score);
    }

    @Test
    void clearRemovesAllEntries() {
        TranspositionTable table = new TranspositionTable(1);
        Board board = new Board();
        table.store(board.getZobristKey(), 3, 10, BoundType.EXACT, null);
        assertNotNull(table.probe(board.getZobristKey()));

        table.clear();
        assertNull(table.probe(board.getZobristKey()));
    }
}
