package com.rbma.hostel.web;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/** What a controller sends back: a status, a content type and a body. */
public class Response {

    private final int status;
    private final String contentType;
    private final byte[] body;
    private final Map<String, String> headers = new LinkedHashMap<>();

    private Response(int status, String contentType, byte[] body) {
        this.status = status;
        this.contentType = contentType;
        this.body = body;
    }

    public static Response html(int status, String html) {
        return new Response(status, "text/html; charset=utf-8", html.getBytes(StandardCharsets.UTF_8));
    }

    public static Response html(String html) {
        return html(200, html);
    }

    public static Response bytes(String contentType, byte[] body) {
        return new Response(200, contentType, body);
    }

    /** Redirect after a POST so that refreshing the page does not repeat the action. */
    public static Response redirect(String location) {
        Response response = new Response(303, "text/plain; charset=utf-8", new byte[0]);
        response.headers.put("Location", location);
        return response;
    }

    public int status() {
        return status;
    }

    public String contentType() {
        return contentType;
    }

    public byte[] body() {
        return body;
    }

    public Map<String, String> headers() {
        return headers;
    }

    /** The body as text (useful in tests). */
    public String text() {
        return new String(body, StandardCharsets.UTF_8);
    }
}
