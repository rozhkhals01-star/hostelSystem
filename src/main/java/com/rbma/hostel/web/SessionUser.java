package com.rbma.hostel.web;

/** The staff member who is logged in, stored in the session. */
public record SessionUser(int staffId, String username, String fullName, String role) {

    public boolean isManager() {
        return "MANAGER".equals(role);
    }
}
