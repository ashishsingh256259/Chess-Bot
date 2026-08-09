package com.chessbot.evaluation;

import com.github.bhlangonijr.chesslib.Board;
import com.github.bhlangonijr.chesslib.Piece;
import com.chessbot.utils.Constants;

/**
 * Our own static position evaluation function.
 * <p>
 * Returns a score in centipawns from <b>White's</b> perspective: positive
 * means White is better, negative means Black is better, values near zero
 * mean the position is roughly balanced. The search (Negamax) is
 * responsible for flipping the sign for the side to move — this class
 * always answers "how good is this position for White".
 * <p>
 * The final score is a weighted sum of independent heuristics, each
 * implemented in its own small class so it can be understood, tested and
 * tuned in isolation:
 * <ul>
 *   <li>{@link MaterialEvaluator} – piece counts and the bishop-pair bonus</li>
 *   <li>{@link PieceSquareEvaluator} – where pieces stand on the board</li>
 *   <li>{@link MobilityEvaluator} – how many useful moves each side has</li>
 *   <li>{@link CenterEvaluator} – control of d4/e4/d5/e5</li>
 *   <li>{@link KingSafetyEvaluator} – pawn shield / exposed king</li>
 *   <li>{@link PawnStructureEvaluator} – doubled/isolated/passed pawns</li>
 * </ul>
 */
public class Evaluator {

    private final MaterialEvaluator materialEvaluator = new MaterialEvaluator();
    private final PieceSquareEvaluator pieceSquareEvaluator = new PieceSquareEvaluator();
    private final MobilityEvaluator mobilityEvaluator = new MobilityEvaluator();
    private final CenterEvaluator centerEvaluator = new CenterEvaluator();
    private final KingSafetyEvaluator kingSafetyEvaluator = new KingSafetyEvaluator();
    private final PawnStructureEvaluator pawnStructureEvaluator = new PawnStructureEvaluator();

    /** Fast path used millions of times during search: no breakdown object allocation. */
    public int evaluate(Board board) {
        boolean endgame = isEndgame(board);

        int score = 0;
        score += materialEvaluator.evaluateMaterial(board);
        score += materialEvaluator.evaluateBishopPair(board);
        score += pieceSquareEvaluator.evaluate(board, endgame);
        score += mobilityEvaluator.evaluate(board);
        score += centerEvaluator.evaluate(board);
        score += kingSafetyEvaluator.evaluate(board, endgame);
        score += pawnStructureEvaluator.evaluate(board);
        return score;
    }

    /** Slow path for debugging/UI/tests: same numbers, itemised. */
    public EvaluationBreakdown evaluateWithBreakdown(Board board) {
        boolean endgame = isEndgame(board);

        int material = materialEvaluator.evaluateMaterial(board);
        int bishopPair = materialEvaluator.evaluateBishopPair(board);
        int pieceSquare = pieceSquareEvaluator.evaluate(board, endgame);
        int mobility = mobilityEvaluator.evaluate(board);
        int center = centerEvaluator.evaluate(board);
        int kingSafety = kingSafetyEvaluator.evaluate(board, endgame);
        int pawnStructure = pawnStructureEvaluator.evaluate(board);

        int total = material + bishopPair + pieceSquare + mobility + center + kingSafety + pawnStructure;

        return new EvaluationBreakdown(material, pieceSquare, mobility, center,
                kingSafety, pawnStructure, bishopPair, total);
    }

    /**
     * Simple, cheap endgame detector: true once both sides have no queens,
     * or total non-king material has dropped below roughly two minor pieces
     * and a rook per side. Good enough to switch the king PST and disable
     * king-safety penalties without costing meaningful search time.
     */
    public static boolean isEndgame(Board board) {
        boolean noQueens = board.getBitboard(Piece.WHITE_QUEEN) == 0L && board.getBitboard(Piece.BLACK_QUEEN) == 0L;
        if (noQueens) {
            return true;
        }
        int nonPawnNonKingMaterial =
                Long.bitCount(board.getBitboard(Piece.WHITE_KNIGHT)) * Constants.KNIGHT_VALUE
                        + Long.bitCount(board.getBitboard(Piece.WHITE_BISHOP)) * Constants.BISHOP_VALUE
                        + Long.bitCount(board.getBitboard(Piece.WHITE_ROOK)) * Constants.ROOK_VALUE
                        + Long.bitCount(board.getBitboard(Piece.WHITE_QUEEN)) * Constants.QUEEN_VALUE
                        + Long.bitCount(board.getBitboard(Piece.BLACK_KNIGHT)) * Constants.KNIGHT_VALUE
                        + Long.bitCount(board.getBitboard(Piece.BLACK_BISHOP)) * Constants.BISHOP_VALUE
                        + Long.bitCount(board.getBitboard(Piece.BLACK_ROOK)) * Constants.ROOK_VALUE
                        + Long.bitCount(board.getBitboard(Piece.BLACK_QUEEN)) * Constants.QUEEN_VALUE;
        return nonPawnNonKingMaterial <= (Constants.ROOK_VALUE * 2 + Constants.BISHOP_VALUE * 2);
    }
}
