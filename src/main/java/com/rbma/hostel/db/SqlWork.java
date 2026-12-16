package com.rbma.hostel.db;

/** Work that runs inside one database transaction. */
@FunctionalInterface
public interface SqlWork<T> {
    T run() throws Exception;
}
