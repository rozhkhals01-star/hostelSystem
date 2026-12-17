package com.rbma.hostel.view;

import static com.rbma.hostel.web.Html.esc;

import com.rbma.hostel.domain.Bed;
import com.rbma.hostel.domain.Booking;
import com.rbma.hostel.domain.Charge;
import com.rbma.hostel.domain.Payment;
import com.rbma.hostel.service.BillingSummary;
import com.rbma.hostel.web.Html;
import com.rbma.hostel.web.Request;
import java.util.List;

/** Booking pages: new booking (US-11), booking details and actions, search (US-16). */
public final class BookingView {

    private BookingView() {
    }

    /** US-11: register a booking. */
    public static String form(Request req, FormState form) {
        String body = """
            <section class="card narrow">
              <h1>New booking</h1>
              %s
              <form method="post" action="/bookings/new">
                <label>Guest full name <input name="fullName" value="%s"%s></label>
                <label>Passport / ID number <input name="passportId" value="%s"%s></label>
                <label>Phone (optional) <input name="phone" value="%s"%s></label>
                <label>Arrival date <input type="date" name="arrivalDate" value="%s"%s></label>
                <label>Expected arrival time (optional) <input type="time" name="arrivalTime" value="%s"%s></label>
                <div class="actions"><button class="primary">Save booking</button></div>
              </form>
              <p class="muted">If a guest with the same passport / ID number exists, that guest record is reused.</p>
            </section>
            """.formatted(Layout.errorBox(form.getError()),
                form.value("fullName"), form.cls("fullName"),
                form.value("passportId"), form.cls("passportId"),
                form.value("phone"), form.cls("phone"),
                form.value("arrivalDate"), form.cls("arrivalDate"),
                form.value("arrivalTime"), form.cls("arrivalTime"));
        return Layout.page(req, "New booking", body);
    }

    /** One booking with the actions that are allowed in its current state (Figure 7). */
    public static String detail(Request req, BookingDetailModel model) {
        Booking b = model.getBooking();
        String id = esc(b.getBookingId());
        StringBuilder html = new StringBuilder();
        html.append("<h1>Booking ").append(id).append(" <span class=\"badge ").append(b.getStatus()).append("\">")
            .append(b.getStatus()).append("</span></h1>");

        html.append("<div class=\"row\"><section class=\"card\"><h2>Details</h2><dl class=\"details\">")
            .append(row("Guest", esc(b.getGuestName())))
            .append(row("Passport / ID", esc(b.getPassportId())))
            .append(row("Phone", esc(b.getPhone() == null ? "-" : b.getPhone())))
            .append(row("Arrival", Html.date(b.getArrivalDate())
                    + (b.getArrivalTime() == null ? "" : " at " + Html.time(b.getArrivalTime()))))
            .append(row("Bed", b.getBedNumber() == null ? "-" : esc(b.getBedNumber()) + " (room "
                    + esc(b.getRoomNumber()) + ")"))
            .append(row("Checked in", Html.dateTime(b.getCheckInDate())))
            .append(row("Checked out", Html.dateTime(b.getCheckOutDate())));
        if (b.getCancelledAt() != null) {
            html.append(row(b.isNoShow() ? "No-show" : "Cancelled", Html.dateTime(b.getCancelledAt())));
        }
        html.append(row("Balance due", Html.money(b.getBalance())));
        html.append("</dl><div class=\"actions\">");
        if (b.isPending()) {
            html.append(post("/bookings/" + id + "/check-in", "Check in", "primary", null));
        }
        if (b.isPending()) {
            html.append(post("/bookings/" + id + "/cancel", "Cancel booking", "danger", "Cancel this booking?"));
            html.append(post("/bookings/" + id + "/no-show", "Mark no-show", "danger", "Mark this guest as a no-show?"));
        }
        if (b.isInHouse()) {
            html.append(post("/bookings/" + id + "/check-out", "Check out", "primary", "Check out this guest?"));
        }
        html.append("</div></section>");
        if (b.isInHouse()) {
            html.append("<section class=\"card\"><h2>Change bed</h2>");
            if (model.getFreeBeds().isEmpty()) {
                html.append("<p class=\"muted\">There are no free beds to move to.</p>");
            } else {
                html.append("<form method=\"post\" action=\"/bookings/").append(id).append("/change-bed\">")
                    .append("<label>New bed <select name=\"bedId\">");
                for (Bed bed : model.getFreeBeds()) {
                    html.append("<option value=\"").append(bed.getBedId()).append("\">").append(esc(bed.getBedNumber()))
                        .append(" (room ").append(esc(bed.getRoomNumber())).append(")</option>");
                }
                html.append("</select></label><button>Move guest</button></form>");
            }
            html.append("</section>");
        }
        html.append("</div>");
        html.append(billing(id, b, model.getBilling()));
        return Layout.page(req, "Booking " + b.getBookingId(), html.toString());
    }

