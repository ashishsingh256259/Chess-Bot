package com.chessbot.evaluation;

/**
 * Itemised evaluation score, useful for debugging and for explaining the
 * engine's judgement of a position during a viva/demo.
 * All values are centipawns from White's perspective.
 */
public record EvaluationBreakdown(
        int material,
        int pieceSquare,
        int mobility,
        int center,
        int kingSafety,
        int pawnStructure,
        int bishopPair,
        int total
) {
    @Override
    public String toString() {
        return String.format(
                "Material: %+d | PieceSquare: %+d | Mobility: %+d | Center: %+d | " +
                        "KingSafety: %+d | PawnStructure: %+d | BishopPair: %+d | TOTAL: %+d",
                material, pieceSquare, mobility, center, kingSafety, pawnStructure, bishopPair, total);
    }
}
