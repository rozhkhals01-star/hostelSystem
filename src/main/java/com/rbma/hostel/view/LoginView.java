package com.rbma.hostel.view;

import static com.rbma.hostel.web.Html.esc;

import com.rbma.hostel.web.Request;

/** UC-01 Log in. */
public final class LoginView {

    private LoginView() {
    }

    public static String render(Request req, String username, String error) {
        String body = """
            <section class="card narrow">
              <h1>Staff login</h1>
              %s
              <form method="post" action="/login">
                <label>Username <input name="username" value="%s" autofocus required></label>
                <label>Password <input type="password" name="password" required></label>
                <button class="primary">Log in</button>
              </form>
              <p class="muted">Guests: check your charges on the <a href="/guest">guest portal</a>.</p>
            </section>
            """.formatted(Layout.errorBox(error), esc(username));
        return Layout.page(req, "Log in", body);
    }
}
