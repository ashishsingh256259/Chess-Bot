package com.chessbot.engine;

import com.chessbot.utils.Constants;
import com.github.bhlangonijr.chesslib.move.Move;

/**
 * A fixed-size hash table that remembers what the search has already
 * discovered about a position, keyed by its Zobrist hash
 * ({@link com.github.bhlangonijr.chesslib.Board#getZobristKey()}).
 * <p>
 * Chess positions repeat constantly through transposition (different move
 * orders reaching the same position) — without this table the search would
 * redo the same work over and over. Each slot stores the depth the position
 * was searched to, the resulting score, whether that score is exact or just
 * a bound, and the best move found, so it can also seed move ordering.
 * <p>
 * Implementation: a plain array of mutable entries indexed by
 * {@code key % capacity} ("always replace" scheme, optionally depth-preferred —
 * see {@link #store}). This is simpler and more cache-friendly than a
 * {@code HashMap<Long, Entry>}, and avoids the boxing overhead of that
 * approach in the hottest loop of the whole engine.
 */
public class TranspositionTable {

    /** One remembered search result for one position. */
    public static class Entry {
        public long key;
        public int depth;
        public int score;
        public BoundType boundType;
        public Move bestMove;
        public boolean occupied;
    }

    private final Entry[] table;
    private final int capacity;
    private long hits;
    private long lookups;

    public TranspositionTable() {
        this(Constants.DEFAULT_TT_SIZE_MB);
    }

    public TranspositionTable(int sizeMb) {
        // Rough per-entry footprint (object header + fields) ~ 48 bytes; round to a clean number of slots.
        long bytes = (long) sizeMb * 1024 * 1024;
        this.capacity = (int) Math.max(1024, bytes / 48);
        this.table = new Entry[capacity];
        for (int i = 0; i < capacity; i++) {
            table[i] = new Entry();
        }
    }

    private int indexFor(long key) {
        // Spread bits before folding into the table size to reduce clustering.
        long h = key ^ (key >>> 33);
        int idx = (int) (h % capacity);
        return idx < 0 ? idx + capacity : idx;
    }

    /** Looks up a position. Returns null on a miss (or a collision with a different position). */
    public Entry probe(long zobristKey) {
        lookups++;
        Entry entry = table[indexFor(zobristKey)];
        if (entry.occupied && entry.key == zobristKey) {
            hits++;
            return entry;
        }
        return null;
    }

    /**
     * Stores a search result. Uses a depth-preferred replacement scheme: a
     * shallower existing entry for a different position is overwritten
     * freely, but we avoid throwing away a deeper, more valuable search
     * unless the new one is at least as deep.
     */
    public void store(long zobristKey, int depth, int score, BoundType boundType, Move bestMove) {
        Entry entry = table[indexFor(zobristKey)];
        if (entry.occupied && entry.key == zobristKey && entry.depth > depth) {
            // Keep the deeper, more trustworthy result for the exact same position.
            return;
        }
        entry.key = zobristKey;
        entry.depth = depth;
        entry.score = score;
        entry.boundType = boundType;
        entry.bestMove = bestMove;
        entry.occupied = true;
    }

    public void clear() {
        for (Entry entry : table) {
            entry.occupied = false;
        }
        hits = 0;
        lookups = 0;
    }

    public int capacity() {
        return capacity;
    }

    public double hitRate() {
        return lookups == 0 ? 0.0 : (double) hits / lookups;
    }
}
