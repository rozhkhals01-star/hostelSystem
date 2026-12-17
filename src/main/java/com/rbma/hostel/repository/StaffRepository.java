package com.rbma.hostel.repository;

import com.rbma.hostel.db.Database;
import com.rbma.hostel.domain.Manager;
import com.rbma.hostel.domain.Receptionist;
import com.rbma.hostel.domain.Role;
import com.rbma.hostel.domain.Staff;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

/** Reads and writes the staff table. No business rules here (architecture layer 3). */
public class StaffRepository {

    private final Database db;

    public StaffRepository(Database db) {
        this.db = db;
    }

    public Optional<Staff> findByUsername(String username) {
        return db.queryOne("SELECT * FROM staff WHERE username = ?", StaffRepository::map, username);
    }

    public int count() {
        return db.queryInt("SELECT COUNT(*) FROM staff");
    }

    public int insert(Staff staff) {
        String shift = staff instanceof Receptionist r ? r.getShift() : null;
        Integer accessLevel = staff instanceof Manager m ? m.getAccessLevel() : null;
        int id = db.insertAndGetKey(
                "INSERT INTO staff (full_name, username, password_hash, staff_role, active, shift_name, access_level) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                staff.getFullName(), staff.getUsername(), staff.getPasswordHash(), staff.getRole(),
                staff.isActive(), shift, accessLevel);
        staff.setStaffId(id);
        return id;
    }

    public List<Staff> findAll() {
        return db.query("SELECT * FROM staff ORDER BY active DESC, full_name", StaffRepository::map);
    }

    public boolean existsByUsername(String username) {
        return db.queryInt("SELECT COUNT(*) FROM staff WHERE username = ?", username) > 0;
    }

    public Optional<Staff> findById(int staffId) {
        return db.queryOne("SELECT * FROM staff WHERE staff_id = ?", StaffRepository::map, staffId);
    }

    public boolean setActive(int staffId, boolean active) {
        return db.update("UPDATE staff SET active = ? WHERE staff_id = ?", active, staffId) == 1;
    }

    private static Staff map(ResultSet rs) throws SQLException {
        Staff staff;
        if (Role.valueOf(rs.getString("staff_role")) == Role.MANAGER) {
            Manager m = new Manager();
            Integer level = Database.getInteger(rs, "access_level");
            m.setAccessLevel(level == null ? 1 : level);
            staff = m;
        } else {
            Receptionist r = new Receptionist();
            r.setShift(rs.getString("shift_name"));
            staff = r;
        }
        staff.setStaffId(rs.getInt("staff_id"));
        staff.setFullName(rs.getString("full_name"));
        staff.setUsername(rs.getString("username"));
        staff.setPasswordHash(rs.getString("password_hash"));
        staff.setActive(rs.getBoolean("active"));
        return staff;
    }
}
