package com.rbma.hostel.domain;

/** A hostel manager (Figure 8). */
public class Manager extends Staff {

    private int accessLevel = 1;

    @Override
    public Role getRole() {
        return Role.MANAGER;
    }

    public int getAccessLevel() {
        return accessLevel;
    }

    public void setAccessLevel(int accessLevel) {
        this.accessLevel = accessLevel;
    }
}
