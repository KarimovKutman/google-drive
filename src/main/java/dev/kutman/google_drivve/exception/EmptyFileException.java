package dev.kutman.google_drivve.exception;

public class EmptyFileException extends RuntimeException {
    public EmptyFileException() {
        super("file is empty");
    }
}
