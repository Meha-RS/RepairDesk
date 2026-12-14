package repairdesk.repair_desk.infrastructure.repository;

import org.springframework.stereotype.Repository;
import repairdesk.repair_desk.domain.model.Technician;
import repairdesk.repair_desk.domain.repository.TechnicianRepository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Repository
public class InMemoryTechnicianRepository implements TechnicianRepository {
    private final Map<Long, Technician> storage = new ConcurrentHashMap<>();

    @Override
    public Optional<Technician> findById(Long id) {
        return Optional.ofNullable(storage.get(id));
    }

    @Override
    public Technician save(Technician technician) {
        storage.put(technician.id(), technician);
        return technician;
    }
}