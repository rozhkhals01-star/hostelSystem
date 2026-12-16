package com.rbma.hostel.view;

import static com.rbma.hostel.web.Html.esc;

import com.rbma.hostel.web.Request;
import com.rbma.hostel.web.SessionUser;

/** The start page after login: one tile per menu entry the user may use. */
public final class HomeView {

    private HomeView() {
    }

    public static String render(Request req) {
        SessionUser user = req.user();
        StringBuilder tiles = new StringBuilder();
        for (Layout.MenuItem item : Layout.menu(user)) {
            tiles.append("<a class=\"tile\" href=\"").append(item.href()).append("\"><strong>")
                 .append(esc(item.label())).append("</strong><span>").append(esc(item.description()))
                 .append("</span></a>");
        }
        String body = "<h1>Welcome, " + esc(user.fullName()) + "</h1>"
                + "<p class=\"muted\">You are logged in as " + (user.isManager() ? "a manager" : "a receptionist")
                + ".</p><div class=\"tiles\">" + tiles + "</div>";
        return Layout.page(req, "Home", body);
    }
}
