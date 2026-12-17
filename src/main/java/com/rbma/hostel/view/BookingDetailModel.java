package com.rbma.hostel.view;

import com.rbma.hostel.domain.Bed;
import com.rbma.hostel.domain.Booking;
import com.rbma.hostel.service.BillingSummary;
import java.util.List;

/** Everything the booking detail page shows. */
public class BookingDetailModel {

    private final Booking booking;
    private BillingSummary billing;
    private List<Bed> freeBeds = List.of();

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

    public List<Bed> getFreeBeds() {
        return freeBeds;
    }

    public void setFreeBeds(List<Bed> freeBeds) {
        this.freeBeds = freeBeds;
    }
}
