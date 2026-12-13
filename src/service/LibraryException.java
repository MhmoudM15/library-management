package service;

/**
 * Thrown whenever a use case cannot be completed (item already on loan,
 * unpaid fine above the limit, empty returns bin, ...). Every screen catches it
 * and shows the message to the user instead of crashing.
 */
public class LibraryException extends RuntimeException {

    private static final long serialVersionUID = 1L;

    public LibraryException(String message) {
        super(message);
    }
}
