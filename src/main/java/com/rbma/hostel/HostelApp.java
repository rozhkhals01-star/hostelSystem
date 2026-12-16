package com.rbma.hostel;

import com.rbma.hostel.db.Database;
import com.rbma.hostel.db.DatabaseInitializer;
import com.rbma.hostel.web.Access;
import com.rbma.hostel.web.HttpApp;
import com.rbma.hostel.web.Response;
import com.rbma.hostel.web.Router;
import com.rbma.hostel.web.SessionManager;

/**
 * Builds the layers of the system and connects them (architecture, Figure 10):
 * repositories (data access) -> services (business) -> controllers (presentation) -> router.
 */
public class HostelApp {

    private final AppConfig config;

    public HostelApp(AppConfig config) {
        this.config = config;
    }

    public void start() throws Exception {
        // ----- database (layer 4) -----
        Database db = new Database(config.get("db.url", ""), config.get("db.user", "root"),
                config.get("db.password", ""), config.getInt("db.poolSize", 10));
        new DatabaseInitializer(db).initialise();

        Router router = new Router();
        SessionManager sessions = new SessionManager(30);
        router.get("/", Access.PUBLIC, req -> Response.html(
                "<h1>Hostel Management System</h1><p>The web layer is working.</p>"));

        new HttpApp(router, sessions).start(config.getInt("server.port", 8080));
    }
}
