package com.chessbot.evaluation;

import com.github.bhlangonijr.chesslib.Board;
import com.github.bhlangonijr.chesslib.Piece;
import com.github.bhlangonijr.chesslib.Side;
import com.github.bhlangonijr.chesslib.Square;
import com.chessbot.utils.Constants;

/**
 * Rewards occupying or attacking the four central squares (d4, e4, d5, e5) —
 * classic opening/middlegame principle: control of the centre gives a piece
 * more scope and restricts the opponent.
 */
public class CenterEvaluator {

    private static final Square[] CENTER_SQUARES = {Square.D4, Square.E4, Square.D5, Square.E5};

    public int evaluate(Board board) {
        int score = 0;
        for (Square square : CENTER_SQUARES) {
            Piece occupant = board.getPiece(square);
            if (occupant != Piece.NONE) {
                score += occupant.getPieceSide() == Side.WHITE
                        ? Constants.CENTER_CONTROL_BONUS
                        : -Constants.CENTER_CONTROL_BONUS;
            }
            // Attacking (not just occupying) a central square is worth half as much.
            if (board.squareAttackedBy(square, Side.WHITE) != 0L) {
                score += Constants.CENTER_CONTROL_BONUS / 2;
            }
            if (board.squareAttackedBy(square, Side.BLACK) != 0L) {
                score -= Constants.CENTER_CONTROL_BONUS / 2;
            }
        }
        return score;
    }
}
