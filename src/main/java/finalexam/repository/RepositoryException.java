package finalexam.repository;

/** Unchecked wrapper for storage failures. */
public class RepositoryException extends RuntimeException {
    public RepositoryException(String message, Throwable cause) {
        super(message, cause);
    }
}
