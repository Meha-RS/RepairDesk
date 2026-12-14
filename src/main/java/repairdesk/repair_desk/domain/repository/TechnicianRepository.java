package repairdesk.repair_desk.domain.repository;

import repairdesk.repair_desk.domain.model.Technician;
import java.util.Optional;

public interface TechnicianRepository {
    Optional<Technician> findById(Long id);
    Technician save(Technician technician);
}