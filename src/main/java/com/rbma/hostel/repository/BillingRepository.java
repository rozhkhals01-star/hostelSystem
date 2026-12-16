package com.rbma.hostel.repository;

import com.rbma.hostel.db.Database;
import com.rbma.hostel.domain.Charge;
import com.rbma.hostel.domain.Payment;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Reads and writes the charge and payment tables (Figure 9, BillingRepository). */
public class BillingRepository {

    private final Database db;

    public BillingRepository(Database db) {
        this.db = db;
    }

    /** SD-2 message 4: balance = all charges - all payments. */
    public BigDecimal getBalance(String bookingId) {
        return db.queryDecimal("SELECT (SELECT COALESCE(SUM(amount), 0) FROM charge WHERE booking_id = ?) "
                + "- (SELECT COALESCE(SUM(amount), 0) FROM payment WHERE booking_id = ?)", bookingId, bookingId);
    }

    /** SD-3 message 6: the charges of one booking, oldest first. */
    public List<Charge> findChargesByBooking(String bookingId) {
        return db.query("SELECT * FROM charge WHERE booking_id = ? ORDER BY added_at, charge_id", rs -> {
            Charge c = new Charge();
            c.setChargeId(rs.getInt("charge_id"));
            c.setBookingId(rs.getString("booking_id"));
            c.setDescription(rs.getString("description"));
            c.setAmount(rs.getBigDecimal("amount"));
            c.setAddedAt(Database.getDateTime(rs, "added_at"));
            return c;
        }, bookingId);
    }

    public List<Payment> findPaymentsByBooking(String bookingId) {
        return db.query("SELECT * FROM payment WHERE booking_id = ? ORDER BY paid_at, payment_id", rs -> {
            Payment p = new Payment();
            p.setPaymentId(rs.getInt("payment_id"));
            p.setBookingId(rs.getString("booking_id"));
            p.setAmount(rs.getBigDecimal("amount"));
            p.setPaidAt(Database.getDateTime(rs, "paid_at"));
            p.setMethod(rs.getString("pay_method"));
            return p;
        }, bookingId);
    }

    public void insertCharge(String bookingId, String description, BigDecimal amount, Integer staffId) {
        db.update("INSERT INTO charge (booking_id, description, amount, added_at, added_by) VALUES (?, ?, ?, ?, ?)",
                bookingId, description, amount, LocalDateTime.now(), staffId);
    }

    public void insertPayment(String bookingId, BigDecimal amount, String method) {
        db.update("INSERT INTO payment (booking_id, amount, paid_at, pay_method) VALUES (?, ?, ?, ?)",
                bookingId, amount, LocalDateTime.now(), method);
    }
}
