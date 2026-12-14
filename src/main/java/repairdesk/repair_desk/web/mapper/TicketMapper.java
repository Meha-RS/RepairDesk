package repairdesk.repair_desk.web.mapper;

import org.springframework.stereotype.Component;
import repairdesk.repair_desk.domain.model.Ticket;
import repairdesk.repair_desk.web.dto.TicketResponse;

@Component
public class TicketMapper {

    public TicketResponse toResponse(Ticket ticket) {
        return new TicketResponse(
                ticket.getId(),
                ticket.getDeviceName(),
                ticket.getIssueDescription(),
                ticket.getPriority(),
                ticket.getStatus(),
                ticket.getReceivedAt(),
                ticket.getRepairDeadline(),
                ticket.getTechnicianId(),
                ticket.getResolution()
        );
    }
}