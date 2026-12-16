package com.rbma.hostel.service;

import com.rbma.hostel.db.Database;
import com.rbma.hostel.domain.Bed;
import com.rbma.hostel.domain.Room;
import com.rbma.hostel.repository.BedRepository;
import com.rbma.hostel.repository.RoomRepository;
import java.util.List;

/** UC-03 Manage rooms and beds (US-02, US-09) and bed availability (US-10). */
public class RoomService {

    private final Database db;
    private final RoomRepository roomRepo;
    private final BedRepository bedRepo;

    public RoomService(Database db, RoomRepository roomRepo, BedRepository bedRepo) {
        this.db = db;
        this.roomRepo = roomRepo;
        this.bedRepo = bedRepo;
    }

    /** US-02: saving a room with capacity N creates N available beds (AC3). */
    public Room addRoom(String roomNumberText, String floorText, String capacityText) {
        String roomNumber = roomNumberText == null ? "" : roomNumberText.trim();
        if (roomNumber.isEmpty()) {
            throw new BusinessException("REQUIRED", "Room number is required.", "roomNumber");
        }
        if (roomNumber.length() > 20) {
            throw new BusinessException("INVALID", "Room number is too long (max 20 characters).", "roomNumber");
        }
        int floor = parseNumber(floorText, "floor", "Floor number", -5, 200);
        int capacity = parseNumber(capacityText, "capacity", "Capacity", 1, 50);
        if (roomRepo.existsByNumber(roomNumber)) {
            throw new BusinessException("DUPLICATE", "Room " + roomNumber + " already exists.", "roomNumber");
        }
        return db.inTransaction(() -> {
            Room room = new Room();
            room.setRoomNumber(roomNumber);
            room.setFloor(floor);
            room.setCapacity(capacity);
            roomRepo.insert(room);
            for (int i = 0; i < capacity; i++) {
                bedRepo.insert(room.addBed());
            }
            return room;
        });
    }

    /** All rooms with their active beds (manager list). */
    public List<Room> listRooms() {
        return withBeds(roomRepo.findAll());
    }

    /** US-10: active rooms with free and occupied beds. */
    public List<Room> getAvailability() {
        return withBeds(roomRepo.findActive());
    }

    private List<Room> withBeds(List<Room> rooms) {
        for (Room room : rooms) {
            room.getBeds().addAll(bedRepo.findByRoom(room.getRoomId()));
        }
        return rooms;
    }

    private static int parseNumber(String text, String field, String label, int min, int max) {
        if (text == null || text.isBlank()) {
            throw new BusinessException("REQUIRED", label + " is required.", field);
        }
        try {
            int value = Integer.parseInt(text.trim());
            if (value < min || value > max) {
                throw new BusinessException("INVALID", label + " must be between " + min + " and " + max + ".", field);
            }
            return value;
        } catch (NumberFormatException e) {
            throw new BusinessException("INVALID", label + " must be a whole number.", field);
        }
    }
}
