package com.rbma.hostel.db;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.logging.Logger;

/** Creates the tables at start-up by running src/main/resources/db/schema.sql. */
public class DatabaseInitializer {

    private static final Logger LOG = Logger.getLogger(DatabaseInitializer.class.getName());

    private final Database db;

    public DatabaseInitializer(Database db) {
        this.db = db;
    }

    public void initialise() {
        try (InputStream in = DatabaseInitializer.class.getResourceAsStream("/db/schema.sql")) {
            if (in == null) {
                throw new IllegalStateException("db/schema.sql not found");
            }
            db.executeScript(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            LOG.info("Database schema is ready.");
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read schema.sql", e);
        }
    }
}
