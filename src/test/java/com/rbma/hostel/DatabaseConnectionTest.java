
package com.rbma.hostel;

import com.rbma.hostel.db.Database;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DatabaseConnectionTest {

    private Database database;

    @BeforeEach
    void setUp() {
        database = new Database(
                "jdbc:h2:mem:hostel_test_" + System.nanoTime()
                        + ";MODE=MySQL;DB_CLOSE_DELAY=-1",
                "sa",
                "",
                2
        );

        database.update(
                "CREATE TABLE guests (" +
                "id INT PRIMARY KEY, " +
                "name VARCHAR(100) NOT NULL, " +
                "email VARCHAR(150))"
        );
    }

    @AfterEach
    void tearDown() {
        if (database != null) {
            database.close();
        }
    }

    @Test
    void shouldConnectSuccessfully() {
        assertEquals(1, database.queryInt("SELECT 1"));
    }

    @Test
    void shouldInsertAndRetrieveGuest() {
        database.update(
                "INSERT INTO guests (id, name, email) VALUES (?, ?, ?)",
                1, "Bawan", "bawan@example.com"
        );

        String name = database.queryOne(
                "SELECT name FROM guests WHERE id = ?",
                rs -> rs.getString("name"),
                1
        ).orElse(null);

        assertEquals("Bawan", name);
    }

    @Test
    void shouldUpdateExistingGuest() {
        insertGuest(1, "Bawan");

        database.update(
                "UPDATE guests SET name = ? WHERE id = ?",
                "Mustafa", 1
        );

        String name = database.queryOne(
                "SELECT name FROM guests WHERE id = ?",
                rs -> rs.getString("name"),
                1
        ).orElse(null);

        assertEquals("Mustafa", name);
    }

    @Test
    void shouldDeleteGuest() {
        insertGuest(1, "Bawan");

        database.update(
                "DELETE FROM guests WHERE id = ?",
                1
        );

        int count = database.queryInt(
                "SELECT COUNT(*) FROM guests WHERE id = ?",
                1
        );

        assertEquals(0, count);
    }

    @Test
    void shouldCountMultipleGuests() {
        insertGuest(1, "Bawan");
        insertGuest(2, "Ali");
        insertGuest(3, "Ahmed");

        int count = database.queryInt(
                "SELECT COUNT(*) FROM guests"
        );

        assertEquals(3, count);
    }

    @Test
    void shouldReturnEmptyWhenGuestDoesNotExist() {
        var result = database.queryOne(
                "SELECT name FROM guests WHERE id = ?",
                rs -> rs.getString("name"),
                999
        );

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldPreventDuplicatePrimaryKeys() {
        insertGuest(1, "Bawan");

        assertThrows(RuntimeException.class, () ->
                insertGuest(1, "Ali")
        );
    }

    private void insertGuest(int id, String name) {
        database.update(
                "INSERT INTO guests (id, name) VALUES (?, ?)",
                id, name
        );
    }
}
