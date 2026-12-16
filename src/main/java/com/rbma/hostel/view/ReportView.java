package com.rbma.hostel.view;

import static com.rbma.hostel.web.Html.esc;

import com.rbma.hostel.domain.OccupancyReport;
import com.rbma.hostel.web.Html;
import com.rbma.hostel.web.Request;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** ReportView (Figure 9): the occupancy report (US-05). */
public final class ReportView {

    private ReportView() {
    }

    public static String render(Request req, OccupancyReport report, String error) {
        StringBuilder html = new StringBuilder("<h1>Daily occupancy report</h1>");
        if (report == null) {
            html.append("<div class=\"alert info\">").append(esc(error))
                .append(". Add rooms first on the <a href=\"/rooms\">Rooms</a> page.</div>");
            return Layout.page(req, "Occupancy", html.toString());
        }
        String percent = String.format(Locale.ROOT, "%.1f", report.getOccupancyPercent());
        html.append("<p class=\"muted\">").append(Html.date(report.getReportDate())).append(", figures as of ")
            .append(LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")))
            .append(". <a href=\"/report\">Reload</a> to include the latest check-ins and check-outs.</p>")
            .append("<div class=\"stats\">")
            .append(stat(String.valueOf(report.getTotalBeds()), "Total beds"))
            .append(stat(String.valueOf(report.getOccupiedBeds()), "Occupied beds"))
            .append(stat(String.valueOf(report.getFreeBeds()), "Free beds"))
            .append(stat(percent + "%", "Occupancy"))
            .append("</div><div class=\"bar\"><div style=\"width:").append(percent).append("%\"></div></div>");
        return Layout.page(req, "Occupancy", html.toString());
    }

    private static String stat(String value, String label) {
        return "<div class=\"stat\"><div class=\"value\">" + esc(value) + "</div><div class=\"label\">" + esc(label)
                + "</div></div>";
    }
}
