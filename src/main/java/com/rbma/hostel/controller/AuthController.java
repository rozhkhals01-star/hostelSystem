package com.rbma.hostel.controller;

import com.rbma.hostel.domain.Staff;
import com.rbma.hostel.service.AuthService;
import com.rbma.hostel.service.BusinessException;
import com.rbma.hostel.view.FormState;
import com.rbma.hostel.view.StaffView;
import com.rbma.hostel.view.HomeView;
import com.rbma.hostel.view.LoginView;
import com.rbma.hostel.web.Access;
import com.rbma.hostel.web.Request;
import com.rbma.hostel.web.Response;
import com.rbma.hostel.web.Router;
import com.rbma.hostel.web.SessionUser;
import java.util.Optional;

/** UC-01 Log in (US-07) and UC-02 Manage staff accounts (US-08). */
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    public void register(Router router) {
        router.get("/login", Access.PUBLIC, this::showLogin);
        router.post("/login", Access.PUBLIC, this::login);
        router.post("/logout", Access.PUBLIC, this::logout);
        router.get("/", Access.STAFF, req -> Response.html(HomeView.render(req)));
        router.get("/staff", Access.MANAGER, this::listStaff);
        router.post("/staff", Access.MANAGER, this::createStaff);
        router.post("/staff/{id}/deactivate", Access.MANAGER, this::deactivateStaff);
    }

    private Response showLogin(Request req) {
        if (req.user() != null) {
            return Response.redirect("/");
        }
        return Response.html(LoginView.render(req, "", null));
    }

    private Response login(Request req) {
        String username = req.param("username");
        Optional<Staff> staff = authService.login(username, req.param("password"));
        if (staff.isEmpty()) {
            return Response.html(401, LoginView.render(req, username, "Invalid username or password."));
        }
        Staff s = staff.get();
        // a new session at login prevents session fixation
        req.renewSession().setUser(new SessionUser(s.getStaffId(), s.getUsername(), s.getFullName(), s.getRole().name()));
        return Response.redirect("/");
    }

    private Response logout(Request req) {
        req.renewSession().flash("success", "You have logged out.");
        return Response.redirect("/login");
    }

    private Response listStaff(Request req) {
        return Response.html(StaffView.render(req, authService.listStaff(), FormState.empty()));
    }

    private Response createStaff(Request req) {
        FormState form = FormState.from(req, "fullName", "username", "role");
        try {
            Staff staff = authService.createStaff(req.param("fullName"), req.param("username"), req.param("role"),
                    req.param("password"));
            req.flash("success", "Account \"" + staff.getUsername() + "\" created.");
            return Response.redirect("/staff");
        } catch (BusinessException e) {
            form.withError(e.getField(), e.getMessage());
            return Response.html(400, StaffView.render(req, authService.listStaff(), form));
        }
    }

    private Response deactivateStaff(Request req) {
        try {
            authService.deactivateStaff(Integer.parseInt(req.pathParam("id")), req.user().staffId());
            req.flash("success", "Account deactivated. That person can no longer log in.");
        } catch (BusinessException e) {
            req.flash("error", e.getMessage());
        } catch (NumberFormatException e) {
            req.flash("error", "Staff account not found.");
        }
        return Response.redirect("/staff");
    }
}
