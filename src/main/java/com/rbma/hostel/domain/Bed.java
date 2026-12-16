package com.rbma.hostel.domain;

/** A bed in a room (Figure 8). */
public class Bed {

    private int bedId;
    private int roomId;
    private String roomNumber;
    private String bedNumber;
    private BedStatus status = BedStatus.AVAILABLE;
    private boolean active = true;

    public boolean isAvailable() {
        return status == BedStatus.AVAILABLE;
    }

    public void markOccupied() {
        status = BedStatus.OCCUPIED;
    }

    public void markAvailable() {
        status = BedStatus.AVAILABLE;
    }

    public int getBedId() {
        return bedId;
    }

    public void setBedId(int bedId) {
        this.bedId = bedId;
    }

    public int getRoomId() {
        return roomId;
    }

    public void setRoomId(int roomId) {
        this.roomId = roomId;
    }

    public String getRoomNumber() {
        return roomNumber;
    }

    public void setRoomNumber(String roomNumber) {
        this.roomNumber = roomNumber;
    }

    public String getBedNumber() {
        return bedNumber;
    }

    public void setBedNumber(String bedNumber) {
        this.bedNumber = bedNumber;
    }

    public BedStatus getStatus() {
        return status;
    }

    public void setStatus(BedStatus status) {
        this.status = status;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
