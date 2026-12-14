package repairdesk.repair_desk;

import org.junit.jupiter.api.Test;
import repairdesk.repair_desk.application.service.TicketService;
import repairdesk.repair_desk.domain.model.Priority;
import repairdesk.repair_desk.domain.model.Technician;
import repairdesk.repair_desk.domain.model.Ticket;
import repairdesk.repair_desk.infrastructure.repository.InMemoryTechnicianRepository;
import repairdesk.repair_desk.infrastructure.repository.InMemoryTicketRepository;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class ConcurrentAssignmentTest {

    @Test
    void shouldAssignOnlyOneTechnicianWhenConcurrent() throws Exception {
        // Готовим сервис без Spring
        var ticketRepository = new InMemoryTicketRepository();
        var technicianRepository = new InMemoryTechnicianRepository();
        Clock clock = Clock.fixed(Instant.parse("2026-12-14T12:00:00Z"), ZoneId.of("UTC"));
        var ticketService = new TicketService(
                ticketRepository,
                technicianRepository,
                clock,
                Duration.ofHours(48),
                Duration.ofHours(8)
        );

        technicianRepository.save(new Technician(1L, "Master One"));
        technicianRepository.save(new Technician(2L, "Master Two"));

        Ticket ticket = ticketService.createTicket("Phone", "Broken", Priority.NORMAL);

        CountDownLatch startLatch = new CountDownLatch(1);
        ExecutorService executor = Executors.newFixedThreadPool(2);

        Callable<Boolean> task1 = () -> {
            startLatch.await();
            try {
                ticketService.assignTechnician(ticket.getId(), 1L);
                return true;
            } catch (Exception e) {
                return false;
            }
        };

        Callable<Boolean> task2 = () -> {
            startLatch.await();
            try {
                ticketService.assignTechnician(ticket.getId(), 2L);
                return true;
            } catch (Exception e) {
                return false;
            }
        };

        Future<Boolean> future1 = executor.submit(task1);
        Future<Boolean> future2 = executor.submit(task2);

        startLatch.countDown();

        boolean result1 = future1.get(5, TimeUnit.SECONDS);
        boolean result2 = future2.get(5, TimeUnit.SECONDS);

        executor.shutdown();
        assertTrue(executor.awaitTermination(5, TimeUnit.SECONDS));

        assertTrue(result1 ^ result2, "Exactly one thread must succeed");

        Ticket updated = ticketRepository.findById(ticket.getId()).orElseThrow();
        assertEquals("IN_PROGRESS", updated.getStatus().name());
        if (result1) {
            assertEquals(1L, updated.getTechnicianId());
        } else {
            assertEquals(2L, updated.getTechnicianId());
        }
    }
}