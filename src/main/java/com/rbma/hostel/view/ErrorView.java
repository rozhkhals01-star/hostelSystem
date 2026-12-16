package com.rbma.hostel.view;

import static com.rbma.hostel.web.Html.esc;

import com.rbma.hostel.web.Request;

/** Error pages such as 403 (US-07 AC3) and 404. */
public final class ErrorView {

    private ErrorView() {
    }

    public static String render(Request req, int status, String message) {
        String title = switch (status) {
            case 403 -> "Access denied";
            case 404 -> "Not found";
            default -> "Error";
        };
        String body = "<section class=\"card narrow\"><h1>" + status + " &ndash; " + title + "</h1><p>"
                + esc(message) + "</p><p><a href=\"/\">Back to the start page</a></p></section>";
        return Layout.page(req, title, body);
    }
}
