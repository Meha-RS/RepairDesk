package repairdesk.repair_desk.application.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import repairdesk.repair_desk.domain.exception.InvalidTransitionException;
import repairdesk.repair_desk.domain.model.*;
import repairdesk.repair_desk.infrastructure.repository.*;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;

import static org.junit.jupiter.api.Assertions.*;

class TicketServiceTest {
    private TicketService ticketService;
    private InMemoryTicketRepository ticketRepository;
    private InMemoryTechnicianRepository technicianRepository;

    private static final Instant FIXED_INSTANT = Instant.parse("2026-12-14T12:00:00Z");
    private static final Clock FIXED_CLOCK = Clock.fixed(FIXED_INSTANT, ZoneId.of("UTC"));
    
    private static final Duration NORMAL_SLA = Duration.ofHours(48);
    private static final Duration URGENT_SLA = Duration.ofHours(8);

    @BeforeEach
    void setUp() {
        ticketRepository = new InMemoryTicketRepository();
        technicianRepository = new InMemoryTechnicianRepository();
        ticketService = new TicketService(ticketRepository, technicianRepository, FIXED_CLOCK, NORMAL_SLA, URGENT_SLA);
    }

    @Test
    void shouldCreateTicketWithCorrectSla() {
        Ticket normalTicket = ticketService.createTicket("Phone", "Broken", Priority.NORMAL);
        assertEquals(FIXED_INSTANT.plus(NORMAL_SLA), normalTicket.getRepairDeadline());

        Ticket urgentTicket = ticketService.createTicket("Laptop", "Burned", Priority.URGENT);
        assertEquals(FIXED_INSTANT.plus(URGENT_SLA), urgentTicket.getRepairDeadline());
    }

    @Test
    void shouldNotAssignTechnicianIfTicketIsNotReceived() {
        Ticket ticket = ticketService.createTicket("Phone", "Broken", Priority.NORMAL);
        technicianRepository.save(new Technician(1L, "John"));
        technicianRepository.save(new Technician(2L, "Second Master"));

        ticketService.assignTechnician(ticket.getId(), 1L);

        assertThrows(InvalidTransitionException.class, () -> {
            ticketService.assignTechnician(ticket.getId(), 2L);
        });
    }

    @Test
    void shouldCompleteRepairAndIssue() {
        technicianRepository.save(new Technician(1L, "John"));
        Ticket ticket = ticketService.createTicket("Phone", "Broken", Priority.NORMAL);
        
        ticketService.assignTechnician(ticket.getId(), 1L);
        
        ticket = ticketService.completeRepair(ticket.getId(), "Fixed");
        assertEquals(Status.READY, ticket.getStatus());
        assertEquals("Fixed", ticket.getResolution());

        ticket = ticketService.issueTicket(ticket.getId());
        assertEquals(Status.ISSUED, ticket.getStatus());
    }

    @Test
    void shouldThrowExceptionWhenCompletingWithoutResolution() {
        technicianRepository.save(new Technician(1L, "John"));
        Ticket ticket = ticketService.createTicket("Phone", "Broken", Priority.NORMAL);
        ticketService.assignTechnician(ticket.getId(), 1L);

        assertThrows(InvalidTransitionException.class, () -> {
            ticketService.completeRepair(ticket.getId(), "");
        });
    }

    @Test
    void shouldFilterTicketsCorrectly() {
        Ticket t1 = ticketService.createTicket("Phone", "Broken", Priority.NORMAL);
        Ticket t2 = ticketService.createTicket("Laptop", "Burned", Priority.URGENT);

        assertEquals(1, ticketService.findAll(null, Priority.URGENT).size());

        assertEquals(2, ticketService.findAll(Status.RECEIVED, null).size());
    }

    @Test
    void shouldCalculateOverdueCorrectly() {
        Ticket ticket = ticketService.createTicket("Phone", "Broken", Priority.NORMAL);

        Clock clockAtDeadline = Clock.fixed(FIXED_INSTANT.plus(NORMAL_SLA), ZoneId.of("UTC"));
        TicketService serviceAtDeadline = new TicketService(ticketRepository, technicianRepository, clockAtDeadline, NORMAL_SLA, URGENT_SLA);
        assertEquals(0L, serviceAtDeadline.getWorkloadReport().get("overdueCount"));

        Clock clockAfterDeadline = Clock.fixed(FIXED_INSTANT.plus(NORMAL_SLA).plusSeconds(1), ZoneId.of("UTC"));
        TicketService serviceAfterDeadline = new TicketService(ticketRepository, technicianRepository, clockAfterDeadline, NORMAL_SLA, URGENT_SLA);
        assertEquals(1L, serviceAfterDeadline.getWorkloadReport().get("overdueCount"));
    }

    @Test
    void shouldReturnZeroReportWhenNoTickets() {
        var report = ticketService.getWorkloadReport();

        assertNotNull(report.get("byStatus"));
        java.util.Map<String, Long> byStatus = (java.util.Map<String, Long>) report.get("byStatus");
        assertEquals(0L, byStatus.get("RECEIVED"));
        assertEquals(0L, byStatus.get("IN_PROGRESS"));
        assertEquals(0L, byStatus.get("READY"));
        assertEquals(0L, byStatus.get("ISSUED"));
        assertEquals(0L, report.get("overdueCount"));
    }
}