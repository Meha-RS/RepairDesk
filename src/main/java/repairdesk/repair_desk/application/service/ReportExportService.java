package repairdesk.repair_desk.application.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import repairdesk.repair_desk.domain.model.Status;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.Map;

@Service
public class ReportExportService {
    private final TicketService ticketService;
    private final String reportDir;

    public ReportExportService(TicketService ticketService, @Value("${repair.report.dir:./reports}") String reportDir) {
        this.ticketService = ticketService;
        this.reportDir = reportDir;
    }

    public void exportWorkloadToCsv() throws IOException {
        Map<String, Object> report = ticketService.getWorkloadReport();

        StringBuilder csv = new StringBuilder();
        csv.append("Status,Count\n");
        
        @SuppressWarnings("unchecked")
        Map<String, Long> byStatus = (Map<String, Long>) report.get("byStatus");
        for (Status status : Status.values())
            csv.append(status.name()).append(",").append(byStatus.getOrDefault(status.name(), 0L)).append("\n");
        csv.append("OVERDUE,").append(report.get("overdueCount")).append("\n");

        Path dirPath = Paths.get(reportDir);
        if (!Files.exists(dirPath)) Files.createDirectories(dirPath);

        Path tempFile = Files.createTempFile(dirPath, "workload-", ".csv.tmp");
        Files.writeString(tempFile, csv.toString(), StandardCharsets.UTF_8);

        Path targetFile = dirPath.resolve("workload.csv");

        try {
            Files.move(tempFile, targetFile, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.deleteIfExists(tempFile);
            throw new IOException("Atomic move is not supported by the file system. Report was not updated.", e);
        } catch (IOException e) {
            Files.deleteIfExists(tempFile);
            throw e;
        }
    }
}