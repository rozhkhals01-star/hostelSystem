package com.rbma.hostel;

import com.rbma.hostel.controller.AuthController;
import com.rbma.hostel.controller.BookingController;
import com.rbma.hostel.controller.GuestPortalController;
import com.rbma.hostel.controller.ReportController;
import com.rbma.hostel.controller.RoomController;
import com.rbma.hostel.db.Database;
import com.rbma.hostel.db.DatabaseInitializer;
import com.rbma.hostel.repository.BedRepository;
import com.rbma.hostel.repository.BillingRepository;
import com.rbma.hostel.repository.BookingRepository;
import com.rbma.hostel.repository.RoomRepository;
import com.rbma.hostel.repository.StaffRepository;
import com.rbma.hostel.security.PasswordHasher;
import com.rbma.hostel.security.GuestLookupLimiter;
import com.rbma.hostel.service.AuthService;
import com.rbma.hostel.service.BillingService;
import com.rbma.hostel.service.BookingService;
import com.rbma.hostel.service.ReportService;
import com.rbma.hostel.service.RoomService;
import com.rbma.hostel.view.ErrorView;
import com.rbma.hostel.web.HttpApp;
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

        // ----- page layout and style sheet, access and security (US-07, US-08, NFR-07) -----
        router.staticResource("/style.css", "/static/style.css", "text/css; charset=utf-8");
        router.setErrorPageRenderer(ErrorView::render);
        StaffRepository staffRepo = new StaffRepository(db);
        AuthService authService = new AuthService(staffRepo, new PasswordHasher());
        authService.createDefaultAccountsIfEmpty();
        new AuthController(authService).register(router);

        // ----- rooms and beds (US-02, US-09, US-10) -----
        RoomRepository roomRepo = new RoomRepository(db);
        BedRepository bedRepo = new BedRepository(db);
        new RoomController(new RoomService(db, roomRepo, bedRepo)).register(router);

        // ----- bookings, check-in, check-out (US-01, US-06, US-11, US-12, US-13, US-16) -----
        BookingRepository bookingRepo = new BookingRepository(db);
        BillingRepository billingRepo = new BillingRepository(db);
        BookingService bookingService = new BookingService(db, bookingRepo, bedRepo, billingRepo);

        // ----- billing (US-14, US-15, US-03) -----
        BillingService billingService = new BillingService(db, bookingRepo, billingRepo);
        new BookingController(bookingService, billingService).register(router);

        // ----- guest portal (US-03), no login, limited failed lookups (R-08) -----
        new GuestPortalController(billingService, new GuestLookupLimiter(10, 15)).register(router);

        // ----- occupancy report (US-05) -----
        new ReportController(new ReportService(bedRepo)).register(router);

        new HttpApp(router, sessions).start(config.getInt("server.port", 8080));
    }
}
