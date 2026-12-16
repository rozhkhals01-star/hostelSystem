package com.rbma.hostel.repository;

import com.rbma.hostel.db.Database;
import com.rbma.hostel.domain.Bed;
import com.rbma.hostel.domain.BedStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** Reads and writes the bed table (Figure 9, BedRepository). */
public class BedRepository {

    private static final String SELECT = "SELECT b.*, r.room_number FROM bed b JOIN room r ON r.room_id = b.room_id ";

    private final Database db;

    public BedRepository(Database db) {
        this.db = db;
    }

    public int insert(Bed bed) {
        int id = db.insertAndGetKey("INSERT INTO bed (room_id, bed_number, status, active) VALUES (?, ?, ?, ?)",
                bed.getRoomId(), bed.getBedNumber(), bed.getStatus(), bed.isActive());
        bed.setBedId(id);
        return id;
    }

    /** Active beds of one room. */
    public List<Bed> findByRoom(int roomId) {
        return db.query(SELECT + "WHERE b.room_id = ? AND b.active = TRUE ORDER BY b.bed_id", BedRepository::map,
                roomId);
    }

    private static Bed map(ResultSet rs) throws SQLException {
        Bed bed = new Bed();
        bed.setBedId(rs.getInt("bed_id"));
        bed.setRoomId(rs.getInt("room_id"));
        bed.setRoomNumber(rs.getString("room_number"));
        bed.setBedNumber(rs.getString("bed_number"));
        bed.setStatus(BedStatus.valueOf(rs.getString("status")));
        bed.setActive(rs.getBoolean("active"));
        return bed;
    }
}
