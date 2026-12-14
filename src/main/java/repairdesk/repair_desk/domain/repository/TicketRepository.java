package repairdesk.repair_desk.domain.repository;

import repairdesk.repair_desk.domain.model.*;

import java.util.List;
import java.util.Optional;

public interface TicketRepository {
    Ticket save(Ticket ticket);
    Optional<Ticket> findById(Long id);
    List<Ticket> findAll();
    
    boolean assignTechnicianAtomically(Long ticketId, Long technicianId);
}