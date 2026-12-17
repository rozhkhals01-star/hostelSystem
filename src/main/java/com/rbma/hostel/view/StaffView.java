package com.rbma.hostel.view;

import static com.rbma.hostel.web.Html.esc;

import com.rbma.hostel.domain.Staff;
import com.rbma.hostel.web.Request;
import java.util.List;

/** UC-02 Manage staff accounts (US-08). Managers only. */
public final class StaffView {

    private StaffView() {
    }

    public static String render(Request req, List<Staff> staff, FormState form) {
        StringBuilder rows = new StringBuilder();
        for (Staff s : staff) {
            rows.append("<tr><td>").append(esc(s.getFullName())).append("</td><td>").append(esc(s.getUsername()))
                .append("</td><td>").append(s.getRole()).append("</td><td>")
                .append(s.isActive() ? "<span class=\"badge AVAILABLE\">Active</span>"
                        : "<span class=\"badge CANCELLED\">Deactivated</span>")
                .append("</td><td>");
            if (s.isActive() && s.getStaffId() != req.user().staffId()) {
                rows.append(BookingView.post("/staff/" + s.getStaffId() + "/deactivate", "Deactivate", "small danger",
                        "Deactivate " + s.getUsername() + "?"));
            }
            rows.append("</td></tr>");
        }
        String roleOptions = option("RECEPTIONIST", "Receptionist", form.raw("role"))
                + option("MANAGER", "Manager", form.raw("role"));
        String body = """
            <h1>Staff accounts</h1>
            <div class="row">
              <section class="card">
                <table><thead><tr><th>Name</th><th>Username</th><th>Role</th><th>Status</th><th></th></tr></thead>
                <tbody>%s</tbody></table>
              </section>
              <section class="card">
                <h2>New account</h2>
                %s
                <form method="post" action="/staff">
                  <label>Full name <input name="fullName" value="%s"%s required></label>
                  <label>Username <input name="username" value="%s"%s required></label>
                  <label>Role <select name="role"%s>%s</select></label>
                  <label>Temporary password (min. 8 characters)
                    <input type="password" name="password"%s required minlength="8"></label>
                  <button class="primary">Create account</button>
                </form>
              </section>
            </div>
            """.formatted(rows, Layout.errorBox(form.getError()),
                form.value("fullName"), form.cls("fullName"), form.value("username"), form.cls("username"),
                form.cls("role"), roleOptions, form.cls("password"));
        return Layout.page(req, "Staff", body);
    }

    private static String option(String value, String label, String selected) {
        return "<option value=\"" + value + "\"" + (value.equals(selected) ? " selected" : "") + ">" + label + "</option>";
    }
}
