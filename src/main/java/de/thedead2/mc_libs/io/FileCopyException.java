package de.thedead2.mc_libs.io;

public class FileCopyException extends RuntimeException {

    public FileCopyException(String message) {
        super(message);
    }

    public FileCopyException(String message, Throwable throwable) {
        super(message, throwable);
    }
}
