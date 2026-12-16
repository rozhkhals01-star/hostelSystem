package com.rbma.hostel.controller;

import com.rbma.hostel.service.BusinessException;
import com.rbma.hostel.service.ReportService;
import com.rbma.hostel.view.ReportView;
import com.rbma.hostel.web.Access;
import com.rbma.hostel.web.Request;
import com.rbma.hostel.web.Response;
import com.rbma.hostel.web.Router;
import java.time.LocalDate;

/** ReportController (Figure 9, SD-4): managers only (US-07 AC3). */
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    public void register(Router router) {
        router.get("/report", Access.MANAGER, this::generateOccupancyReport);
    }

    private Response generateOccupancyReport(Request req) {
        try {
            return Response.html(ReportView.render(req, reportService.buildOccupancyReport(LocalDate.now()), null));
        } catch (BusinessException e) {
            return Response.html(ReportView.render(req, null, e.getMessage()));
        }
    }
}
