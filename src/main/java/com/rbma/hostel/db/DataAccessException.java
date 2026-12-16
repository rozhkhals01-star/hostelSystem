package com.rbma.hostel.db;

/** A database error. Unchecked so that services stay simple. */
public class DataAccessException extends RuntimeException {

    private static final long serialVersionUID = 1L;
    public DataAccessException(String message, Throwable cause) {
        super(message, cause);
    }
}
