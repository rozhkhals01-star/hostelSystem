package com.rbma.hostel.repository;

import com.rbma.hostel.db.Database;
import java.math.BigDecimal;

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
}
