package com.rbma.hostel.service;

import com.rbma.hostel.db.Database;
import com.rbma.hostel.domain.Bed;
import com.rbma.hostel.domain.Booking;
import com.rbma.hostel.domain.BookingStatus;
import com.rbma.hostel.domain.Guest;
import com.rbma.hostel.repository.BedRepository;
import com.rbma.hostel.repository.BillingRepository;
import com.rbma.hostel.repository.BookingRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Optional;

/**
 * Business rules for bookings: create, check-in, check-out, cancel, search and change bed
 * (UC-04 to UC-07, UC-10; Figure 9 BookingService). Follows the Booking state machine (Figure 7).
 */
public class BookingService {

    /** Letters and digits that are easy to read (no 0/O or 1/I). */
    private static final String ID_CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";

    private final SecureRandom random = new SecureRandom();
    private final Database db;
    private final BookingRepository bookingRepo;
    private final BedRepository bedRepo;
    private final BillingRepository billingRepo;

    public BookingService(Database db, BookingRepository bookingRepo, BedRepository bedRepo,
                          BillingRepository billingRepo) {
        this.db = db;
        this.bookingRepo = bookingRepo;
        this.bedRepo = bedRepo;
        this.billingRepo = billingRepo;
    }

    // ---------- US-11 create booking (UC-04) ----------

    public Booking createBooking(String fullName, String passportId, String phone,
                                 String arrivalDateText, String arrivalTimeText, Integer staffId) {
        String name = fullName == null ? "" : fullName.trim();
        String passport = passportId == null ? "" : passportId.trim().toUpperCase();
        requireText(name, 100, "fullName", "Guest name is required.", "Guest name is too long.");
        requireText(passport, 50, "passportId", "Passport / ID number is required.",
                "Passport / ID number is too long.");
        if (arrivalDateText == null || arrivalDateText.isBlank()) {
            throw new BusinessException("REQUIRED", "Arrival date is required.", "arrivalDate");
        }
        LocalDate arrival;
        try {
            arrival = LocalDate.parse(arrivalDateText.trim());
        } catch (DateTimeParseException e) {
            throw new BusinessException("INVALID", "Arrival date is not a valid date.", "arrivalDate");
        }
        if (arrival.isBefore(LocalDate.now())) {
            throw new BusinessException("PAST_DATE", "Arrival date cannot be in the past.", "arrivalDate");
        }
        LocalTime arrivalTime = null;
        if (arrivalTimeText != null && !arrivalTimeText.isBlank()) {
            try {
                arrivalTime = LocalTime.parse(arrivalTimeText.trim());
            } catch (DateTimeParseException e) {
                throw new BusinessException("INVALID", "Arrival time is not valid (use HH:MM).", "arrivalTime");
            }
        }
        String cleanPhone = phone == null || phone.isBlank() ? null : phone.trim();
        LocalTime time = arrivalTime;

        return db.inTransaction(() -> {
            Guest guest = bookingRepo.findGuestByPassport(passport).orElseGet(() -> {
                Guest g = new Guest();
                g.setFullName(name);
                g.setPassportId(passport);
                g.setPhone(cleanPhone);
                bookingRepo.insertGuest(g);
                return g;
            });
            Booking booking = new Booking();
            booking.setBookingId(newBookingId());
            booking.setGuestId(guest.getGuestId());
            booking.setArrivalDate(arrival);
            booking.setArrivalTime(time);
            booking.setStatus(BookingStatus.PENDING);
            bookingRepo.insert(booking, staffId);
            return getBooking(booking.getBookingId());
        });
    }

    private static void requireText(String value, int maxLength, String field,
                                    String requiredMessage, String lengthMessage) {
        if (value.isEmpty()) {
            throw new BusinessException("REQUIRED", requiredMessage, field);
        }
        if (value.length() > maxLength) {
            throw new BusinessException("INVALID", lengthMessage, field);
        }
    }

