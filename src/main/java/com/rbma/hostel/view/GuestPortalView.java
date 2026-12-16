package com.rbma.hostel.view;

import static com.rbma.hostel.web.Html.esc;

import com.rbma.hostel.domain.Charge;
import com.rbma.hostel.service.BillingSummary;
import com.rbma.hostel.web.Html;
import com.rbma.hostel.web.Request;

/** GuestPortalView (Figure 9): guests enter their booking ID and see their charges (US-03). Read-only. */
public final class GuestPortalView {

    private GuestPortalView() {
    }

    public static String render(Request req, String bookingId, BillingSummary summary, String error) {
        StringBuilder html = new StringBuilder();
        html.append("<section class=\"card narrow\"><h1>My room charges</h1>")
            .append("<p class=\"muted\">Enter the booking ID you received at reception.</p>")
            .append(Layout.errorBox(error))
            .append("<form method=\"post\" action=\"/guest\"><label>Booking ID <input name=\"bookingId\" value=\"")
            .append(esc(bookingId)).append("\" placeholder=\"e.g. B7KQ2MXA\" autocomplete=\"off\" required></label>")
            .append("<button class=\"primary\">Show my charges</button></form></section>");
        if (summary != null) {
            html.append("<section class=\"card\"><h2>Charges for booking ").append(esc(summary.bookingId()))
                .append("</h2><table><thead><tr><th>Date</th><th>Description</th><th class=\"num\">Amount</th></tr>")
                .append("</thead><tbody>");
            for (Charge c : summary.charges()) {
                html.append("<tr><td>").append(Html.dateTime(c.getAddedAt())).append("</td><td>")
                    .append(esc(c.getDescription())).append("</td><td class=\"num\">").append(Html.money(c.getAmount()))
                    .append("</td></tr>");
            }
            if (summary.charges().isEmpty()) {
                html.append("<tr><td colspan=\"3\" class=\"muted\">No charges yet.</td></tr>");
            }
            html.append("</tbody><tfoot><tr><td colspan=\"2\">Total</td><td class=\"num\">")
                .append(Html.money(summary.totalCharges())).append("</td></tr><tr><td colspan=\"2\">Paid</td>")
                .append("<td class=\"num\">").append(Html.money(summary.totalPayments()))
                .append("</td></tr><tr><td colspan=\"2\">Still to pay</td><td class=\"num\">")
                .append(Html.money(summary.balance())).append("</td></tr></tfoot></table>")
                .append("<p class=\"muted\">Please pay at the reception desk.</p></section>");
        }
        return Layout.page(req, "My charges", html.toString());
    }
}
