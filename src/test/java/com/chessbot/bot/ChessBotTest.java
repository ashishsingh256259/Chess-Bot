package com.chessbot.bot;

import com.chessbot.chess.BoardManager;
import com.chessbot.engine.ChessEngine;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ChessBotTest {

    @Test
    void producesALegalUciMoveFromTheStartPosition() {
        ChessBot bot = new ChessBot(new ChessEngine(6, 8), new TimeManager(2000, 20, 50));
        BoardManager boardManager = new BoardManager();

        String move = bot.makeMove(boardManager, 500);

        assertTrue(com.chessbot.utils.MoveNotation.isValidUciFormat(move));
        assertEquals(com.github.bhlangonijr.chesslib.Side.BLACK, boardManager.getSideToMove(),
                "Applying White's move should hand the turn to Black");
    }

    @Test
    void refusesToMoveWhenGameIsOver() {
        ChessBot bot = new ChessBot();
        BoardManager boardManager = new BoardManager();
        boardManager.doMoveUci("f2f3");
        boardManager.doMoveUci("e7e5");
        boardManager.doMoveUci("g2g4");
        boardManager.doMoveUci("d8h4"); // fool's mate

        assertTrue(boardManager.isGameOver());
        assertThrows(IllegalStateException.class, () -> bot.makeMove(boardManager, 500));
    }

    @Test
    void playsAShortForcedSequenceReasonably() {
        // Sanity/integration check: from a position with a forced mate in 2, the bot should find it
        // quickly rather than crashing or stalling.
        ChessBot bot = new ChessBot(new ChessEngine(8, 8), new TimeManager(3000, 20, 50));
        BoardManager boardManager = new BoardManager("6k1/5ppp/8/8/8/8/6PP/4R1K1 w - - 0 1");

        String move = bot.makeMove(boardManager, 2000);
        assertEquals("e1e8", move);
        assertTrue(boardManager.isCheckmate());
    }
}
