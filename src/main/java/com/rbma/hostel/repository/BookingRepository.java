package com.rbma.hostel.repository;

import com.rbma.hostel.db.Database;
import com.rbma.hostel.domain.Booking;
import com.rbma.hostel.domain.BookingStatus;
import com.rbma.hostel.domain.Guest;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Reads and writes the booking and guest tables (Figure 9, BookingRepository). */
public class BookingRepository {

    private static final String SELECT = "SELECT b.*, g.full_name, g.passport_id, g.phone, bd.bed_number, r.room_number "
            + "FROM booking b JOIN guest g ON g.guest_id = b.guest_id "
            + "LEFT JOIN bed bd ON bd.bed_id = b.bed_id LEFT JOIN room r ON r.room_id = bd.room_id ";

    private static final String EXPIRED = "(status = 'COMPLETED' AND check_out_date < ?) "
            + "OR (status = 'CANCELLED' AND cancelled_at < ?)";

    private final Database db;

    public BookingRepository(Database db) {
        this.db = db;
    }

    // ---------- guests (US-11 AC4: a guest with the same passport/ID is reused) ----------

    public Optional<Guest> findGuestByPassport(String passportId) {
        return db.queryOne("SELECT * FROM guest WHERE passport_id = ?", rs -> {
            Guest g = new Guest();
            g.setGuestId(rs.getInt("guest_id"));
            g.setFullName(rs.getString("full_name"));
            g.setPassportId(rs.getString("passport_id"));
            g.setPhone(rs.getString("phone"));
            return g;
        }, passportId);
    }

    public int insertGuest(Guest guest) {
        int id = db.insertAndGetKey("INSERT INTO guest (full_name, passport_id, phone) VALUES (?, ?, ?)",
                guest.getFullName(), guest.getPassportId(), guest.getPhone());
        guest.setGuestId(id);
        return id;
    }

    // ---------- bookings ----------

    public boolean existsById(String bookingId) {
        return db.queryInt("SELECT COUNT(*) FROM booking WHERE booking_id = ?", bookingId) > 0;
    }

    public void insert(Booking booking, Integer createdBy) {
        db.update("INSERT INTO booking (booking_id, guest_id, created_by, arrival_date, arrival_time, status, created_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                booking.getBookingId(), booking.getGuestId(), createdBy, booking.getArrivalDate(),
                booking.getArrivalTime(), booking.getStatus(), LocalDateTime.now());
    }

    /** SD-3 message 4 / findById(bookingId) in Figure 9. */
    public Optional<Booking> findById(String bookingId) {
        return db.queryOne(SELECT + "WHERE b.booking_id = ?", BookingRepository::map, bookingId);
    }

    /** SD-1 message 4: bookings of one date with one status, sorted by arrival time (US-01 AC1). */
    public List<Booking> findByDateAndStatus(LocalDate date, BookingStatus status) {
        return db.query(SELECT + "WHERE b.arrival_date = ? AND b.status = ? "
                + "ORDER BY b.arrival_time IS NULL, b.arrival_time, b.created_at", BookingRepository::map, date, status);
    }

    /** SD-1 message 15: PENDING -> CHECKED_IN with the assigned bed. */
    public boolean activate(String bookingId, int bedId) {
        return db.update("UPDATE booking SET status = 'CHECKED_IN', bed_id = ?, check_in_date = ? "
                + "WHERE booking_id = ? AND status = 'PENDING'", bedId, LocalDateTime.now(), bookingId) == 1;
    }

    /** Guests in the InHouse superstate (CHECKED_IN or PAYMENT_DUE). */
    public List<Booking> findInHouse() {
        return db.query(SELECT + "WHERE b.status IN ('CHECKED_IN', 'PAYMENT_DUE') ORDER BY r.room_number, bd.bed_number",
                BookingRepository::map);
    }

    /** SD-2 message 6: the booking becomes COMPLETED and the check-out date is stored (US-06 AC3). */
    public boolean markCompleted(String bookingId) {
        return db.update("UPDATE booking SET status = 'COMPLETED', check_out_date = ? "
                + "WHERE booking_id = ? AND status IN ('CHECKED_IN', 'PAYMENT_DUE')", LocalDateTime.now(), bookingId) == 1;
    }

