package com.rbma.hostel;

import com.rbma.hostel.db.Database;
import com.rbma.hostel.db.DatabaseInitializer;
import com.rbma.hostel.domain.Booking;
import com.rbma.hostel.domain.BookingStatus;
import com.rbma.hostel.repository.BedRepository;
import com.rbma.hostel.repository.BillingRepository;
import com.rbma.hostel.repository.BookingRepository;
import com.rbma.hostel.repository.RoomRepository;
import com.rbma.hostel.service.BillingService;
import com.rbma.hostel.service.BillingSummary;
import com.rbma.hostel.service.BookingService;
import com.rbma.hostel.service.BusinessException;
import com.rbma.hostel.service.RoomService;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class BillingServiceIntegrationTest {

    private Database db;
    private BookingService bookingService;
    private BillingService billingService;

    @BeforeEach
    void setUp() {
        String url = "jdbc:h2:mem:"
                + UUID.randomUUID().toString().replace("-", "")
                + ";MODE=MySQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1";

        db = new Database(url, "sa", "", 10);
        new DatabaseInitializer(db).initialise();

        BedRepository bedRepository = new BedRepository(db);
        BookingRepository bookingRepository = new BookingRepository(db);
        BillingRepository billingRepository = new BillingRepository(db);

        RoomService roomService = new RoomService(
                db,
                new RoomRepository(db),
                bedRepository
        );

        roomService.addRoom("101", "1", "3");

        bookingService = new BookingService(
                db,
                bookingRepository,
                bedRepository,
                billingRepository
        );

        billingService = new BillingService(
                db,
                bookingRepository,
                billingRepository
        );
    }

    @AfterEach
    void tearDown() {
        if (db != null) {
            db.close();
        }
    }

    @Test
    void shouldAddChargeAndUpdateBookingBalance() {
        Booking booking = createCheckedInBooking();

        billingService.addCharge(
                booking.getBookingId(),
                "Room service",
                "120.00",
                null
        );

        Booking updated = bookingService.getBooking(booking.getBookingId());

        assertEquals(BookingStatus.PAYMENT_DUE, updated.getStatus());
        assertMoneyEquals("120.00", updated.getBalance());
    }

    @Test
    void shouldRecordPartialPayment() {
        Booking booking = createCheckedInBooking();

        billingService.addCharge(
                booking.getBookingId(),
                "Accommodation",
                "100.00",
                null
        );

        billingService.recordPayment(
                booking.getBookingId(),
                "40.00",
                "CASH"
        );

        Booking updated = bookingService.getBooking(booking.getBookingId());

        assertEquals(BookingStatus.PAYMENT_DUE, updated.getStatus());
        assertMoneyEquals("60.00", updated.getBalance());
    }

    @Test
    void shouldRestoreCheckedInStatusWhenBalanceIsPaid() {
        Booking booking = createCheckedInBooking();

        billingService.addCharge(
                booking.getBookingId(),
                "Accommodation",
                "80.00",
                null
        );

        billingService.recordPayment(
                booking.getBookingId(),
                "80.00",
                "CARD"
        );

        Booking updated = bookingService.getBooking(booking.getBookingId());

        assertEquals(BookingStatus.CHECKED_IN, updated.getStatus());
        assertMoneyEquals("0.00", updated.getBalance());
    }

    @Test
    void shouldRejectPaymentGreaterThanOutstandingBalance() {
        Booking booking = createCheckedInBooking();
billingService.addCharge(
                booking.getBookingId(),
                "Accommodation",
                "100.00",
                null
        );

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> billingService.recordPayment(
                        booking.getBookingId(),
                        "150.00",
                        "CASH"
                )
        );

        assertEquals("TOO_MUCH", exception.getCode());

        assertMoneyEquals(
                "100.00",
                bookingService.getBooking(booking.getBookingId()).getBalance()
        );
    }

    @Test
    void shouldRejectChargeForPendingBooking() {
        Booking booking = createPendingBooking();

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> billingService.addCharge(
                        booking.getBookingId(),
                        "Room service",
                        "50.00",
                        null
                )
        );

        assertEquals("NOT_IN_HOUSE", exception.getCode());
    }

    @Test
    void shouldRejectZeroPayment() {
        Booking booking = createCheckedInBooking();

        BusinessException exception = assertThrows(
                BusinessException.class,
                () -> billingService.recordPayment(
                        booking.getBookingId(),
                        "0.00",
                        "CASH"
                )
        );

        assertEquals("INVALID", exception.getCode());
    }

    @Test
    void shouldReturnCorrectBillingSummary() {
        Booking booking = createCheckedInBooking();

        billingService.addCharge(
                booking.getBookingId(),
                "Accommodation",
                "100.00",
                null
        );

        billingService.recordPayment(
                booking.getBookingId(),
                "30.00",
                "CASH"
        );

        BillingSummary summary =
                billingService.getBillingSummary(booking.getBookingId());

        assertEquals(1, summary.charges().size());
        assertEquals(1, summary.payments().size());

        assertMoneyEquals("100.00", summary.totalCharges());
        assertMoneyEquals("30.00", summary.totalPayments());
        assertMoneyEquals("70.00", summary.balance());
    }

    private Booking createPendingBooking() {
        return bookingService.createBooking(
                "Test Guest",
                "TEST-" + UUID.randomUUID(),
                "07500000000",
                LocalDate.now().toString(),
                null,
                null
        );
    }

    private Booking createCheckedInBooking() {
        Booking booking = createPendingBooking();

        return bookingService.checkInGuest(booking.getBookingId());
    }

    private void assertMoneyEquals(String expected, BigDecimal actual) {
        assertEquals(
                0,
                new BigDecimal(expected).compareTo(actual),
                "Unexpected monetary amount"
        );
    }
}