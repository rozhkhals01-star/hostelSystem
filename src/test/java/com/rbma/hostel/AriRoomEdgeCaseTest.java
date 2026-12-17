package com.rbma.hostel;

import com.rbma.hostel.db.Database;
import com.rbma.hostel.db.DatabaseInitializer;
import com.rbma.hostel.repository.BedRepository;
import com.rbma.hostel.repository.BookingRepository;
import com.rbma.hostel.repository.BillingRepository;
import com.rbma.hostel.repository.RoomRepository;
import com.rbma.hostel.service.BookingService;
import com.rbma.hostel.service.BusinessException;
import com.rbma.hostel.service.ReportService;
import com.rbma.hostel.service.RoomService;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.junit.jupiter.api.Assertions.*;

class AriRoomEdgeCaseTest {
    private RoomService rooms;
    private BookingService bookings;
    private ReportService reports;
    private BedRepository beds;

    @BeforeEach
    void setUp() {
        String url = "jdbc:h2:mem:" + UUID.randomUUID().toString().replace("-", "")
                + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        Database db = new Database(url, "sa", "", 5);
        new DatabaseInitializer(db).initialise();
        beds = new BedRepository(db);
        rooms = new RoomService(db, new RoomRepository(db), beds);
        bookings = new BookingService(db, new BookingRepository(db), beds, new BillingRepository(db));
        reports = new ReportService(beds);
    }

    @ParameterizedTest
    @ValueSource(strings = {"1", "4", "50"})
    void roomCreatesOneBedPerCapacity(String capacity) {
        rooms.addRoom("101", "1", capacity);
        assertEquals(Integer.parseInt(capacity), beds.countBeds());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "51", "abc"})
    void invalidCapacityDoesNotSaveRoom(String capacity) {
        BusinessException error = assertThrows(BusinessException.class,
                () -> rooms.addRoom("101", "1", capacity));
        assertEquals("INVALID", error.getCode());
        assertTrue(rooms.listRooms().isEmpty());
    }

    @Test
    void blankCapacityIsRequired() {
        BusinessException error = assertThrows(BusinessException.class,
                () -> rooms.addRoom("101", "1", " "));
        assertEquals("REQUIRED", error.getCode());
        assertEquals("capacity", error.getField());
    }

    @Test
    void duplicateRoomIsRejected() {
        rooms.addRoom("101", "1", "2");
        BusinessException error = assertThrows(BusinessException.class,
                () -> rooms.addRoom("101", "2", "3"));
        assertEquals("DUPLICATE", error.getCode());
        assertEquals(2, beds.countBeds());
    }

    @Test
    void checkInAndOutUpdateOccupancyReport() {
        rooms.addRoom("101", "1", "2");
        var booking = bookings.createBooking("Demo Guest", "TEST-ARI", null,
                LocalDate.now().toString(), null, null);
        bookings.checkInGuest(booking.getBookingId());
        var occupied = reports.buildOccupancyReport(LocalDate.now());
        assertEquals(2, occupied.getTotalBeds());
        assertEquals(1, occupied.getOccupiedBeds());
        assertEquals(50.0, occupied.getOccupancyPercent(), 0.001);
        bookings.checkOutGuest(booking.getBookingId());
        assertEquals(2, reports.buildOccupancyReport(LocalDate.now()).getFreeBeds());
    }
}
