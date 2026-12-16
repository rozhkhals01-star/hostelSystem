package com.rbma.hostel.domain;

/** A receptionist (Figure 8). */
public class Receptionist extends Staff {

    private String shift;

    @Override
    public Role getRole() {
        return Role.RECEPTIONIST;
    }

    public String getShift() {
        return shift;
    }

    public void setShift(String shift) {
        this.shift = shift;
    }
}
