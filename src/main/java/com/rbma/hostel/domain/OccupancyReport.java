package com.rbma.hostel.domain;

import java.time.LocalDate;

/** The daily occupancy report (Figure 8). It is calculated, not stored. */
public class OccupancyReport {

    private final LocalDate reportDate;
    private final int totalBeds;
    private final int occupiedBeds;

    public OccupancyReport(LocalDate reportDate, int totalBeds, int occupiedBeds) {
        this.reportDate = reportDate;
        this.totalBeds = totalBeds;
        this.occupiedBeds = occupiedBeds;
    }

    public double getOccupancyPercent() {
        return totalBeds == 0 ? 0.0 : occupiedBeds * 100.0 / totalBeds;
    }

    public int getFreeBeds() {
        return totalBeds - occupiedBeds;
    }

    public LocalDate getReportDate() {
        return reportDate;
    }

    public int getTotalBeds() {
        return totalBeds;
    }

    public int getOccupiedBeds() {
        return occupiedBeds;
    }
}
