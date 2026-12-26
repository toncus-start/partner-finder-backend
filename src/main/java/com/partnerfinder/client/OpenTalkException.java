package com.partnerfinder.client;

/**
 * Raised when an OpenTalk API call cannot be completed after retries —
 * either the auth is dead (401/403 after a forced refresh, or the Google
 * id_token itself expired) or a transient 5xx/network error was exhausted.
 *
 * <p>The sync job treats this as "stop the run": the cursor is left at the
 * last fully processed number so the next nightly run retries it.
 */
public class OpenTalkException extends RuntimeException {

    public OpenTalkException(String message) {
        super(message);
    }

    public OpenTalkException(String message, Throwable cause) {
        super(message, cause);
    }
}
