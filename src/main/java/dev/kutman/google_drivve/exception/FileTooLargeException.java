package dev.kutman.google_drivve.exception;

public class FileTooLargeException extends RuntimeException {
    public FileTooLargeException() {
        super("file is too large");
    }
}
