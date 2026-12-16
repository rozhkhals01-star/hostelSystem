package com.rbma.hostel.web;

/** Builds the HTML page for an error such as 404 or 403. */
@FunctionalInterface
public interface ErrorPageRenderer {
    String render(Request request, int status, String message);
}
