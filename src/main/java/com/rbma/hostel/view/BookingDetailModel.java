package com.rbma.hostel.view;

import com.rbma.hostel.domain.Booking;
import com.rbma.hostel.service.BillingSummary;

/** Everything the booking detail page shows. */
public class BookingDetailModel {

    private final Booking booking;
    private BillingSummary billing;

    public BookingDetailModel(Booking booking) {
        this.booking = booking;
    }

    public Booking getBooking() {
        return booking;
    }

    public BillingSummary getBilling() {
        return billing;
    }

    public void setBilling(BillingSummary billing) {
        this.billing = billing;
    }
}
