package com.rbma.hostel.view;

import static com.rbma.hostel.web.Html.esc;

import com.rbma.hostel.domain.Bed;
import com.rbma.hostel.domain.Room;
import com.rbma.hostel.web.Request;
import java.util.List;

/** Pages for rooms (US-02, US-09) and bed availability (US-10). */
public final class RoomView {

    private RoomView() {
    }

    public static String list(Request req, List<Room> rooms) {
        StringBuilder rows = new StringBuilder();
        for (Room room : rooms) {
            rows.append("<tr><td><strong>").append(esc(room.getRoomNumber())).append("</strong></td>")
                .append("<td>").append(room.getFloor()).append("</td>")
                .append("<td>").append(room.getCapacity()).append("</td>")
                .append("<td>").append(room.countFreeBeds()).append("</td>")
                .append("<td>").append(room.countOccupiedBeds()).append("</td>")
                .append("<td>").append(room.isActive() ? "<span class=\"badge AVAILABLE\">Active</span>"
                        : "<span class=\"badge CANCELLED\">Deactivated</span>").append("</td>")
                .append("<td>");
            rows.append("</td></tr>");
        }
        if (rooms.isEmpty()) {
            rows.append("<tr><td colspan=\"7\" class=\"muted\">No rooms yet. Add the first room.</td></tr>");
        }
        String body = """
            <h1>Rooms</h1>
            <p><a class="button primary" href="/rooms/new">+ New room</a></p>
            <table>
              <thead><tr><th>Room</th><th>Floor</th><th>Capacity</th><th>Free beds</th><th>Occupied</th>
              <th>Status</th><th></th></tr></thead>
              <tbody>%s</tbody>
            </table>
            """.formatted(rows);
        return Layout.page(req, "Rooms", body);
    }

    /** US-02: the "New Room" form. */
    public static String form(Request req, FormState form) {
        String body = """
            <section class="card narrow">
              <h1>New room</h1>
              %s
              <form method="post" action="/rooms/new">
                <label>Room number <input name="roomNumber" value="%s"%s></label>
                <label>Floor number <input name="floor" type="number" value="%s"%s></label>
                <label>Capacity (number of beds) <input name="capacity" type="number" min="1" max="50" value="%s"%s></label>
                <div class="actions"><button class="primary">Save room</button>
                <a class="button" href="/rooms">Cancel</a></div>
              </form>
            </section>
            """.formatted(Layout.errorBox(form.getError()),
                form.value("roomNumber"), form.cls("roomNumber"),
                form.value("floor"), form.cls("floor"),
                form.value("capacity"), form.cls("capacity"));
        return Layout.page(req, "New room", body);
    }

    /** US-10: every active room with its free and occupied beds. */
    public static String availability(Request req, List<Room> rooms) {
        StringBuilder cards = new StringBuilder();
        long free = 0;
        long total = 0;
        for (Room room : rooms) {
            free += room.countFreeBeds();
            total += room.getBeds().size();
            cards.append("<div class=\"card\"><h2>Room ").append(esc(room.getRoomNumber()))
                 .append(" <span class=\"muted\">&middot; floor ").append(room.getFloor()).append(" &middot; ")
                 .append(room.countFreeBeds()).append(" of ").append(room.getBeds().size())
                 .append(" free</span></h2><div class=\"beds\">");
            for (Bed bed : room.getBeds()) {
                cards.append("<span class=\"bed ").append(bed.getStatus()).append("\">").append(esc(bed.getBedNumber()))
                     .append(" &middot; ").append(bed.isAvailable() ? "free" : "occupied").append("</span>");
            }
            cards.append("</div></div>");
        }
        if (rooms.isEmpty()) {
            cards.append("<p class=\"muted\">No active rooms. A manager must add rooms first.</p>");
        }
        String body = "<h1>Bed availability</h1><p class=\"muted\">" + free + " of " + total
                + " beds are free. Reload the page to see the latest check-ins and check-outs.</p>" + cards;
        return Layout.page(req, "Beds", body);
    }
}
