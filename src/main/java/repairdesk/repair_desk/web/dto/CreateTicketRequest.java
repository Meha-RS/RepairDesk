package repairdesk.repair_desk.web.dto;

import jakarta.validation.constraints.NotBlank;
import repairdesk.repair_desk.domain.model.Priority;

public record CreateTicketRequest(
        @NotBlank(message = "Device name is required")
        String deviceName,
        
        @NotBlank(message = "Issue description is required")
        String issueDescription,
        
        Priority priority
) {}