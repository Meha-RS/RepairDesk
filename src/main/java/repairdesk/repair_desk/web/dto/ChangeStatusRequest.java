package repairdesk.repair_desk.web.dto;

import repairdesk.repair_desk.domain.model.Status;

public record ChangeStatusRequest(
        Status status,
        Long technicianId,
        String resolution
) {}