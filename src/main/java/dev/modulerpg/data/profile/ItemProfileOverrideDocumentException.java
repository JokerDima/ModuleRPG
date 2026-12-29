package dev.modulerpg.data.profile;

import java.io.IOException;

/** A document-level failure: the caller must retain the last-known-good snapshot. */
public final class ItemProfileOverrideDocumentException extends IOException {
    public ItemProfileOverrideDocumentException(String message) {
        super(message);
    }

    public ItemProfileOverrideDocumentException(String message, Throwable cause) {
        super(message, cause);
    }
}
