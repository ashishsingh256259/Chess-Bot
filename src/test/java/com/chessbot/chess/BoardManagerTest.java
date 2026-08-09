package com.chessbot.chess;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BoardManagerTest {

    @Test
    void startsInStandardPosition() {
        BoardManager boardManager = new BoardManager();
        assertEquals(com.github.bhlangonijr.chesslib.Side.WHITE, boardManager.getSideToMove());
        assertEquals(20, boardManager.legalMoves().size(), "White has exactly 20 legal moves from the start position");
        assertFalse(boardManager.isGameOver());
    }

    @Test
    void legalMoveIsApplied() {
        BoardManager boardManager = new BoardManager();
        assertTrue(boardManager.isLegalUci("e2e4"));
        assertTrue(boardManager.doMoveUci("e2e4"));
        assertEquals(com.github.bhlangonijr.chesslib.Side.BLACK, boardManager.getSideToMove());
    }

    @Test
    void illegalMoveIsRejected() {
        BoardManager boardManager = new BoardManager();
        // Pawn cannot jump three squares.
        assertFalse(boardManager.isLegalUci("e2e5"));
        assertFalse(boardManager.doMoveUci("e2e5"));
        // Board must be unchanged.
        assertEquals(com.github.bhlangonijr.chesslib.Side.WHITE, boardManager.getSideToMove());
    }

    @Test
    void movingOpponentsPieceIsIllegal() {
        BoardManager boardManager = new BoardManager();
        // It's White to move; trying to move a black pawn should fail.
        assertFalse(boardManager.doMoveUci("e7e5"));
    }

    @Test
    void loadsAndExportsFen() {
        String fen = "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1";
        BoardManager boardManager = new BoardManager(fen);
        assertEquals(com.github.bhlangonijr.chesslib.Side.BLACK, boardManager.getSideToMove());
        assertEquals(fen, boardManager.getFen());
    }

    @Test
    void moveAndUndoRestoresPosition() {
        BoardManager boardManager = new BoardManager();
        String fenBefore = boardManager.getFen();
        boardManager.doMoveUci("g1f3");
        assertNotEquals(fenBefore, boardManager.getFen());
        boardManager.undoMove();
        assertEquals(fenBefore, boardManager.getFen());
    }

    @Test
    void detectsCheck() {
        BoardManager boardManager = new BoardManager("rnb1kbnr/pppp1ppp/8/4p3/6Pq/5P2/PPPPP2P/RNBQKBNR w KQkq - 1 3");
        assertTrue(boardManager.isCheck());
    }

    @Test
    void detectsCheckmate() {
        // Fool's mate: fastest possible checkmate in chess.
        BoardManager boardManager = new BoardManager();
        boardManager.doMoveUci("f2f3");
        boardManager.doMoveUci("e7e5");
        boardManager.doMoveUci("g2g4");
        boardManager.doMoveUci("d8h4");
        assertTrue(boardManager.isCheckmate());
        assertTrue(boardManager.isGameOver());
        assertEquals(GameState.BLACK_WINS_CHECKMATE, boardManager.getGameState());
    }

    @Test
    void detectsStalemate() {
        // A well-known minimal stalemate position: Black to move, no legal moves, not in check.
        BoardManager boardManager = new BoardManager("7k/5Q2/6K1/8/8/8/8/8 b - - 0 1");
        assertTrue(boardManager.isStalemate());
        assertFalse(boardManager.isCheck());
        assertEquals(GameState.DRAW_STALEMATE, boardManager.getGameState());
    }

    @Test
    void copyIsIndependent() {
        BoardManager original = new BoardManager();
        original.doMoveUci("e2e4");
        BoardManager copy = original.copy();
        copy.doMoveUci("e7e5");
        assertNotEquals(original.getFen(), copy.getFen());
    }
}
