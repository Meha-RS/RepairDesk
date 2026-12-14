package repairdesk.repair_desk.domain.exception;

public class TechnicianNotFoundException extends RuntimeException {
    public TechnicianNotFoundException(Long id) {
        super("Technician not found with id: " + id);
    }
}