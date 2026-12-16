package com.rbma.hostel.service;

import com.rbma.hostel.domain.Charge;
import com.rbma.hostel.domain.Payment;
import java.math.BigDecimal;
import java.util.List;

/** Charges, payments and totals of one booking. */
public record BillingSummary(String bookingId, String guestName, List<Charge> charges, List<Payment> payments) {

    public BigDecimal totalCharges() {
        return charges.stream().map(Charge::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal totalPayments() {
        return payments.stream().map(Payment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal balance() {
        return totalCharges().subtract(totalPayments());
    }
}