    /** CHECKED_IN <-> PAYMENT_DUE when the balance changes (Figure 7). */
    public void updateStatus(String bookingId, BookingStatus status) {
        db.update("UPDATE booking SET status = ? WHERE booking_id = ?", status, bookingId);
    }

    /** US-12: PENDING -> CANCELLED, storing the cancellation date. */
    public boolean cancel(String bookingId, boolean noShow) {
        return db.update("UPDATE booking SET status = 'CANCELLED', cancelled_at = ?, no_show = ? "
                + "WHERE booking_id = ? AND status = 'PENDING'", LocalDateTime.now(), noShow, bookingId) == 1;
    }

    /** US-16: exact booking ID or part of the guest's name. */
    public List<Booking> search(String term) {
        String like = "%" + term.toLowerCase().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return db.query(SELECT + "WHERE b.booking_id = ? OR LOWER(g.full_name) LIKE ? "
                + "ORDER BY b.arrival_date DESC, b.created_at DESC LIMIT 100", BookingRepository::map,
                term.toUpperCase(), like);
    }

    // ---------- US-17 / NFR-05: data retention ----------

    /** Bookings completed or cancelled before the cutoff (their data must be deleted). */
    public int countExpired(LocalDateTime cutoff) {
        return db.queryInt("SELECT COUNT(*) FROM booking WHERE " + EXPIRED, cutoff, cutoff);
    }

    /** Deletes expired bookings. Their charges and payments are deleted with them (ON DELETE CASCADE). */
    public int deleteExpired(LocalDateTime cutoff) {
        db.update("DELETE FROM charge WHERE booking_id IN (SELECT booking_id FROM booking WHERE " + EXPIRED + ")",
                cutoff, cutoff);
        db.update("DELETE FROM payment WHERE booking_id IN (SELECT booking_id FROM booking WHERE " + EXPIRED + ")",
                cutoff, cutoff);
        return db.update("DELETE FROM booking WHERE " + EXPIRED, cutoff, cutoff);
    }

    /** Guests that no longer have any booking (their tracking data is deleted too). */
    public int countGuestsWithoutBookings() {
        return db.queryInt("SELECT COUNT(*) FROM guest WHERE guest_id NOT IN (SELECT guest_id FROM booking)");
    }

    public int deleteGuestsWithoutBookings() {
        return db.update("DELETE FROM guest WHERE guest_id NOT IN (SELECT guest_id FROM booking)");
    }

    /** Counts what the retention job will delete, for a dry run. */
    public int countExpiredGuests(LocalDateTime cutoff) {
        return db.queryInt("SELECT COUNT(*) FROM guest g WHERE EXISTS (SELECT 1 FROM booking WHERE guest_id = g.guest_id) "
                + "AND NOT EXISTS (SELECT 1 FROM booking WHERE guest_id = g.guest_id AND NOT (" + EXPIRED + "))",
                cutoff, cutoff);
    }

    /** US-13: moves the booking to another bed. */
    public void updateBed(String bookingId, int bedId) {
        db.update("UPDATE booking SET bed_id = ? WHERE booking_id = ?", bedId, bookingId);
    }

    private static Booking map(ResultSet rs) throws SQLException {
        Booking b = new Booking();
        b.setBookingId(rs.getString("booking_id"));
        b.setStatus(BookingStatus.valueOf(rs.getString("status")));
        b.setArrivalDate(Database.getDate(rs, "arrival_date"));
        b.setArrivalTime(Database.getTime(rs, "arrival_time"));
        b.setCheckInDate(Database.getDateTime(rs, "check_in_date"));
        b.setCheckOutDate(Database.getDateTime(rs, "check_out_date"));
        b.setCancelledAt(Database.getDateTime(rs, "cancelled_at"));
        b.setNoShow(rs.getBoolean("no_show"));
        b.setCreatedAt(Database.getDateTime(rs, "created_at"));
        b.setGuestId(rs.getInt("guest_id"));
        b.setGuestName(rs.getString("full_name"));
        b.setPassportId(rs.getString("passport_id"));
        b.setPhone(rs.getString("phone"));
        b.setBedId(Database.getInteger(rs, "bed_id"));
        b.setBedNumber(rs.getString("bed_number"));
        b.setRoomNumber(rs.getString("room_number"));
        return b;
    }
}
