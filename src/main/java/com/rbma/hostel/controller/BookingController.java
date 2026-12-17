package com.rbma.hostel.controller;

import com.rbma.hostel.domain.Booking;
import com.rbma.hostel.service.BillingService;
import com.rbma.hostel.service.BookingService;
import com.rbma.hostel.service.BusinessException;
import com.rbma.hostel.view.BookingDetailModel;
import com.rbma.hostel.view.BookingView;
import com.rbma.hostel.view.DashboardView;
import com.rbma.hostel.view.ErrorView;
import com.rbma.hostel.view.FormState;
import com.rbma.hostel.web.Access;
import com.rbma.hostel.web.Request;
import com.rbma.hostel.web.Response;
import com.rbma.hostel.web.Router;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;

/** BookingController (Figure 9): bookings, check-in, check-out, billing actions, cancel, search, change bed. */
public class BookingController {

    private final BookingService bookingService;
    private final BillingService billingService;

    public BookingController(BookingService bookingService, BillingService billingService) {
        this.bookingService = bookingService;
        this.billingService = billingService;
    }

    public void register(Router router) {
        router.get("/bookings/new", Access.STAFF, this::newBookingForm);
        router.post("/bookings/new", Access.STAFF, this::createBooking);
        router.get("/bookings/{id}", Access.STAFF, this::showBooking);
        router.get("/dashboard", Access.STAFF, this::getPendingCheckIns);
        router.post("/bookings/{id}/check-in", Access.STAFF, this::checkIn);
        router.post("/bookings/{id}/check-out", Access.STAFF, this::checkOut);
        router.post("/bookings/{id}/charges", Access.STAFF, this::addCharge);
        router.post("/bookings/{id}/payments", Access.STAFF, this::recordPayment);
        router.post("/bookings/{id}/cancel", Access.STAFF, this::cancel);
        router.post("/bookings/{id}/no-show", Access.STAFF, this::noShow);
        router.get("/bookings/search", Access.STAFF, this::search);
        router.post("/bookings/{id}/change-bed", Access.STAFF, this::changeBed);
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
        model.setBilling(billingService.getBillingSummary(booking.getBookingId()));
        if (booking.isInHouse()) {
            model.setFreeBeds(bookingService.findFreeBeds());
        }
        return Response.html(BookingView.detail(req, model));
    }

    // ---------- US-01 (SD-1) ----------

    /** SD-1 messages 2-8: the pending check-ins of the selected date (today by default). */
    private Response getPendingCheckIns(Request req) {
        LocalDate date;
        try {
            date = req.param("date").isEmpty() ? LocalDate.now() : LocalDate.parse(req.param("date"));
        } catch (DateTimeParseException e) {
            date = LocalDate.now();
        }
        return Response.html(DashboardView.render(req, date, bookingService.findPendingCheckIns(date),
                bookingService.findInHouse()));
    }

    /** SD-1 messages 9-21. */
    private Response checkIn(Request req) {
        try {
            Booking b = bookingService.checkInGuest(id(req));
            req.flash("success", "Checked in " + b.getGuestName() + ": bed " + b.getBedNumber() + " (room "
                    + b.getRoomNumber() + ").");
        } catch (BusinessException e) {
            req.flash("error", e.getMessage());
        }
        return Response.redirect(back(req, "/bookings/" + id(req)));
    }

    // ---------- US-06 (SD-2) ----------

    private Response checkOut(Request req) {
        try {
            Booking b = bookingService.checkOutGuest(id(req));
            req.flash("success", b.getGuestName() + " checked out. Bed " + b.getBedNumber() + " is available again.");
        } catch (BusinessException e) {
            req.flash("error", e.getMessage());
        }
        return Response.redirect(back(req, "/bookings/" + id(req)));
    }

    // ---------- US-14, US-15 ----------

    private Response addCharge(Request req) {
        try {
            billingService.addCharge(id(req), req.param("description"), req.param("amount"), req.user().staffId());
            req.flash("success", "Charge added.");
        } catch (BusinessException e) {
            req.flash("error", e.getMessage());
        }
        return Response.redirect("/bookings/" + id(req));
    }

    private Response recordPayment(Request req) {
        try {
            billingService.recordPayment(id(req), req.param("amount"), req.param("method"));
            req.flash("success", "Payment recorded.");
        } catch (BusinessException e) {
            req.flash("error", e.getMessage());
        }
        return Response.redirect("/bookings/" + id(req));
    }

    // ---------- US-12 ----------

    private Response cancel(Request req) {
        try {
            bookingService.cancelBooking(id(req));
            req.flash("success", "Booking cancelled. It is no longer in the check-in list.");
        } catch (BusinessException e) {
            req.flash("error", e.getMessage());
        }
        return Response.redirect("/bookings/" + id(req));
    }

    private Response noShow(Request req) {
        try {
            bookingService.markNoShow(id(req));
            req.flash("success", "Marked as no-show. The booking is cancelled.");
        } catch (BusinessException e) {
            req.flash("error", e.getMessage());
        }
        return Response.redirect("/bookings/" + id(req));
    }

    // ---------- US-16 ----------

    private Response search(Request req) {
        String term = req.param("q");
        return Response.html(BookingView.search(req, term, bookingService.search(term)));
    }

    // ---------- US-13 ----------

    private Response changeBed(Request req) {
        try {
            Booking b = bookingService.changeBed(id(req), req.param("bedId"));
            req.flash("success", b.getGuestName() + " moved to bed " + b.getBedNumber() + " (room "
                    + b.getRoomNumber() + ").");
        } catch (BusinessException e) {
            req.flash("error", e.getMessage());
        }
        return Response.redirect("/bookings/" + id(req));
    }

    /** The booking ID from the URL, cleaned so it is safe to use in a redirect. */
    private static String id(Request req) {
        return req.pathParam("id").toUpperCase().replaceAll("[^A-Z0-9]", "");
    }

    /** Where to go after an action: the page the user came from, if it is a page of this site. */
    private static String back(Request req, String fallback) {
        String back = req.param("back");
        return back.startsWith("/") && !back.startsWith("//") && !back.contains("\r") && !back.contains("\n")
                ? back : fallback;
    }
}
