package com.rbma.hostel.domain;

import java.util.ArrayList;
import java.util.List;

/** A room that contains one or more beds (composition, Figure 8). */
public class Room {

    private int roomId;
    private String roomNumber;
    private int floor;
    private int capacity;
    private boolean active = true;
    private final List<Bed> beds = new ArrayList<>();

    /** Creates the next bed of this room (bed numbers are roomNumber-1, roomNumber-2, ...). */
    public Bed addBed() {
        Bed bed = new Bed();
        bed.setRoomId(roomId);
        bed.setRoomNumber(roomNumber);
        bed.setBedNumber(roomNumber + "-" + (beds.size() + 1));
        beds.add(bed);
        return bed;
    }

    public long countFreeBeds() {
        return beds.stream().filter(Bed::isAvailable).count();
    }

    public long countOccupiedBeds() {
        return beds.size() - countFreeBeds();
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

    public int getFloor() {
        return floor;
    }

    public void setFloor(int floor) {
        this.floor = floor;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public List<Bed> getBeds() {
        return beds;
    }
}
