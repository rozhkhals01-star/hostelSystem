package com.rbma.hostel.db;

import java.sql.ResultSet;
import java.sql.SQLException;

/** Turns one row of a query result into an object. */
@FunctionalInterface
public interface RowMapper<T> {
    T map(ResultSet rs) throws SQLException;
}
