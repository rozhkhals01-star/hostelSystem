package com.rbma.hostel.view;

import com.rbma.hostel.domain.Booking;

/** Everything the booking detail page shows. */
public class BookingDetailModel {

    private final Booking booking;

    public BookingDetailModel(Booking booking) {
        this.booking = booking;
    }

    public Booking getBooking() {
        return booking;
    }
}
