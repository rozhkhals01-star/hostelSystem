package com.rbma.hostel.web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The web server. Uses the HTTP server that is built into the JDK, so no framework is needed.
 * Turns each browser request into a Request, asks the Router for a Response and writes it back.
 */
public class HttpApp {

    private static final Logger LOG = Logger.getLogger(HttpApp.class.getName());
    private static final int MAX_BODY = 1_000_000;

    private final Router router;
    private final SessionManager sessions;
    private HttpServer server;

    public HttpApp(Router router, SessionManager sessions) {
        this.router = router;
        this.sessions = sessions;
    }

    public void start(int port) throws IOException {
        server = HttpServer.create(new InetSocketAddress(port), 0);
        server.createContext("/", this::handle);
        server.setExecutor(Executors.newFixedThreadPool(16));
        server.start();
        LOG.info("Hostel Management System is running: open http://localhost:" + port);
    }

    public void stop() {
        if (server != null) {
            server.stop(0);
        }
    }

    private void handle(HttpExchange exchange) throws IOException {
        try {
            String body = "";
            if ("POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                try (InputStream in = exchange.getRequestBody()) {
                    byte[] bytes = in.readNBytes(MAX_BODY);
                    body = new String(bytes, StandardCharsets.UTF_8);
                }
            }
            Request request = new Request(
                    exchange.getRequestMethod(),
                    exchange.getRequestURI().getPath(),
                    exchange.getRequestURI().getRawQuery(),
                    body,
                    readSessionCookie(exchange.getRequestHeaders().getFirst("Cookie")),
                    exchange.getRemoteAddress().getAddress().getHostAddress(),
                    sessions);

            Response response = router.handle(request);

            var headers = exchange.getResponseHeaders();
            headers.set("Content-Type", response.contentType());
            headers.set("X-Content-Type-Options", "nosniff");
            headers.set("X-Frame-Options", "DENY");
            if (response.contentType().startsWith("text/html")) {
                headers.set("Cache-Control", "no-store");
            }
            if (request.isNewSession()) {
                headers.add("Set-Cookie", Request.SESSION_COOKIE + "=" + request.sessionId()
                        + "; Path=/; HttpOnly; SameSite=Lax");
            }
            for (Map.Entry<String, String> h : response.headers().entrySet()) {
                headers.set(h.getKey(), h.getValue());
            }
            byte[] out = response.body();
            exchange.sendResponseHeaders(response.status(), out.length == 0 ? -1 : out.length);
            if (out.length > 0) {
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(out);
                }
            }
        } catch (Exception e) {
            LOG.log(Level.SEVERE, "Request failed", e);
            byte[] msg = "Internal error".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(500, msg.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(msg);
            }
        } finally {
            exchange.close();
        }
    }

    private static String readSessionCookie(String cookieHeader) {
        if (cookieHeader == null) {
            return null;
        }
        for (String part : cookieHeader.split(";")) {
            String[] kv = part.trim().split("=", 2);
            if (kv.length == 2 && kv[0].equals(Request.SESSION_COOKIE)) {
                return kv[1];
            }
        }
        return null;
    }
}
