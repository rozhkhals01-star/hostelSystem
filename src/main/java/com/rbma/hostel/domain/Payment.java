package com.rbma.hostel.domain;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** A payment recorded at the desk (Figure 8). There is no online payment (US-04 is Won't). */
public class Payment {

    private int paymentId;
    private String bookingId;
    private BigDecimal amount;
    private LocalDateTime paidAt;
    private String method;

    public int getPaymentId() {
        return paymentId;
    }

    public void setPaymentId(int paymentId) {
        this.paymentId = paymentId;
    }

    public String getBookingId() {
        return bookingId;
    }

    public void setBookingId(String bookingId) {
        this.bookingId = bookingId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public LocalDateTime getPaidAt() {
        return paidAt;
    }

    public void setPaidAt(LocalDateTime paidAt) {
        this.paidAt = paidAt;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }
}
