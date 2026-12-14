package repairdesk.repair_desk.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import repairdesk.repair_desk.application.service.TicketService;
import repairdesk.repair_desk.domain.model.Priority;
import repairdesk.repair_desk.domain.model.Technician;
import repairdesk.repair_desk.domain.model.Ticket;
import repairdesk.repair_desk.domain.repository.TechnicianRepository;

@Component
public class DemoDataInitializer implements CommandLineRunner {

    private final TechnicianRepository technicianRepository;
    private final TicketService ticketService;

    public DemoDataInitializer(TechnicianRepository technicianRepository, TicketService ticketService) {
        this.technicianRepository = technicianRepository;
        this.ticketService = ticketService;
    }

    @Override
    public void run(String... args) {
        technicianRepository.save(new Technician(1L, "Иван Иванов"));
        technicianRepository.save(new Technician(2L, "Петр Петров"));

        ticketService.createTicket("iPhone 13", "Разбит экран", Priority.URGENT);

        Ticket inProgress = ticketService.createTicket("Samsung TV", "Нет изображения", Priority.NORMAL);
        ticketService.assignTechnician(inProgress.getId(), 1L);

        Ticket ready = ticketService.createTicket("MacBook Pro", "Не заряжается", Priority.NORMAL);
        ticketService.assignTechnician(ready.getId(), 2L);
        ticketService.completeRepair(ready.getId(), "Заменен разъем питания");
    }
}