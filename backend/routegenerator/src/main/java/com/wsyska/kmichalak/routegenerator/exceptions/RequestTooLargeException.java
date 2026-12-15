package com.wsyska.kmichalak.routegenerator.exceptions;

import java.io.IOException;

public class RequestTooLargeException extends IOException {

    private final long maxBytes;

    public RequestTooLargeException(long maxBytes) {
        super("Treść żądania przekracza " + maxBytes + " bajtów");
        this.maxBytes = maxBytes;
    }

    public long maxBytes() {
        return maxBytes;
    }
}
