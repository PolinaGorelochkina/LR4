package ru.edu.library.events;

public class InvalidBookChangeMessageException extends RuntimeException {
    public InvalidBookChangeMessageException(String message) { super(message); }
    public InvalidBookChangeMessageException(String message, Throwable cause) { super(message, cause); }
}
