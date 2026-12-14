package repairdesk.repair_desk.application.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import repairdesk.repair_desk.domain.model.Priority;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ReportExportServiceTest {
    @TempDir
    Path tempDir;

    @Test
    void shouldCreateCsvReportInUtf8() throws Exception {
        var ticketRepository = new repairdesk.repair_desk.infrastructure.repository.InMemoryTicketRepository();
        var technicianRepository = new repairdesk.repair_desk.infrastructure.repository.InMemoryTechnicianRepository();
        var clock = java.time.Clock.fixed(java.time.Instant.parse("2026-12-14T12:00:00Z"), java.time.ZoneId.of("UTC"));
        var ticketService = new TicketService(ticketRepository, technicianRepository, clock, java.time.Duration.ofHours(48), java.time.Duration.ofHours(8));
        
        ticketService.createTicket("Phone", "Broken", Priority.NORMAL);

        var reportService = new ReportExportService(ticketService, tempDir.toString());
        reportService.exportWorkloadToCsv();

        Path reportFile = tempDir.resolve("workload.csv");
        assertTrue(Files.exists(reportFile), "Report file must exist");

        String content = Files.readString(reportFile, StandardCharsets.UTF_8);
        assertTrue(content.contains("Status,Count"));
        assertTrue(content.contains("RECEIVED,1"));
        assertTrue(content.contains("OVERDUE,0"));
    }
}