    /** US-14 and US-15: charges, payments and the forms to add them. */
    private static String billing(String id, Booking b, BillingSummary billing) {
        StringBuilder html = new StringBuilder("<div class=\"row\"><section class=\"card\"><h2>Charges</h2><table>");
        html.append("<thead><tr><th>Date</th><th>Description</th><th class=\"num\">Amount</th></tr></thead><tbody>");
        for (Charge c : billing.charges()) {
            html.append("<tr><td>").append(Html.dateTime(c.getAddedAt())).append("</td><td>").append(esc(c.getDescription()))
                .append("</td><td class=\"num\">").append(Html.money(c.getAmount())).append("</td></tr>");
        }
        if (billing.charges().isEmpty()) {
            html.append("<tr><td colspan=\"3\" class=\"muted\">No charges yet.</td></tr>");
        }
        html.append("</tbody><tfoot><tr><td colspan=\"2\">Total charges</td><td class=\"num\">")
            .append(Html.money(billing.totalCharges())).append("</td></tr></tfoot></table>");
        if (b.isInHouse()) {
            html.append("<h2>Add charge</h2><form class=\"inline-fields\" method=\"post\" action=\"/bookings/")
                .append(id).append("/charges\"><label>Description <input name=\"description\" required></label>")
                .append("<label>Amount <input name=\"amount\" type=\"number\" step=\"0.01\" min=\"0.01\" required></label>")
                .append("<button class=\"primary\">Add charge</button></form>");
        }
        html.append("</section><section class=\"card\"><h2>Payments</h2><table>")
            .append("<thead><tr><th>Date</th><th>Method</th><th class=\"num\">Amount</th></tr></thead><tbody>");
        for (Payment p : billing.payments()) {
            html.append("<tr><td>").append(Html.dateTime(p.getPaidAt())).append("</td><td>").append(esc(p.getMethod()))
                .append("</td><td class=\"num\">").append(Html.money(p.getAmount())).append("</td></tr>");
        }
        if (billing.payments().isEmpty()) {
            html.append("<tr><td colspan=\"3\" class=\"muted\">No payments yet.</td></tr>");
        }
        html.append("</tbody><tfoot><tr><td colspan=\"2\">Balance due</td><td class=\"num\">")
            .append(Html.money(billing.balance())).append("</td></tr></tfoot></table>");
        if (b.isInHouse() && billing.balance().signum() > 0) {
            html.append("<h2>Record payment</h2><form class=\"inline-fields\" method=\"post\" action=\"/bookings/")
                .append(id).append("/payments\"><label>Amount <input name=\"amount\" type=\"number\" step=\"0.01\" ")
                .append("min=\"0.01\" value=\"").append(Html.money(billing.balance())).append("\" required></label>")
                .append("<label>Method <select name=\"method\"><option value=\"CASH\">Cash</option>")
                .append("<option value=\"CARD\">Card (desk terminal)</option><option value=\"OTHER\">Other</option>")
                .append("</select></label><button class=\"primary\">Record payment</button></form>");
        }
        html.append("</section></div>");
        return html.toString();
    }

    /** US-16: search by booking ID or part of the guest's name. */
    public static String search(Request req, String term, List<Booking> results) {
        StringBuilder html = new StringBuilder("<h1>Search bookings</h1>")
            .append("<form class=\"inline-fields card\" method=\"get\" action=\"/bookings/search\">")
            .append("<label>Booking ID or guest name <input name=\"q\" value=\"").append(esc(term))
            .append("\" autofocus></label><button class=\"primary\">Search</button></form>");
        if (!term.isEmpty()) {
            if (results.isEmpty()) {
                html.append("<div class=\"alert info\">No bookings found</div>");
            } else {
                html.append(table(results));
            }
        }
        return Layout.page(req, "Search", html.toString());
    }

    /** A list of bookings with a link to each one. */
    public static String table(List<Booking> bookings) {
        StringBuilder html = new StringBuilder("<table><thead><tr><th>Booking</th><th>Guest</th><th>Arrival</th>")
            .append("<th>Bed</th><th>Status</th></tr></thead><tbody>");
        for (Booking b : bookings) {
            html.append("<tr><td><a href=\"/bookings/").append(esc(b.getBookingId())).append("\">")
                .append(esc(b.getBookingId())).append("</a></td><td>").append(esc(b.getGuestName())).append("</td><td>")
                .append(Html.date(b.getArrivalDate())).append("</td><td>")
                .append(b.getBedNumber() == null ? "-" : esc(b.getBedNumber())).append("</td><td><span class=\"badge ")
                .append(b.getStatus()).append("\">").append(b.getStatus()).append("</span></td></tr>");
        }
        return html.append("</tbody></table>").toString();
    }

    private static String row(String label, String valueHtml) {
        return "<dt>" + label + "</dt><dd>" + valueHtml + "</dd>";
    }

    /** A button that sends a POST (optionally asking for confirmation first). */
    static String post(String action, String label, String style, String confirm) {
        String onSubmit = confirm == null ? "" : " onsubmit=\"return confirm('" + esc(confirm) + "')\"";
        return "<form class=\"inline\" method=\"post\" action=\"" + action + "\"" + onSubmit + "><button class=\""
                + style + "\">" + esc(label) + "</button></form>";
    }
}
