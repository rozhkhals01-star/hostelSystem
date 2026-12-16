package com.rbma.hostel.view;

import static com.rbma.hostel.web.Html.esc;

import com.rbma.hostel.domain.Booking;
import com.rbma.hostel.web.Html;
import com.rbma.hostel.web.Request;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.List;

/** DashboardView (Figure 9): the receptionist's daily check-in list (US-01) and guests in house (US-06). */
public final class DashboardView {

    private DashboardView() {
    }

    public static String render(Request req, LocalDate date, List<Booking> pending, List<Booking> inHouse) {
        String back = esc("/dashboard?date=" + URLEncoder.encode(date.toString(), StandardCharsets.UTF_8));
        StringBuilder html = new StringBuilder();
        html.append("<h1>Dashboard</h1>")
            .append("<form class=\"inline-fields card\" method=\"get\" action=\"/dashboard\">")
            .append("<label>Date <input type=\"date\" name=\"date\" value=\"").append(date).append("\"></label>")
            .append("<button>Show</button> <a class=\"button primary\" href=\"/bookings/new\">+ New booking</a></form>");

        html.append("<h2>Pending check-ins for ").append(Html.date(date)).append(" (").append(pending.size())
            .append(")</h2><table><thead><tr><th>Arrival</th><th>Booking</th><th>Guest</th><th>Passport / ID</th>")
            .append("<th></th></tr></thead><tbody>");
        for (Booking b : pending) {
            String id = esc(b.getBookingId());
            html.append("<tr><td>").append(Html.time(b.getArrivalTime())).append("</td><td><a href=\"/bookings/")
                .append(id).append("\">").append(id).append("</a></td><td>").append(esc(b.getGuestName()))
                .append("</td><td>").append(esc(b.getPassportId())).append("</td><td>")
                .append("<form class=\"inline\" method=\"post\" action=\"/bookings/").append(id).append("/check-in\">")
                .append("<input type=\"hidden\" name=\"back\" value=\"").append(back).append("\">")
                .append("<button class=\"primary small\">Check in</button></form></td></tr>");
        }
        if (pending.isEmpty()) {
            html.append("<tr><td colspan=\"5\" class=\"muted\">No pending check-ins for this date.</td></tr>");
        }
        html.append("</tbody></table>");

        html.append("<h2>Guests in house (").append(inHouse.size()).append(")</h2><table><thead><tr><th>Bed</th>")
            .append("<th>Booking</th><th>Guest</th><th>Checked in</th><th class=\"num\">Balance</th><th></th>")
            .append("</tr></thead><tbody>");
        for (Booking b : inHouse) {
            String id = esc(b.getBookingId());
            html.append("<tr><td>").append(esc(b.getBedNumber())).append("</td><td><a href=\"/bookings/").append(id)
                .append("\">").append(id).append("</a></td><td>").append(esc(b.getGuestName())).append("</td><td>")
                .append(Html.dateTime(b.getCheckInDate())).append("</td><td class=\"num\">")
                .append(Html.money(b.getBalance())).append("</td><td>")
                .append("<form class=\"inline\" method=\"post\" action=\"/bookings/").append(id).append("/check-out\">")
                .append("<input type=\"hidden\" name=\"back\" value=\"").append(back).append("\">")
                .append("<button class=\"small\">Check out</button></form></td></tr>");
        }
        if (inHouse.isEmpty()) {
            html.append("<tr><td colspan=\"6\" class=\"muted\">No guests are checked in.</td></tr>");
        }
        html.append("</tbody></table>");
        return Layout.page(req, "Dashboard", html.toString());
    }
}
