package com.rbma.hostel.view;

import static com.rbma.hostel.web.Html.esc;

import com.rbma.hostel.web.Request;
import com.rbma.hostel.web.SessionUser;
import java.util.ArrayList;
import java.util.List;

/** The common page frame: header, menu for the user's role, flash message and footer. */
public final class Layout {

    /** One menu entry. managerOnly entries are hidden from receptionists. */
    public record MenuItem(String label, String href, String description, boolean managerOnly) {
    }

    private Layout() {
    }

    /** The menu, in the order it is shown. Each feature adds its own entry. */
    public static List<MenuItem> menu(SessionUser user) {
        List<MenuItem> all = new ArrayList<>();
        all.add(new MenuItem("Dashboard", "/dashboard", "Today's check-ins and guests in house", false));
        all.add(new MenuItem("New booking", "/bookings/new", "Register a walk-in or phone booking", false));
        all.add(new MenuItem("Search", "/bookings/search", "Find a booking by ID or guest name", false));
        all.add(new MenuItem("Beds", "/beds", "Free and occupied beds in each room", false));
        all.add(new MenuItem("Rooms", "/rooms", "Add and manage rooms", true));
        all.add(new MenuItem("Occupancy", "/report", "Real-time daily occupancy report", true));
        all.add(new MenuItem("Staff", "/staff", "Create and deactivate staff accounts", true));
        List<MenuItem> visible = new ArrayList<>();
        for (MenuItem item : all) {
            if (user != null && (!item.managerOnly() || user.isManager())) {
                visible.add(item);
            }
        }
        return visible;
    }

    public static String page(Request req, String title, String content) {
        SessionUser user = req.user();
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html lang=\"en\"><head><meta charset=\"utf-8\">")
            .append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">")
            .append("<title>").append(esc(title)).append(" | Hostel Management System</title>")
            .append("<link rel=\"stylesheet\" href=\"/style.css\"></head><body>");

        html.append("<header class=\"topbar\"><a class=\"brand\" href=\"/\">&#x1F6CF; RBMA Hostel</a><nav>");
        for (MenuItem item : menu(user)) {
            String active = req.path().startsWith(item.href()) ? " class=\"active\"" : "";
            html.append("<a href=\"").append(item.href()).append("\"").append(active).append(">")
                .append(esc(item.label())).append("</a>");
        }
        html.append("</nav><div class=\"user\">");
        if (user != null) {
            html.append("<span>").append(esc(user.fullName())).append(" &middot; ")
                .append(user.isManager() ? "Manager" : "Receptionist").append("</span>")
                .append("<form method=\"post\" action=\"/logout\"><button class=\"link\">Log out</button></form>");
        }
        html.append("</div></header><main>");

        if (req.sessionId() != null) {
            String[] flash = req.session().takeFlash();
            if (flash != null) {
                html.append("<div class=\"alert ").append(esc(flash[0])).append("\">")
                    .append(esc(flash[1])).append("</div>");
            }
        }
        html.append(content);
        html.append("</main><footer>CSE301 Team RBMA &middot; Hostel Management System</footer></body></html>");
        return html.toString();
    }

    /** An error box shown at the top of a form. */
    public static String errorBox(String message) {
        return message == null || message.isEmpty() ? "" : "<div class=\"alert error\">" + esc(message) + "</div>";
    }
}
