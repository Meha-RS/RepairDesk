package repairdesk.repair_desk.web.dto;

import repairdesk.repair_desk.domain.model.Priority;
import repairdesk.repair_desk.domain.model.Status;
import java.time.Instant;

public record TicketResponse(
        Long id,
        String deviceName,
        String issueDescription,
        Priority priority,
        Status status,
        Instant receivedAt,
        Instant repairDeadline,
        Long technicianId,
        String resolution
) {}