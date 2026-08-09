package com.chessbot.engine;

/**
 * Thrown internally to unwind the recursive search as soon as the time
 * budget for the current move is exhausted. It is always caught at the top
 * of {@link Search#search}, which then falls back to the best move found by
 * the last <b>fully completed</b> depth — never a partially-searched one.
 */
class SearchTimeoutException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    SearchTimeoutException() {
        super(null, null, false, false); // no message/cause/suppression/stack trace: this fires very often, keep it cheap
    }
}
