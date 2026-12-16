package com.rbma.hostel.web;

/** A controller method that handles one route. */
@FunctionalInterface
public interface Handler {
    Response handle(Request request) throws Exception;
}
