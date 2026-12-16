package com.rbma.hostel.db;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Time;
import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

/**
 * Plain JDBC access to MySQL (architecture layer 3/4).
 * - keeps a small pool of open connections so pages load fast (NFR-01, risk R-05)
 * - runs several repository calls in ONE transaction (needed so a bed is never given twice, O4 / R-06)
 * - always uses PreparedStatement parameters, so SQL injection is not possible
 */
public class Database {

    private final String url;
    private final String user;
    private final String password;
    private final BlockingQueue<Connection> idle;
    private final ThreadLocal<Connection> txConnection = new ThreadLocal<>();

    public Database(String url, String user, String password, int poolSize) {
        this.url = url;
        this.user = user;
        this.password = password;
        this.idle = new ArrayBlockingQueue<>(Math.max(1, poolSize));
    }

    // ---------- transactions ----------

    /** Runs the work in one transaction: everything is saved, or nothing is. */
    public <T> T inTransaction(SqlWork<T> work) {
        if (txConnection.get() != null) {
            return runUnchecked(work); // already inside a transaction
        }
        Connection conn = borrow();
        try {
            conn.setAutoCommit(false);
            conn.setTransactionIsolation(Connection.TRANSACTION_READ_COMMITTED);
            txConnection.set(conn);
            T result = runUnchecked(work);
            conn.commit();
            return result;
        } catch (RuntimeException | Error e) {
            rollbackQuietly(conn);
            throw e;
        } catch (SQLException e) {
            rollbackQuietly(conn);
            throw new DataAccessException("Transaction failed", e);
        } finally {
            txConnection.remove();
            giveBack(conn);
        }
    }

    private static <T> T runUnchecked(SqlWork<T> work) {
        try {
            return work.run();
        } catch (RuntimeException e) {
            throw e;
        } catch (Exception e) {
            throw new DataAccessException(e.getMessage(), e);
        }
    }

    // ---------- queries ----------

    public <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) {
        Connection conn = current();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                List<T> rows = new ArrayList<>();
                while (rs.next()) {
                    rows.add(mapper.map(rs));
                }
                return rows;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Query failed: " + sql, e);
        } finally {
            release(conn);
        }
    }

    public <T> Optional<T> queryOne(String sql, RowMapper<T> mapper, Object... params) {
        List<T> rows = query(sql, mapper, params);
        return rows.isEmpty() ? Optional.empty() : Optional.of(rows.get(0));
    }

    public int queryInt(String sql, Object... params) {
        return queryOne(sql, rs -> rs.getInt(1), params).orElse(0);
    }

    public BigDecimal queryDecimal(String sql, Object... params) {
        BigDecimal value = queryOne(sql, rs -> rs.getBigDecimal(1), params).orElse(null);
        return value == null ? BigDecimal.ZERO : value;
    }

    /** INSERT, UPDATE or DELETE. Returns the number of changed rows. */
    public int update(String sql, Object... params) {
        Connection conn = current();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            return ps.executeUpdate();
        } catch (SQLException e) {
            throw new DataAccessException("Update failed: " + sql, e);
        } finally {
            release(conn);
        }
    }

    /** INSERT that returns the new AUTO_INCREMENT key. */
    public int insertAndGetKey(String sql, Object... params) {
        Connection conn = current();
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bind(ps, params);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (!keys.next()) {
                    throw new SQLException("No key returned");
                }
                return keys.getInt(1);
            }
        } catch (SQLException e) {
            throw new DataAccessException("Insert failed: " + sql, e);
        } finally {
            release(conn);
        }
    }

    /** Runs a script of statements separated by ";" (used for schema.sql). */
    public void executeScript(String script) {
        StringBuilder clean = new StringBuilder();
        for (String line : script.split("\n")) {
            String trimmed = line.trim();
            if (!trimmed.startsWith("--")) {
                int comment = line.indexOf(" -- ");
                clean.append(comment >= 0 ? line.substring(0, comment) : line).append('\n');
            }
        }
        for (String statement : clean.toString().split(";")) {
            if (!statement.isBlank()) {
                update(statement.trim());
            }
        }
    }

    // ---------- connection pool ----------

    private Connection current() {
        Connection tx = txConnection.get();
        return tx != null ? tx : borrow();
    }

    private void release(Connection conn) {
        if (conn != txConnection.get()) {
            giveBack(conn);
        }
    }

    private Connection borrow() {
        try {
            Connection conn = idle.poll();
            while (conn != null) {
                if (conn.isValid(2)) {
                    return conn;
                }
                closeQuietly(conn);
                conn = idle.poll();
            }
            return DriverManager.getConnection(url, user, password);
        } catch (SQLException e) {
            throw new DataAccessException("Cannot connect to the database. Is MySQL running and is the "
                    + "password in local.properties correct?", e);
        }
    }

    private void giveBack(Connection conn) {
        try {
            if (conn.isClosed()) {
                return;
            }
            if (!conn.getAutoCommit()) {
                conn.setAutoCommit(true);
            }
        } catch (SQLException e) {
            closeQuietly(conn);
            return;
        }
        if (!idle.offer(conn)) {
            closeQuietly(conn);
        }
    }

    /** Closes all idle connections (used when the app or a test stops). */
    public void close() {
        Connection conn;
        while ((conn = idle.poll()) != null) {
            closeQuietly(conn);
        }
    }

    private static void bind(PreparedStatement ps, Object... params) throws SQLException {
        for (int i = 0; i < params.length; i++) {
            Object p = params[i];
            if (p instanceof LocalDate d) {
                ps.setDate(i + 1, java.sql.Date.valueOf(d));
            } else if (p instanceof LocalDateTime dt) {
                ps.setTimestamp(i + 1, Timestamp.valueOf(dt));
            } else if (p instanceof LocalTime t) {
                ps.setTime(i + 1, Time.valueOf(t));
            } else if (p instanceof Enum<?> e) {
                ps.setString(i + 1, e.name());
            } else {
                ps.setObject(i + 1, p);
            }
        }
    }

    private static void rollbackQuietly(Connection conn) {
        try {
            conn.rollback();
        } catch (SQLException ignored) {
            // nothing else we can do
        }
    }

    private static void closeQuietly(Connection conn) {
        try {
            conn.close();
        } catch (SQLException ignored) {
            // nothing else we can do
        }
    }

    // ---------- helpers for mapping rows ----------

    public static LocalDate getDate(ResultSet rs, String column) throws SQLException {
        java.sql.Date d = rs.getDate(column);
        return d == null ? null : d.toLocalDate();
    }

    public static LocalDateTime getDateTime(ResultSet rs, String column) throws SQLException {
        Timestamp t = rs.getTimestamp(column);
        return t == null ? null : t.toLocalDateTime();
    }

    public static LocalTime getTime(ResultSet rs, String column) throws SQLException {
        Time t = rs.getTime(column);
        return t == null ? null : t.toLocalTime();
    }

    public static Integer getInteger(ResultSet rs, String column) throws SQLException {
        int value = rs.getInt(column);
        return rs.wasNull() ? null : value;
    }
}
