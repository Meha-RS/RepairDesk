package repairdesk.repair_desk.web.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import repairdesk.repair_desk.application.service.*;

import java.io.IOException;
import java.util.Map;

@RestController
@RequestMapping("/reports")
public class ReportController {

    private final TicketService ticketService;
    private final ReportExportService reportExportService;

    public ReportController(TicketService ticketService, ReportExportService reportExportService) {
        this.ticketService = ticketService;
        this.reportExportService = reportExportService;
    }

    @GetMapping("/workload")
    public Map<String, Object> getWorkload() {
        return ticketService.getWorkloadReport();
    }

    @GetMapping("/workload/csv")
    public ResponseEntity<String> exportWorkloadCsv() {
        try {
            reportExportService.exportWorkloadToCsv();
            return ResponseEntity.ok("Report successfully generated and saved to ./reports/workload.csv");
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, e.getMessage(), e);
        }
    }
}