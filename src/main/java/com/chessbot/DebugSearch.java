package com.chessbot;
import com.chessbot.chess.BoardManager;
import com.chessbot.engine.ChessEngine;
import com.chessbot.bot.ChessBot;
import com.chessbot.utils.MoveNotation;
public class DebugSearch {
    public static void main(String[] args) {
        BoardManager bm = new BoardManager("3k4/8/3K4/8/8/8/8/4R3 w - - 0 1");
        ChessBot bot = new ChessBot(new ChessEngine(), new com.chessbot.bot.TimeManager());
        com.chessbot.engine.SearchResult res = bot.getEngine().getSearch().search(bm.getBoard(), 1, 5000);
        System.out.println("Result: " + res);
    }
}
