package repairdesk.repair_desk.application.service;

import repairdesk.repair_desk.domain.exception.*;
import repairdesk.repair_desk.domain.model.Priority;
import repairdesk.repair_desk.domain.model.Status;
import repairdesk.repair_desk.domain.model.Ticket;
import repairdesk.repair_desk.domain.repository.*;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

public class TicketService {
    private final TicketRepository ticketRepository;
    private final TechnicianRepository technicianRepository;
    private final Clock clock;
    private final Duration normalSla;
    private final Duration urgentSla;
    private final AtomicLong idGenerator = new AtomicLong(1);

    public TicketService(TicketRepository ticketRepository, TechnicianRepository technicianRepository, 
                         Clock clock, Duration normalSla, Duration urgentSla) {
        this.ticketRepository = ticketRepository;
        this.technicianRepository = technicianRepository;
        this.clock = clock;
        this.normalSla = normalSla;
        this.urgentSla = urgentSla;
    }

    public Ticket createTicket(String deviceName, String issueDescription, Priority priority) {
        Priority finalPriority = priority != null ? priority : Priority.NORMAL;
        Duration sla = finalPriority == Priority.URGENT ? urgentSla : normalSla;
        
        Instant now = clock.instant();
        Ticket ticket = new Ticket(idGenerator.getAndIncrement(), deviceName, issueDescription, finalPriority, now, sla);
        return ticketRepository.save(ticket);
    }

    public Ticket getById(Long id) {
        return ticketRepository.findById(id).orElseThrow(() -> new TicketNotFoundException(id));
    }

    public List<Ticket> findAll(Status status, Priority priority) {
        return ticketRepository.findAll().stream()
                .filter(t -> status == null || t.getStatus() == status)
                .filter(t -> priority == null || t.getPriority() == priority)
                .sorted((t1, t2) -> {
                    if (t1.getPriority() != t2.getPriority()) return t2.getPriority().compareTo(t1.getPriority());

                    if (!t1.getReceivedAt().equals(t2.getReceivedAt())) return t1.getReceivedAt().compareTo(t2.getReceivedAt());

                    return t1.getId().compareTo(t2.getId());
                })
                .collect(Collectors.toList());
    }

    public Ticket assignTechnician(Long ticketId, Long technicianId) {
        if (technicianRepository.findById(technicianId).isEmpty()) throw new TechnicianNotFoundException(technicianId);
        
        Ticket ticket = getById(ticketId); 
        boolean success = ticketRepository.assignTechnicianAtomically(ticketId, technicianId);
        if (!success) throw new InvalidTransitionException("Cannot assign technician. Ticket is already in progress or invalid status.");
        return getById(ticketId);
    }

    public Ticket completeRepair(Long ticketId, String resolution) {
        Ticket ticket = getById(ticketId);
        try {
            ticket.completeRepair(resolution);
        } catch (IllegalStateException | IllegalArgumentException e) {
            throw new InvalidTransitionException(e.getMessage());
        }
        return ticketRepository.save(ticket);
    }

    public Ticket issueTicket(Long ticketId) {
        Ticket ticket = getById(ticketId);
        try {
            ticket.issue();
        } catch (IllegalStateException e) {
            throw new InvalidTransitionException(e.getMessage());
        }
        return ticketRepository.save(ticket);
    }

    public Map<String, Object> getWorkloadReport() {
        List<Ticket> allTickets = ticketRepository.findAll();
        Instant now = clock.instant();

        Map<String, Long> byStatus = allTickets.stream()
                .collect(java.util.stream.Collectors.groupingBy(
                        t -> t.getStatus().name(),
                        java.util.stream.Collectors.counting()
                ));

        Map<String, Long> finalByStatus = new java.util.HashMap<>();
        for (Status status : Status.values())
            finalByStatus.put(status.name(), byStatus.getOrDefault(status.name(), 0L));
        
        long overdueCount = allTickets.stream()
                .filter(t -> (t.getStatus() == Status.RECEIVED || t.getStatus() == Status.IN_PROGRESS)
                        && now.isAfter(t.getRepairDeadline()))
                .count();

        Map<String, Object> report = new java.util.HashMap<>();
        report.put("byStatus", finalByStatus);
        report.put("overdueCount", overdueCount);
        return report;
    }    
}