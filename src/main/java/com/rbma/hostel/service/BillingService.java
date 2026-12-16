package com.rbma.hostel.service;

import com.rbma.hostel.db.Database;
import com.rbma.hostel.domain.Booking;
import com.rbma.hostel.domain.BookingStatus;
import com.rbma.hostel.repository.BillingRepository;
import com.rbma.hostel.repository.BookingRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Set;

/**
 * Manual billing: charges and payments recorded by staff (UC-08, UC-09; US-14, US-15)
 * and the read-only charge view for guests (UC-11, US-03, SD-3).
 */
public class BillingService {

    private static final BigDecimal MAX_AMOUNT = new BigDecimal("1000000");
    private static final Set<String> METHODS = Set.of("CASH", "CARD", "OTHER");

    private final Database db;
    private final BookingRepository bookingRepo;
    private final BillingRepository billingRepo;

    public BillingService(Database db, BookingRepository bookingRepo, BillingRepository billingRepo) {
        this.db = db;
        this.bookingRepo = bookingRepo;
        this.billingRepo = billingRepo;
    }

    /** All billing data of a booking, for staff. */
    public BillingSummary getBillingSummary(String bookingId) {
        Booking booking = findBooking(bookingId);
        return new BillingSummary(booking.getBookingId(), booking.getGuestName(),
                billingRepo.findChargesByBooking(booking.getBookingId()),
                billingRepo.findPaymentsByBooking(booking.getBookingId()));
    }

    /** US-14: adds a charge to a checked-in booking. CHECKED_IN -> PAYMENT_DUE (Figure 7). */
    public void addCharge(String bookingId, String description, String amountText, Integer staffId) {
        String text = description == null ? "" : description.trim();
        if (text.isEmpty()) {
            throw new BusinessException("REQUIRED", "Charge description is required.", "description");
        }
        if (text.length() > 200) {
            throw new BusinessException("INVALID", "Description is too long (max 200 characters).", "description");
        }
        BigDecimal amount = parseAmount(amountText);
        db.inTransaction(() -> {
            Booking booking = findBooking(bookingId);
            if (!booking.isInHouse()) {
                throw new BusinessException("NOT_IN_HOUSE",
                        "Charges can only be added to checked-in bookings. This booking is " + booking.getStatus() + ".");
            }
            billingRepo.insertCharge(booking.getBookingId(), text, amount, staffId);
            updateStatusFromBalance(booking.getBookingId());
            return null;
        });
    }

    /** US-15: records a payment that is not larger than the balance. PAYMENT_DUE -> CHECKED_IN at zero. */
    public void recordPayment(String bookingId, String amountText, String method) {
        BigDecimal amount = parseAmount(amountText);
        String payMethod = method == null || method.isBlank() ? "CASH" : method.trim().toUpperCase();
        if (!METHODS.contains(payMethod)) {
            throw new BusinessException("INVALID", "Choose cash, card or other.", "method");
        }
        db.inTransaction(() -> {
            Booking booking = findBooking(bookingId);
            if (!booking.isInHouse()) {
                throw new BusinessException("NOT_IN_HOUSE", "Payments can only be recorded for checked-in bookings.");
            }
            BigDecimal balance = billingRepo.getBalance(booking.getBookingId());
            if (balance.signum() <= 0) {
                throw new BusinessException("NO_BALANCE", "This booking has no balance to pay.", "amount");
            }
            if (amount.compareTo(balance) > 0) {
                throw new BusinessException("TOO_MUCH", "The payment (" + money(amount)
                        + ") is larger than the balance (" + money(balance) + ").", "amount");
            }
            billingRepo.insertPayment(booking.getBookingId(), amount, payMethod);
            updateStatusFromBalance(booking.getBookingId());
            return null;
        });
    }

    /**
     * SD-3 message 3 (getCharges in Figure 9): read-only charges for the guest portal.
     * Throws ID_NOT_FOUND for an unknown booking ID (US-03 AC2).
     */
    public BillingSummary getCharges(String bookingId) {
        String id = bookingId == null ? "" : bookingId.trim().toUpperCase();
        Booking booking = bookingRepo.findById(id)
                .orElseThrow(() -> new BusinessException("ID_NOT_FOUND", "ID not found"));
        return new BillingSummary(booking.getBookingId(), booking.getGuestName(),
                billingRepo.findChargesByBooking(id), billingRepo.findPaymentsByBooking(id));
    }

    private void updateStatusFromBalance(String bookingId) {
        BigDecimal balance = billingRepo.getBalance(bookingId);
        bookingRepo.updateStatus(bookingId, balance.signum() > 0 ? BookingStatus.PAYMENT_DUE : BookingStatus.CHECKED_IN);
    }

    private Booking findBooking(String bookingId) {
        String id = bookingId == null ? "" : bookingId.trim().toUpperCase();
        return bookingRepo.findById(id)
                .orElseThrow(() -> new BusinessException("NOT_FOUND", "Booking " + id + " was not found."));
    }

    private static BigDecimal parseAmount(String text) {
        if (text == null || text.isBlank()) {
            throw new BusinessException("REQUIRED", "Amount is required.", "amount");
        }
        BigDecimal amount;
        try {
            amount = new BigDecimal(text.trim());
        } catch (NumberFormatException e) {
            throw new BusinessException("INVALID", "Amount must be a number, for example 25.50.", "amount");
        }
        if (amount.signum() <= 0) {
            throw new BusinessException("INVALID", "Amount must be greater than zero.", "amount");
        }
        if (amount.scale() > 2) {
            throw new BusinessException("INVALID", "Amount can have at most 2 decimal places.", "amount");
        }
        if (amount.compareTo(MAX_AMOUNT) >= 0) {
            throw new BusinessException("INVALID", "Amount is too large.", "amount");
        }
        return amount;
    }

    private static String money(BigDecimal amount) {
        return amount.setScale(2, RoundingMode.HALF_UP).toPlainString();
    }
}
