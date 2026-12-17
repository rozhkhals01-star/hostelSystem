package com.rbma.hostel;

import com.rbma.hostel.db.Database;
import com.rbma.hostel.db.DatabaseInitializer;
import com.rbma.hostel.repository.*;
import com.rbma.hostel.service.*;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChangeBedIntegrationTest {
    @Test
    void movingGuestFreesOldBedAndRejectsOccupiedDestination() {
        Database db = new Database("jdbc:h2:mem:" + UUID.randomUUID()
                + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1", "sa", "", 10);
        new DatabaseInitializer(db).initialise();
        BedRepository beds = new BedRepository(db);
        RoomService rooms = new RoomService(db, new RoomRepository(db), beds);
        BookingService bookings = new BookingService(db, new BookingRepository(db), beds, new BillingRepository(db));
        rooms.addRoom("101", "1", "3");
        var a = bookings.createBooking("Guest A", "TESTA", null, LocalDate.now().toString(), null, null);
        var b = bookings.createBooking("Guest B", "TESTB", null, LocalDate.now().toString(), null, null);
        a = bookings.checkInGuest(a.getBookingId());
        b = bookings.checkInGuest(b.getBookingId());
        int oldBed = a.getBedId();
        int destination = beds.findFreeBeds().get(0).getBedId();
        var moved = bookings.changeBed(a.getBookingId(), String.valueOf(destination));
        assertEquals(destination, moved.getBedId().intValue());
        assertTrue(beds.findFreeBeds().stream().anyMatch(x -> x.getBedId() == oldBed));
        String bookingId = b.getBookingId();
        assertThrows(BusinessException.class, () -> bookings.changeBed(bookingId, String.valueOf(destination)));
        assertEquals(2, beds.countOccupiedBeds());
    }
}
