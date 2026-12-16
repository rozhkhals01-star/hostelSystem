package com.rbma.hostel;

import com.rbma.hostel.db.Database;
import com.rbma.hostel.db.DatabaseInitializer;
import com.rbma.hostel.domain.Booking;
import com.rbma.hostel.domain.BookingStatus;
import com.rbma.hostel.repository.BedRepository;
import com.rbma.hostel.repository.BillingRepository;
import com.rbma.hostel.repository.BookingRepository;
import com.rbma.hostel.repository.RoomRepository;
import com.rbma.hostel.service.BookingService;
import com.rbma.hostel.service.BusinessException;
import com.rbma.hostel.service.ReportService;
import com.rbma.hostel.service.RoomService;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class AriBookingReportTest {
    @Test
    void checkInAndOutUpdateLiveOccupancy() {
        String url = "jdbc:h2:mem:" + UUID.randomUUID().toString().replace("-", "")
                + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";
        Database db = new Database(url, "sa", "", 30);
        new DatabaseInitializer(db).initialise();
        BedRepository beds = new BedRepository(db);
        RoomService rooms = new RoomService(db, new RoomRepository(db), beds);
        BookingService bookings = new BookingService(db, new BookingRepository(db), beds,
                new BillingRepository(db));
        ReportService reports = new ReportService(beds);
        rooms.addRoom("101", "1", "1");
        Booking first = bookings.createBooking("Test Guest", "TEST1", null,
                LocalDate.now().toString(), null, null);
        Booking second = bookings.createBooking("Other Guest", "TEST2", null,
                LocalDate.now().toString(), null, null);
        bookings.checkInGuest(first.getBookingId());
        assertEquals(1, beds.countOccupiedBeds());
        assertNotNull(reports.buildOccupancyReport(LocalDate.now()));
        assertThrows(BusinessException.class, () -> bookings.checkInGuest(second.getBookingId()));
        assertEquals(BookingStatus.PENDING, bookings.getBooking(second.getBookingId()).getStatus());
        assertEquals(BookingStatus.COMPLETED, bookings.checkOutGuest(first.getBookingId()).getStatus());
        assertEquals(0, beds.countOccupiedBeds());
    }
}
