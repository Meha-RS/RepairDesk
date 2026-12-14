package repairdesk.repair_desk.web.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;
import repairdesk.repair_desk.application.service.TicketService;
import repairdesk.repair_desk.domain.model.Priority;
import repairdesk.repair_desk.domain.model.Status;
import repairdesk.repair_desk.domain.model.Ticket;
import repairdesk.repair_desk.web.dto.*;
import repairdesk.repair_desk.web.mapper.TicketMapper;

import java.util.List;

@RestController
@RequestMapping("/tickets")
public class TicketController {

    private final TicketService ticketService;
    private final TicketMapper mapper;

    public TicketController(TicketService ticketService, TicketMapper mapper) {
        this.ticketService = ticketService;
        this.mapper = mapper;
    }

    @PostMapping
    public ResponseEntity<TicketResponse> createTicket(@Valid @RequestBody CreateTicketRequest request, UriComponentsBuilder uriBuilder) {
        Ticket ticket = ticketService.createTicket(request.deviceName(), request.issueDescription(), request.priority());
        
        var location = uriBuilder.path("/tickets/{id}").buildAndExpand(ticket.getId()).toUri();
        
        return ResponseEntity.created(location).body(mapper.toResponse(ticket));
    }

    @GetMapping("/{id}")
    public ResponseEntity<TicketResponse> getTicket(@PathVariable Long id) {
        return ResponseEntity.ok(mapper.toResponse(ticketService.getById(id)));
    }

    @GetMapping
    public ResponseEntity<List<TicketResponse>> getAllTickets(
            @RequestParam(required = false) Status status,
            @RequestParam(required = false) Priority priority) {
        
        List<TicketResponse> responses = ticketService.findAll(status, priority).stream()
                .map(mapper::toResponse)
                .toList();
        return ResponseEntity.ok(responses);
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<TicketResponse> updateStatus(
            @PathVariable Long id,
            @RequestBody ChangeStatusRequest request) {
        
        if (request.status() == null) throw new IllegalArgumentException("Status cannot be null");

        Ticket updatedTicket;
        switch (request.status()) {
            case IN_PROGRESS -> {
                if (request.technicianId() == null) throw new IllegalArgumentException("technicianId is required for IN_PROGRESS");
                updatedTicket = ticketService.assignTechnician(id, request.technicianId());
            }
            case READY -> {
                if (request.resolution() == null || request.resolution().isBlank()) throw new IllegalArgumentException("resolution is required for READY");
                updatedTicket = ticketService.completeRepair(id, request.resolution());
            }
            case ISSUED -> {
                updatedTicket = ticketService.issueTicket(id);
            }
            default -> throw new IllegalArgumentException("Unsupported status: " + request.status());
        }

        return ResponseEntity.ok(mapper.toResponse(updatedTicket));
    }
}