package com.rbma.hostel.service;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Objects;
import java.util.logging.Logger;

/**
 * Scheduled data-retention job for US-17 / NFR-05 (UC-13).
 *
 * <p>
 * Deletes guest billing records (charges and payments) and expired bookings
 * more than 12 months after check-out or cancellation, then writes an audit log
 * containing only record counts (never personal data). Supports a dry-run mode
 * for safe verification before deletion (Risk R-07).
 */
public class RetentionJob {

    /** Retention period required by privacy compliance (NFR-05 / US-17). */
    public static final int RETENTION_MONTHS = 12;

    private static final Logger LOGGER = Logger.getLogger(RetentionJob.class.getName());

    /**
     * Storage abstraction for retention operations (Dependency Inversion
     * Principle).
     * Lets unit tests verify retention rules without requiring a live MySQL
     * database.
     */
    public interface RetentionStore {
        int countExpiredBookings(LocalDate cutoffDate);

        PurgeResult purgeExpiredData(LocalDate cutoffDate);
    }

    /**
     * Summary returned after running or previewing a retention purge.
     */
    public record PurgeResult(
            LocalDate cutoffDate,
            boolean dryRun,
            int deletedCharges,
            int deletedPayments,
            int deletedBookings,
            int deletedGuests) {

        public int totalDeletedRecords() {
            return deletedCharges + deletedPayments + deletedBookings + deletedGuests;
        }
    }

    private final RetentionStore store;

    public RetentionJob(RetentionStore store) {
        this.store = Objects.requireNonNull(store, "RetentionStore must not be null.");
    }

    /**
     * Runs the retention purge using today's date.
     */
    public PurgeResult run() {
        return run(LocalDate.now(), false);
    }

    /**
     * Runs the retention job for a given reference date.
     *
     * @param referenceDate the date used to compute the 12-month cutoff
     * @param dryRun        if true, counts eligible bookings without deleting data
     *                      (Risk R-07)
     * @return non-personal summary of affected record counts
     */
    public PurgeResult run(LocalDate referenceDate, boolean dryRun) {
        LocalDate cutoffDate = calculateCutoffDate(referenceDate);

        if (dryRun) {
            int eligibleCount = store.countExpiredBookings(cutoffDate);
            PurgeResult preview = new PurgeResult(cutoffDate, true, 0, 0, eligibleCount, 0);
            LOGGER.info(formatAuditMessage(preview));
            return preview;
        }

        PurgeResult result = store.purgeExpiredData(cutoffDate);
        LOGGER.info(formatAuditMessage(result));
        return result;
    }

    /**
     * Computes the cutoff date (12 months before the reference date).
     */
    public LocalDate calculateCutoffDate(LocalDate referenceDate) {
        if (referenceDate == null) {
            throw new IllegalArgumentException("Reference date must not be null.");
        }
        return referenceDate.minusMonths(RETENTION_MONTHS);
    }

    /**
     * Checks whether a single booking is eligible for deletion.
     * Only COMPLETED or CANCELLED bookings older than 12 months are purged;
     * active (PENDING, CHECKED_IN, PAYMENT_DUE) bookings are never deleted.
     */
    public boolean isEligibleForPurge(String status, LocalDate endDate, LocalDate referenceDate) {
        if (status == null || endDate == null || referenceDate == null) {
            return false;
        }
        boolean isFinished = "COMPLETED".equalsIgnoreCase(status)
                || "CANCELLED".equalsIgnoreCase(status);
        if (!isFinished) {
            return false;
        }
        return endDate.isBefore(calculateCutoffDate(referenceDate));
    }

    /**
     * Formats a privacy-safe audit log entry with counts only and no personal data
     * (US-17 AC3).
     */
    public String formatAuditMessage(PurgeResult result) {
        if (result.dryRun()) {
            return String.format(
                    "RetentionJob [DRY-RUN] cutoff=%s eligibleBookings=%d (no records deleted)",
                    result.cutoffDate(), result.deletedBookings());
        }
        return String.format(
                "RetentionJob [PURGED] cutoff=%s bookings=%d charges=%d payments=%d guests=%d total=%d",
                result.cutoffDate(),
                result.deletedBookings(),
                result.deletedCharges(),
                result.deletedPayments(),
                result.deletedGuests(),
                result.totalDeletedRecords());
    }

    /**
     * Plain-JDBC MySQL implementation matching the 4-layer architecture.
     * Deletes child billing rows before parent bookings in a single transaction.
     */
    public static class JdbcRetentionStore implements RetentionStore {

        private final Connection connection;

        public JdbcRetentionStore(Connection connection) {
            this.connection = Objects.requireNonNull(connection, "Connection must not be null.");
        }

        @Override
        public int countExpiredBookings(LocalDate cutoffDate) {
            String sql = """
                    SELECT COUNT(*)
                    FROM booking
                    WHERE status IN ('COMPLETED', 'CANCELLED')
                      AND COALESCE(check_out_date, DATE(created_at)) < ?
                    """;
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setDate(1, Date.valueOf(cutoffDate));
                try (ResultSet rs = ps.executeQuery()) {
                    return rs.next() ? rs.getInt(1) : 0;
                }
            } catch (SQLException e) {
                throw new IllegalStateException("Failed to count expired bookings.", e);
            }
        }

        @Override
        public PurgeResult purgeExpiredData(LocalDate cutoffDate) {
            Date sqlCutoff = Date.valueOf(cutoffDate);
            String deleteChargesSql = """
                    DELETE FROM charge
                    WHERE booking_id IN (
                        SELECT booking_id FROM booking
                        WHERE status IN ('COMPLETED', 'CANCELLED')
                          AND COALESCE(check_out_date, DATE(created_at)) < ?
                    )
                    """;
            String deletePaymentsSql = """
                    DELETE FROM payment
                    WHERE booking_id IN (
                        SELECT booking_id FROM booking
                        WHERE status IN ('COMPLETED', 'CANCELLED')
                          AND COALESCE(check_out_date, DATE(created_at)) < ?
                    )
                    """;
            String deleteBookingsSql = """
                    DELETE FROM booking
                    WHERE status IN ('COMPLETED', 'CANCELLED')
                      AND COALESCE(check_out_date, DATE(created_at)) < ?
                    """;
            String deleteOrphanGuestsSql = """
                    DELETE FROM guest
                    WHERE NOT EXISTS (
                        SELECT 1 FROM booking b WHERE b.guest_id = guest.guest_id
                    )
                    """;

            try {
                boolean previousAutoCommit = connection.getAutoCommit();
                connection.setAutoCommit(false);
                try {
                    int charges = executeDelete(deleteChargesSql, sqlCutoff);
                    int payments = executeDelete(deletePaymentsSql, sqlCutoff);
                    int bookings = executeDelete(deleteBookingsSql, sqlCutoff);
                    int guests = executeDeleteNoParam(deleteOrphanGuestsSql);
                    connection.commit();
                    return new PurgeResult(cutoffDate, false, charges, payments, bookings, guests);
                } catch (SQLException e) {
                    connection.rollback();
                    throw e;
                } finally {
                    connection.setAutoCommit(previousAutoCommit);
                }
            } catch (SQLException e) {
                throw new IllegalStateException("Failed to purge expired guest data.", e);
            }
        }

        private int executeDelete(String sql, Date cutoff) throws SQLException {
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                ps.setDate(1, cutoff);
                return ps.executeUpdate();
            }
        }

        private int executeDeleteNoParam(String sql) throws SQLException {
            try (PreparedStatement ps = connection.prepareStatement(sql)) {
                return ps.executeUpdate();
            }
        }
    }
}