package com.rbma.hostel.web;

/** Who may open a route (US-07, NFR-07). */
public enum Access {
    /** Anyone, no login (login page, guest portal, CSS). */
    PUBLIC,
    /** Any logged-in staff member (receptionist or manager). */
    STAFF,
    /** Logged-in managers only. */
    MANAGER
}
