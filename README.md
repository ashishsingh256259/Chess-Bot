# ChessBot

A from-scratch Java chess-playing engine built for a college automated
chess-bot competition. It plays complete, legal games of chess
autonomously, using our **own** move-selection intelligence — no
Stockfish, no external chess engine, no cloud AI.

## Competition constraints (and how this project meets them)

| Constraint | How it's satisfied |
|---|---|
| Stockfish strictly not allowed | Not referenced anywhere in the project (verified by a repo-wide search — see "Self-verification" below). |
| No other external chess engines | The only third-party library is chesslib, used exclusively for rules (see below). |
| Chess libraries are allowed | [chesslib](https://github.com/bhlangonijr/chesslib) is used for board representation, legal move generation, FEN, and check/checkmate/stalemate detection. |
| Java, Maven | Java 17, Maven `pom.xml` included. |
| Bot plays automatically | `ChessBot.makeMove(BoardManager)` needs no human input. |
| 5-minute time control | `TimeManager` allocates and enforces a time budget per move, see below. |

**What chesslib is used for, precisely:** board state, legal move
generation, applying/undoing moves, FEN parsing/generation, and
check/checkmate/stalemate/draw detection — i.e. the rules of chess.

**What chesslib is *not* used for:** chesslib has no evaluation function,
no search, and makes no move-selection decisions anywhere in this
project. Every decision about *which* move to play comes from
`src/main/java/com/chessbot/engine` and `.../evaluation`, written for
this project.

## Architecture

```
src/main/java/com/chessbot/
├── Main.java                     Entry point (selfplay / move / stdio modes)
│
├── chess/
│   ├── BoardManager.java         Wraps chesslib's Board with a UCI-friendly API
│   └── GameState.java            Enum: in-progress / checkmate / stalemate / draw reasons
│
├── engine/
│   ├── ChessEngine.java          Public façade: wires Evaluator + Search + TT together
│   ├── Search.java               Negamax + alpha-beta + iterative deepening + quiescence
│   ├── MoveOrdering.java         TT move → promotions → MVV-LVA captures → killers → history
│   ├── TranspositionTable.java   Fixed-size hash table keyed by Zobrist hash
│   ├── BoundType.java            EXACT / LOWER_BOUND / UPPER_BOUND for TT entries
│   ├── SearchResult.java         Best move + score + depth + node count + time
│   └── SearchTimeoutException.java  Internal: unwinds the search when time is up
│
├── evaluation/
│   ├── Evaluator.java            Combines all components into one White-relative score
│   ├── MaterialEvaluator.java    Piece values + bishop-pair bonus
│   ├── PieceSquareEvaluator.java Per-square positional tables (with an endgame king table)
│   ├── MobilityEvaluator.java    Legal-move-count comparison
│   ├── CenterEvaluator.java      d4/e4/d5/e5 occupation + attack bonus
│   ├── KingSafetyEvaluator.java  Pawn shield + exposed-king penalties
│   ├── PawnStructureEvaluator.java  Doubled / isolated / passed pawns + advancement
│   └── EvaluationBreakdown.java  Itemised score, for debugging/demos
│
├── bot/
│   ├── ChessBot.java             Orchestrates one move: engine call → apply → return UCI
│   ├── TimeManager.java          Clock-aware per-move time budgeting
│   ├── SelfPlayRunner.java       Local Bot-vs-Bot game runner with progress logging
│   ├── CompetitionAdapter.java   Interface isolating the (unknown) competition protocol
│   └── StdioAdapter.java         A working default adapter: simple stdin/stdout text protocol
│
└── utils/
    ├── Constants.java            All tunable numbers in one place
    └── MoveNotation.java         UCI string ⇄ chesslib Move conversions
```

## How the engine works

### Evaluation

`Evaluator.evaluate(board)` returns a centipawn score from **White's**
perspective (positive = White is better). It is the sum of:

1. **Material** — Pawn 100, Knight 320, Bishop 330, Rook 500, Queen 900
   (King 20000, used only as a sentinel value, never actually traded).
2. **Piece-square tables** — separate tables per piece type rewarding
   good squares (knights toward the centre, king tucked away early,
   king centralised in the endgame — the engine detects "endgame" once
   both queens are off or material drops below roughly two minors +
   a rook per side).
3. **Mobility** — difference in legal (non-pawn) move count between the
   two sides.
4. **Center control** — bonus for occupying or attacking d4/e4/d5/e5.
5. **King safety** — pawn-shield bonus, and penalties for an exposed
   king or squares near it being attacked. Disabled in the endgame,
   where the piece-square table already rewards king activity instead.
6. **Pawn structure** — penalties for doubled/isolated pawns, bonuses
   for passed pawns (scaled by how close to promotion) and general
   advancement.
7. **Bishop pair** — a small bonus for keeping both bishops.

`ChessEngine.evaluateWithBreakdown(boardManager)` returns each of these
numbers separately (`EvaluationBreakdown`) for debugging or a viva demo.

### Search

`Search` implements **Negamax** (the single-function formulation of
Minimax for zero-sum games) with:

- **Alpha-beta pruning** — skips branches that cannot affect the final
  decision.
- **Iterative deepening** — searches depth 1, then 2, then 3, ...
  Each shallow pass is cheap and fills the transposition table /
  move-ordering heuristics so deeper passes prune far more. Crucially,
  it also means the engine always has a complete answer ready if the
  clock runs out mid-depth — **an aborted depth's partial result is
  always discarded**; the move returned is always from the last fully
  completed depth (see `Search.search`).
- **Quiescence search** at the leaves — extends the search along
  capture sequences (and forced replies while in check) so the engine
  doesn't misjudge a position where a piece is about to be recaptured
  (the classic alpha-beta "horizon effect").
- **Move ordering** (`MoveOrdering`) — tries the transposition table's
  remembered best move first, then promotions, then captures ranked by
  MVV-LVA (Most Valuable Victim − Least Valuable Attacker), then killer
  moves (quiet moves that caused a cutoff at the same ply in a sibling
  branch), then the history heuristic.
- **Transposition table** (`TranspositionTable`) — a fixed-size array
  keyed by the position's Zobrist hash (from chesslib), storing depth,
  score, bound type, and best move, with a depth-preferred replacement
  scheme.

Checkmate is scored as `MATE_VALUE - ply`, so the engine always prefers
a mate found sooner over one found later, and stalemate/repetition/
fifty-move/insufficient-material positions are scored as a draw (0)
during search, not just at the root.

### Time management

`TimeManager` divides the remaining clock by an estimate of moves left
(shrinking as the game progresses, so later — often more critical —
moves get more time), clamps the result so no single move can consume
more than a configurable fraction of the remaining clock, and always
leaves a small safety overhead. `Search` checks the clock every few
thousand nodes (not every node, to keep the check itself cheap) and
aborts immediately when time is up, via an internal unchecked
exception that unwinds the recursion — every recursive call is wrapped
in `try { ... } finally { board.undoMove(); }`, so even an abandoned
search always leaves the board in a consistent state.

## Building

```bash
mvn clean package
```

This compiles the project, runs the full JUnit test suite, and
produces an executable "fat jar" at `target/chessbot.jar` (via the
Shade plugin) containing chesslib, so it can be run standalone.

> **Note on the chesslib dependency:** chesslib is published via
> [JitPack](https://jitpack.io), not directly to Maven Central. The
> `pom.xml` already declares the JitPack repository, so a normal
> `mvn clean package` on a machine with internet access resolves it
> automatically — nothing extra to configure.

## Running

```bash
# Full Bot-vs-Bot game with the standard 5-minute-per-side clock,
# printing move-by-move progress (depth, time, eval, remaining clock):
java -jar target/chessbot.jar selfplay

# Same, with a custom total game time in milliseconds (e.g. 60s/side, for a quick demo):
java -jar target/chessbot.jar selfplay 60000

# Analyse one position: prints the evaluation breakdown and the engine's chosen move.
java -jar target/chessbot.jar move "rnbqkbnr/pppppppp/8/8/4P3/8/PPPP1PPP/RNBQKBNR b KQkq e3 0 1" 5000

# Simple stdin/stdout text protocol for a subprocess-driven harness (see below):
java -jar target/chessbot.jar stdio
```

### Running Bot vs Bot

`selfplay` mode plays a complete game between two independent
`ChessBot` instances (separate engines, separate clocks) and prints,
for every move:

```
Move 1
White: d2d4   Depth: 6   Time: 421 ms   Eval: 34 cp     Remaining: 299579 ms
Black: g8f6   Depth: 6   Time: 398 ms   Eval: -12 cp    Remaining: 299602 ms
```

The game continues automatically until checkmate, stalemate, or another
recognised draw (repetition, fifty-move rule, insufficient material),
at which point the result and final FEN are printed.

### Running tests

```bash
mvn clean test
```

Covers: board initialisation, legal/illegal moves, FEN load/generate,
move/undo, check/checkmate/stalemate detection, evaluation (starting
position near-equal, material swings reflected correctly, centre
control, bishop pair), search (finds forced mates, only ever returns
legal moves, respects its time budget, always returns a *completed*
depth's result, handles an already-checkmated position without
crashing), the transposition table (store/probe, depth-preferred
replacement, no cross-position corruption), and time management
(never over-allocates, never goes negative, responds to remaining
time rather than using a fixed budget every move).

## Integrating with the competition

The organiser's exact automated-match protocol (how a position is
handed to the bot, and how the chosen move is reported back) was not
specified. To keep the engine reusable regardless of what that turns
out to be, all of the chess intelligence is protocol-agnostic:
`ChessBot.makeMove(BoardManager)` just needs a position and returns a
plain UCI string (`"e2e4"`, `"e7e8q"`, ...) — see
`bot/CompetitionAdapter.java` for the isolated integration point and
`bot/StdioAdapter.java` for a working default (a small text protocol
over stdin/stdout: `position fen <FEN>`, `position startpos moves ...`,
`go movetime <ms>` → prints `bestmove <uci>`) that already works with
many simple subprocess-based harnesses. If the real harness turns out
to use a different transport, only `StdioAdapter` (or a new class
implementing `CompetitionAdapter`) needs to change — the engine itself
does not.

## Why Stockfish isn't required

The point of the competition is to demonstrate an understanding of how
a chess engine actually works — board representation and rule
enforcement are a solved, mechanical problem (which is exactly what a
library like chesslib is for), but **evaluating a position** and
**searching the game tree efficiently** are the interesting algorithmic
parts, and they are entirely our own implementation here: a hand-tuned
evaluation function combining seven heuristics, and a Negamax search
with alpha-beta pruning, iterative deepening, a transposition table,
quiescence search, and multiple move-ordering heuristics, all built
from first principles and explainable line by line.

## Project layout notes / self-verification

- No reference to Stockfish, UCI engine binaries, or any external
  chess AI exists anywhere in this repository (only a small,
  self-contained text protocol in `StdioAdapter` that happens to use
  UCI-*like* command names for familiarity — it does not implement the
  UCI specification and does not wrap any external engine).
- `pom.xml` has exactly two dependencies: chesslib (compile scope) and
  JUnit 5 (test scope). No other dependencies were added.
- Every generated move is validated as legal before being applied
  (`BoardManager.doMoveUci` checks candidate moves against chesslib's
  own `legalMoves()` list — chesslib's lower-level `doMove(..., true)`
  intentionally does *not* validate a move's piece-movement pattern,
  only that the resulting position is structurally valid, so this
  extra check matters and is covered by `BoardManagerTest`).
