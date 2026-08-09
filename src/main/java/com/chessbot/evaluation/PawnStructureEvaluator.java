package com.chessbot.evaluation;

import com.github.bhlangonijr.chesslib.Board;
import com.github.bhlangonijr.chesslib.Piece;
import com.github.bhlangonijr.chesslib.Side;
import com.github.bhlangonijr.chesslib.Square;
import com.chessbot.utils.Constants;

/**
 * Scores common pawn-structure features: doubled pawns, isolated pawns,
 * passed pawns, and simple advancement. Pawn structure is famously
 * "the skeleton of the position" — weaknesses created here tend to be
 * permanent, so even a lightweight model of it noticeably improves play.
 */
public class PawnStructureEvaluator {

    public int evaluate(Board board) {
        int[] whitePawnFiles = countPerFile(board, Piece.WHITE_PAWN);
        int[] blackPawnFiles = countPerFile(board, Piece.BLACK_PAWN);

        int score = 0;
        score += doubledPawnScore(whitePawnFiles) - doubledPawnScore(blackPawnFiles);
        score += isolatedPawnScore(whitePawnFiles) - isolatedPawnScore(blackPawnFiles);
        score += passedAndAdvancementScore(board, Side.WHITE, whitePawnFiles, blackPawnFiles);
        score -= passedAndAdvancementScore(board, Side.BLACK, blackPawnFiles, whitePawnFiles);
        return score;
    }

    private int[] countPerFile(Board board, Piece pawn) {
        int[] counts = new int[8];
        long bitboard = board.getBitboard(pawn);
        while (bitboard != 0L) {
            int squareIndex = Long.numberOfTrailingZeros(bitboard);
            bitboard &= bitboard - 1;
            counts[squareIndex % 8]++;
        }
        return counts;
    }

    private int doubledPawnScore(int[] filesCount) {
        int penalty = 0;
        for (int count : filesCount) {
            if (count > 1) {
                penalty += (count - 1) * Constants.DOUBLED_PAWN_PENALTY;
            }
        }
        return -penalty;
    }

    private int isolatedPawnScore(int[] filesCount) {
        int penalty = 0;
        for (int file = 0; file < 8; file++) {
            if (filesCount[file] == 0) {
                continue;
            }
            boolean hasLeftNeighbour = file > 0 && filesCount[file - 1] > 0;
            boolean hasRightNeighbour = file < 7 && filesCount[file + 1] > 0;
            if (!hasLeftNeighbour && !hasRightNeighbour) {
                penalty += filesCount[file] * Constants.ISOLATED_PAWN_PENALTY;
            }
        }
        return -penalty;
    }

    /** Combines "no enemy pawn can ever stop this pawn" (passed pawn) with a simple advancement bonus. */
    private int passedAndAdvancementScore(Board board, Side side, int[] ownFiles, int[] enemyFiles) {
        Piece ownPawn = side == Side.WHITE ? Piece.WHITE_PAWN : Piece.BLACK_PAWN;
        long bitboard = board.getBitboard(ownPawn);
        int score = 0;
        while (bitboard != 0L) {
            int squareIndex = Long.numberOfTrailingZeros(bitboard);
            bitboard &= bitboard - 1;
            Square square = Square.squareAt(squareIndex);
            int file = squareIndex % 8;
            int rank = squareIndex / 8; // 0..7, rank0 = rank1

            int advancement = side == Side.WHITE ? rank : 7 - rank;
            score += advancement * Constants.PAWN_ADVANCE_BONUS;

            if (isPassedPawn(side, file, rank, enemyFiles, board)) {
                // Bonus grows the closer the pawn is to promoting.
                int squaresFromPromotion = side == Side.WHITE ? (7 - rank) : rank;
                score += Constants.PASSED_PAWN_BASE_BONUS + (6 - squaresFromPromotion) * 5;
            }
        }
        return score;
    }

    private boolean isPassedPawn(Side side, int file, int rank, int[] enemyFiles, Board board) {
        // A pawn is passed if there is no enemy pawn on its file or adjacent files
        // that is still ahead of it (i.e. could ever block or capture it).
        for (int f = Math.max(0, file - 1); f <= Math.min(7, file + 1); f++) {
            if (enemyFiles[f] == 0) {
                continue;
            }
            if (hasEnemyPawnAhead(board, side, f, rank)) {
                return false;
            }
        }
        return true;
    }

    private boolean hasEnemyPawnAhead(Board board, Side side, int file, int rank) {
        Piece enemyPawn = side == Side.WHITE ? Piece.BLACK_PAWN : Piece.WHITE_PAWN;
        if (side == Side.WHITE) {
            for (int r = rank + 1; r <= 7; r++) {
                if (board.getPiece(Square.squareAt(r * 8 + file)) == enemyPawn) {
                    return true;
                }
            }
        } else {
            for (int r = rank - 1; r >= 0; r--) {
                if (board.getPiece(Square.squareAt(r * 8 + file)) == enemyPawn) {
                    return true;
                }
            }
        }
        return false;
    }
}
