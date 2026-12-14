package repairdesk.repair_desk.infrastructure.repository;

import org.springframework.stereotype.Repository;
import repairdesk.repair_desk.domain.model.Ticket;
import repairdesk.repair_desk.domain.repository.TicketRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryTicketRepository implements TicketRepository {
    private final Map<Long, Ticket> storage = new ConcurrentHashMap<>();

    @Override
    public Ticket save(Ticket ticket) {
        storage.put(ticket.getId(), ticket);
        return ticket;
    }

    @Override
    public Optional<Ticket> findById(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public List<Ticket> findAll() {
        return new ArrayList<>(storage.values());
    }

    @Override
    public boolean assignTechnicianAtomically(Long ticketId, Long technicianId) {
        final boolean[] success = {false};

        storage.compute(ticketId, (id, ticket) -> {
            if (ticket != null && ticket.getStatus().name().equals("RECEIVED"))
                try {
                    ticket.assignTechnician(technicianId);
                    success[0] = true;
                } catch (IllegalStateException e) {
                    success[0] = false;
                }
            return ticket;
        });
        
        return success[0];
    }
}