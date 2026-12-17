package com.rbma.hostel;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.rbma.hostel.db.Database;
import com.rbma.hostel.db.DatabaseInitializer;
import com.rbma.hostel.domain.Staff;
import com.rbma.hostel.repository.StaffRepository;
import com.rbma.hostel.security.PasswordHasher;
import com.rbma.hostel.service.AuthService;
import com.rbma.hostel.service.BusinessException;
import com.rbma.hostel.web.Access;
import com.rbma.hostel.web.Request;
import com.rbma.hostel.web.Response;
import com.rbma.hostel.web.Router;
import com.rbma.hostel.web.SessionManager;
import com.rbma.hostel.web.SessionUser;
import org.junit.jupiter.api.Test;

/** US-07 login and role checks, US-08 staff accounts, NFR-07 salted hashes. */
class StaffAccountSecurityTest {

    private static final Database DB = createDatabase();
    private static final StaffRepository STAFF = new StaffRepository(DB);
    private static final AuthService AUTH = new AuthService(STAFF, new PasswordHasher());

    static {
        AUTH.createDefaultAccountsIfEmpty();
    }

    /** Fresh in-memory database (H2 in MySQL mode) with the real schema.sql. */
    private static Database createDatabase() {
        Database db = new Database("jdbc:h2:mem:security_test_" + System.nanoTime()
                + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1", "sa", "", 5);
        new DatabaseInitializer(db).initialise();
        return db;
    }

    @Test
    void passwordsAreStoredAsSaltedHashes() {
        PasswordHasher hasher = new PasswordHasher();
        String h1 = hasher.hash("secret123");
        String h2 = hasher.hash("secret123");
        assertNotEquals(h1, h2, "same password must give different hashes (salt)");
        assertFalse(h1.contains("secret123"));
        assertTrue(hasher.matches("secret123", h1));
        assertFalse(hasher.matches("Secret123", h1));
        assertTrue(STAFF.findByUsername("manager").get().getPasswordHash().startsWith("pbkdf2$"));
    }

    @Test
    void loginAcceptsRightPasswordOnly() {
        assertTrue(AUTH.login("manager", "manager123").isPresent());
        assertTrue(AUTH.login("manager", "wrong").isEmpty());
        assertTrue(AUTH.login("nobody", "manager123").isEmpty());
    }

    @Test
    void deactivatedAccountCannotLogIn() {
        Staff s = AUTH.createStaff("Temp Person", "temp.user", "RECEPTIONIST", "password1");
        assertTrue(AUTH.login("temp.user", "password1").isPresent());
        int managerId = STAFF.findByUsername("manager").get().getStaffId();
        AUTH.deactivateStaff(s.getStaffId(), managerId);
        assertTrue(AUTH.login("temp.user", "password1").isEmpty());
        assertEquals("DUPLICATE", assertThrows(BusinessException.class,
                () -> AUTH.createStaff("Again", "temp.user", "RECEPTIONIST", "password1")).getCode());
    }

    @Test
    void routerEnforcesLoginAndManagerRole() {
        SessionManager sessions = new SessionManager(30);
        Router router = new Router();
        router.get("/report", Access.MANAGER, req -> Response.html("report"));
        router.get("/dashboard", Access.STAFF, req -> Response.html("dashboard"));
        router.get("/guest", Access.PUBLIC, req -> Response.html("guest"));

        assertEquals(303, router.handle(request("/dashboard", null, sessions)).status());
        assertEquals(200, router.handle(request("/guest", null, sessions)).status());

        String receptionist = login(sessions, "RECEPTIONIST");
        assertEquals(200, router.handle(request("/dashboard", receptionist, sessions)).status());
        assertEquals(403, router.handle(request("/report", receptionist, sessions)).status());

        String manager = login(sessions, "MANAGER");
        assertEquals(200, router.handle(request("/report", manager, sessions)).status());
        assertEquals(404, router.handle(request("/nothing", manager, sessions)).status());
    }

    private static String login(SessionManager sessions, String role) {
        var session = sessions.create();
        session.setUser(new SessionUser(1, "u", "User", role));
        return session.getId();
    }

    private static Request request(String path, String sessionId, SessionManager sessions) {
        return new Request("GET", path, null, null, sessionId, "127.0.0.1", sessions);
    }
}