    public Booking getBooking(String bookingId) {
        String id = bookingId == null ? "" : bookingId.trim().toUpperCase();
        Booking booking = bookingRepo.findById(id)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "Booking " + id + " was not found."));
        booking.setBalance(billingRepo.getBalance(id));
        return booking;
    }

    /** Random, non-sequential booking ID such as B7KQ2MXA (risk R-08). */
    private String newBookingId() {
        String id;
        do {
            StringBuilder sb = new StringBuilder("B");
            for (int i = 0; i < 7; i++) {
                sb.append(ID_CHARS.charAt(random.nextInt(ID_CHARS.length())));
            }
            id = sb.toString();
        } while (bookingRepo.existsById(id));
        return id;
    }

    // ---------- US-01 daily check-ins and check-in (UC-05, UC-06, SD-1) ----------

    /** SD-1 message 3. */
    public List<Booking> findPendingCheckIns(LocalDate date) {
        return bookingRepo.findByDateAndStatus(date, BookingStatus.PENDING);
    }

    /**
     * SD-1 message 11. Assigns a free bed and activates the booking in ONE transaction.
     * A bed is only marked occupied if it is still available; if another receptionist took it
     * a moment earlier, the next free bed is tried. So a bed is never given twice (O4, risk R-06).
     */
    public Booking checkInGuest(String bookingId) {
        return db.inTransaction(() -> {
            Booking booking = getBooking(bookingId);
            if (!booking.isPending()) {
                throw new BusinessException("NOT_PENDING", "Only pending bookings can be checked in. This booking is "
                        + booking.getStatus() + ".");
            }
            for (int attempt = 0; attempt < 100; attempt++) {
                Optional<Bed> bed = bedRepo.findAvailableBed();
                if (bed.isEmpty()) {
                    break;
                }
                if (bedRepo.markOccupied(bed.get().getBedId())) {
                    if (!bookingRepo.activate(booking.getBookingId(), bed.get().getBedId())) {
                        throw new BusinessException("NOT_PENDING", "The booking was changed by someone else.");
                    }
                    return getBooking(booking.getBookingId());
                }
            }
            throw new BusinessException("NO_BED", "No beds available");
        });
    }

    // ---------- US-06 check-out (UC-10, SD-2) ----------

    /** Guests in house with their current balance (dashboard). */
    public List<Booking> findInHouse() {
        List<Booking> bookings = bookingRepo.findInHouse();
        for (Booking b : bookings) {
            b.setBalance(billingRepo.getBalance(b.getBookingId()));
        }
        return bookings;
    }

    /** SD-2 message 3. Allowed only when the balance is zero (guard [balance == 0]). */
    public Booking checkOutGuest(String bookingId) {
        return db.inTransaction(() -> {
            Booking booking = getBooking(bookingId);
            if (!booking.isInHouse()) {
                throw new BusinessException("NOT_IN_HOUSE", "Only checked-in guests can be checked out.");
            }
            BigDecimal balance = billingRepo.getBalance(booking.getBookingId());
            if (balance.signum() > 0) {
                throw new BusinessException("BALANCE_DUE", "Check-out refused: the guest still owes "
                        + balance.setScale(2, RoundingMode.HALF_UP).toPlainString() + ". Record the payment first.");
            }
            bookingRepo.markCompleted(booking.getBookingId());
            bedRepo.markAvailable(booking.getBedId());
            return getBooking(booking.getBookingId());
        });
    }

    // ---------- US-12 cancel / no-show (UC-07) ----------

    public Booking cancelBooking(String bookingId) {
        return cancel(bookingId, false);
    }

    public Booking markNoShow(String bookingId) {
        return cancel(bookingId, true);
    }

    private Booking cancel(String bookingId, boolean noShow) {
        Booking booking = getBooking(bookingId);
        if (booking.isInHouse()) {
            throw new BusinessException("CHECKED_IN", "This guest is already checked in. Use check-out instead.");
        }
        if (!booking.isPending() || !bookingRepo.cancel(booking.getBookingId(), noShow)) {
            throw new BusinessException("NOT_PENDING", "Only pending bookings can be cancelled.");
        }
        return getBooking(booking.getBookingId());
    }

    // ---------- US-16 search ----------

    public List<Booking> search(String term) {
        if (term == null || term.isBlank()) {
            return List.of();
        }
        return bookingRepo.search(term.trim());
    }

    // ---------- US-13 change bed (UC-06) ----------

    public List<Bed> findFreeBeds() {
        return bedRepo.findFreeBeds();
    }

    /** Moves an in-house guest to another free bed. The old bed becomes available (US-13 AC1). */
    public Booking changeBed(String bookingId, String newBedIdText) {
        int newBedId;
        try {
            newBedId = Integer.parseInt(newBedIdText.trim());
        } catch (NumberFormatException e) {
            throw new BusinessException("REQUIRED", "Choose the new bed.", "bedId");
        }
        return db.inTransaction(() -> {
            Booking booking = getBooking(bookingId);
            if (!booking.isInHouse()) {
                throw new BusinessException("NOT_IN_HOUSE", "Only checked-in guests can change bed.");
            }
            if (booking.getBedId() != null && booking.getBedId() == newBedId) {
                throw new BusinessException("SAME_BED", "The guest is already in this bed.");
            }
            if (!bedRepo.markOccupied(newBedId)) {
                throw new BusinessException("BED_OCCUPIED", "That bed is not free. Choose another bed.");
            }
            bedRepo.markAvailable(booking.getBedId());
            bookingRepo.updateBed(booking.getBookingId(), newBedId);
            return getBooking(booking.getBookingId());
        });
    }
}
