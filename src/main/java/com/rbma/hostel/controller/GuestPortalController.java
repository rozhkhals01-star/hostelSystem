package com.rbma.hostel.controller;

import com.rbma.hostel.security.GuestLookupLimiter;
import com.rbma.hostel.service.BillingService;
import com.rbma.hostel.service.BillingSummary;
import com.rbma.hostel.service.BusinessException;
import com.rbma.hostel.view.GuestPortalView;
import com.rbma.hostel.web.Access;
import com.rbma.hostel.web.Request;
import com.rbma.hostel.web.Response;
import com.rbma.hostel.web.Router;

/** GuestPortalController (Figure 9, SD-3): no login, read-only (UC-11, US-03). */
public class GuestPortalController {

    private final BillingService billingService;
    private final GuestLookupLimiter limiter;

    public GuestPortalController(BillingService billingService, GuestLookupLimiter limiter) {
        this.billingService = billingService;
        this.limiter = limiter;
    }

    public void register(Router router) {
        router.get("/guest", Access.PUBLIC, req -> Response.html(GuestPortalView.render(req, "", null, null)));
        router.post("/guest", Access.PUBLIC, this::viewCharges);
    }

    /** SD-3 messages 1-13. */
    private Response viewCharges(Request req) {
        String bookingId = req.param("bookingId");
        if (limiter.isBlocked(req.remoteAddress())) {
            return Response.html(429, GuestPortalView.render(req, bookingId, null,
                    "Too many wrong booking IDs. Please try again later or ask at reception."));
        }
        try {
            BillingSummary summary = billingService.getCharges(bookingId);
            return Response.html(GuestPortalView.render(req, summary.bookingId(), summary, null));
        } catch (BusinessException e) {
            limiter.recordFailure(req.remoteAddress());
            return Response.html(404, GuestPortalView.render(req, bookingId, null, "ID not found"));
        }
    }
}
