package com.rbma.hostel.repository;

import com.rbma.hostel.db.Database;
import com.rbma.hostel.domain.Bed;
import com.rbma.hostel.domain.BedStatus;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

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

    /** SD-1 message 12: the first free bed in an active room (lowest floor and room first). */
    public Optional<Bed> findAvailableBed() {
        return db.queryOne(SELECT + "WHERE b.status = 'AVAILABLE' AND b.active = TRUE AND r.active = TRUE "
                + "ORDER BY r.floor_no, r.room_number, b.bed_id LIMIT 1", BedRepository::map);
    }

    /**
     * SD-1 message 14. Only succeeds if the bed is STILL available. The database locks the row,
     * so if two receptionists try the same bed at the same moment only one UPDATE changes it
     * and the other returns false (objective O4, risk R-06).
     */
    public boolean markOccupied(int bedId) {
        return db.update("UPDATE bed SET status = 'OCCUPIED' WHERE bed_id = ? AND status = 'AVAILABLE' "
                + "AND active = TRUE", bedId) == 1;
    }

    /** SD-2 message 8: frees the bed at check-out. */
    public void markAvailable(int bedId) {
        db.update("UPDATE bed SET status = 'AVAILABLE' WHERE bed_id = ?", bedId);
    }

    /** SD-4: all assignable beds (active beds in active rooms). */
    public int countBeds() {
        return db.queryInt("SELECT COUNT(*) FROM bed b JOIN room r ON r.room_id = b.room_id "
                + "WHERE b.active = TRUE AND r.active = TRUE");
    }

    /** SD-4: beds that are occupied right now. */
    public int countOccupiedBeds() {
        return db.queryInt("SELECT COUNT(*) FROM bed b JOIN room r ON r.room_id = b.room_id "
                + "WHERE b.active = TRUE AND r.active = TRUE AND b.status = 'OCCUPIED'");
    }

    public int countOccupiedInRoom(int roomId) {
        return db.queryInt("SELECT COUNT(*) FROM bed WHERE room_id = ? AND active = TRUE AND status = 'OCCUPIED'",
                roomId);
    }

    /** All beds ever created for the room, including deactivated ones (used for new bed numbers). */
    public int countAllInRoom(int roomId) {
        return db.queryInt("SELECT COUNT(*) FROM bed WHERE room_id = ?", roomId);
    }

    /** Turns deactivated beds back on (when capacity goes up). Returns how many were reactivated. */
    public int reactivateBeds(int roomId, int count) {
        List<Integer> ids = db.query("SELECT bed_id FROM bed WHERE room_id = ? AND active = FALSE ORDER BY bed_id "
                + "LIMIT ?", rs -> rs.getInt(1), roomId, count);
        for (int id : ids) {
            db.update("UPDATE bed SET active = TRUE, status = 'AVAILABLE' WHERE bed_id = ?", id);
        }
        return ids.size();
    }

    /** Deactivates free beds (when capacity goes down). Occupied beds are never touched. */
    public void deactivateFreeBeds(int roomId, int count) {
        List<Integer> ids = db.query("SELECT bed_id FROM bed WHERE room_id = ? AND active = TRUE "
                + "AND status = 'AVAILABLE' ORDER BY bed_id DESC LIMIT ?", rs -> rs.getInt(1), roomId, count);
        for (int id : ids) {
            db.update("UPDATE bed SET active = FALSE WHERE bed_id = ?", id);
        }
    }

    /** Free beds in active rooms, for the "change bed" list (US-13). */
    public List<Bed> findFreeBeds() {
        return db.query(SELECT + "WHERE b.status = 'AVAILABLE' AND b.active = TRUE AND r.active = TRUE "
                + "ORDER BY r.floor_no, r.room_number, b.bed_id", BedRepository::map);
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
