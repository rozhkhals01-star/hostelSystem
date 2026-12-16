package com.rbma.hostel.domain;

/**
 * States of the Booking state machine (Figure 7).
 * CHECKED_IN and PAYMENT_DUE are the two substates of the InHouse superstate.
 * "Purged" is not stored: the record is deleted (US-17).
 */
public enum BookingStatus {
    PENDING,
    CHECKED_IN,
    PAYMENT_DUE,
    COMPLETED,
    CANCELLED;

    /** True for the InHouse superstate. */
    public boolean isInHouse() {
        return this == CHECKED_IN || this == PAYMENT_DUE;
    }
}
