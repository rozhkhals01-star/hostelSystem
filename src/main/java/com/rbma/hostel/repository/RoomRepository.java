package com.rbma.hostel.repository;

import com.rbma.hostel.db.Database;
import com.rbma.hostel.domain.Room;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** Reads and writes the room table (US-02, US-09). */
public class RoomRepository {

    private final Database db;

    public RoomRepository(Database db) {
        this.db = db;
    }

    public int insert(Room room) {
        int id = db.insertAndGetKey("INSERT INTO room (room_number, floor_no, capacity, active) VALUES (?, ?, ?, ?)",
                room.getRoomNumber(), room.getFloor(), room.getCapacity(), room.isActive());
        room.setRoomId(id);
        return id;
    }

    public boolean existsByNumber(String roomNumber) {
        return db.queryInt("SELECT COUNT(*) FROM room WHERE room_number = ?", roomNumber) > 0;
    }

    /** All rooms, active first. */
    public List<Room> findAll() {
        return db.query("SELECT * FROM room ORDER BY active DESC, floor_no, room_number", RoomRepository::map);
    }

    /** Only active rooms (deactivated rooms are not assignable, US-10 AC3). */
    public List<Room> findActive() {
        return db.query("SELECT * FROM room WHERE active = TRUE ORDER BY floor_no, room_number", RoomRepository::map);
    }

    private static Room map(ResultSet rs) throws SQLException {
        Room room = new Room();
        room.setRoomId(rs.getInt("room_id"));
        room.setRoomNumber(rs.getString("room_number"));
        room.setFloor(rs.getInt("floor_no"));
        room.setCapacity(rs.getInt("capacity"));
        room.setActive(rs.getBoolean("active"));
        return room;
    }
}
