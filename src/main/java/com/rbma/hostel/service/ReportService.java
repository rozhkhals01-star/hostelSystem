package com.rbma.hostel.service;

import com.rbma.hostel.domain.OccupancyReport;
import com.rbma.hostel.repository.BedRepository;
import java.time.LocalDate;

/** ReportService (Figure 9, SD-4): real-time daily occupancy (UC-12, US-05). */
public class ReportService {

    private final BedRepository bedRepo;

    public ReportService(BedRepository bedRepo) {
        this.bedRepo = bedRepo;
    }

    /** SD-4 messages 3-13. Figures are read live from the database, so they include the latest check-in/out. */
    public OccupancyReport buildOccupancyReport(LocalDate date) {
        int totalBeds = bedRepo.countBeds();
        if (totalBeds == 0) {
            throw new BusinessException("NO_BEDS_CONFIGURED", "No beds configured");
        }
        return new OccupancyReport(date, totalBeds, bedRepo.countOccupiedBeds());
    }
}
