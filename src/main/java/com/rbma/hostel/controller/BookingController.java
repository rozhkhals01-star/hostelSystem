package com.rbma.hostel.controller;

import com.rbma.hostel.domain.Booking;
import com.rbma.hostel.service.BookingService;
import com.rbma.hostel.service.BusinessException;
import com.rbma.hostel.view.BookingDetailModel;
import com.rbma.hostel.view.BookingView;
import com.rbma.hostel.view.ErrorView;
import com.rbma.hostel.view.FormState;
import com.rbma.hostel.web.Access;
import com.rbma.hostel.web.Request;
import com.rbma.hostel.web.Response;
import com.rbma.hostel.web.Router;
import java.time.LocalDate;

/** BookingController (Figure 9): bookings, check-in, check-out, billing actions, cancel, search, change bed. */
public class BookingController {

    private final BookingService bookingService;

    public BookingController(BookingService bookingService) {
        this.bookingService = bookingService;
    }

    public void register(Router router) {
        router.get("/bookings/new", Access.STAFF, this::newBookingForm);
        router.post("/bookings/new", Access.STAFF, this::createBooking);
        router.get("/bookings/{id}", Access.STAFF, this::showBooking);
    }

    // ---------- US-11 ----------

    private Response newBookingForm(Request req) {
        return Response.html(BookingView.form(req, FormState.empty().set("arrivalDate", LocalDate.now().toString())));
    }

    private Response createBooking(Request req) {
        try {
            Booking booking = bookingService.createBooking(req.param("fullName"), req.param("passportId"),
                    req.param("phone"), req.param("arrivalDate"), req.param("arrivalTime"), req.user().staffId());
            req.flash("success", "Booking " + booking.getBookingId() + " created for " + booking.getGuestName()
                    + ". Give this booking ID to the guest.");
            return Response.redirect("/bookings/" + booking.getBookingId());
        } catch (BusinessException e) {
            FormState form = FormState.from(req, "fullName", "passportId", "phone", "arrivalDate", "arrivalTime")
                    .withError(e.getField(), e.getMessage());
            return Response.html(400, BookingView.form(req, form));
        }
    }

    private Response showBooking(Request req) {
        Booking booking;
        try {
            booking = bookingService.getBooking(id(req));
        } catch (BusinessException e) {
            return Response.html(404, ErrorView.render(req, 404, e.getMessage()));
        }
        BookingDetailModel model = new BookingDetailModel(booking);
        return Response.html(BookingView.detail(req, model));
    }

    /** The booking ID from the URL, cleaned so it is safe to use in a redirect. */
    private static String id(Request req) {
        return req.pathParam("id").toUpperCase().replaceAll("[^A-Z0-9]", "");
    }
}
