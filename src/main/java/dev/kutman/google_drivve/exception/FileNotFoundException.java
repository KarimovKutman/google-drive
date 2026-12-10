package dev.kutman.google_drivve.exception;

public class FileNotFoundException extends RuntimeException {

    public FileNotFoundException() {
        super("file not found");

    }
}
