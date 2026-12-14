package repairdesk.repair_desk.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import repairdesk.repair_desk.application.service.TicketService;
import repairdesk.repair_desk.domain.repository.TechnicianRepository;
import repairdesk.repair_desk.domain.repository.TicketRepository;

import java.time.Clock;

@Configuration
@EnableConfigurationProperties(SlaProperties.class)
public class AppConfig {
    @Bean
    public Clock systemClock() {
        return Clock.systemUTC();
    }

    @Bean
    public SlaValidator slaValidator(SlaProperties properties) {
        return new SlaValidator(properties);
    }

    public static class SlaValidator {
        public SlaValidator(SlaProperties properties) {
            if (properties.getUrgent().compareTo(properties.getNormal()) >= 0)
                throw new IllegalStateException("Urgent SLA must be less than Normal SLA");
        }
    }

    @Bean
    public TicketService ticketService(TicketRepository ticketRepo, TechnicianRepository techRepo, 
                                       Clock clock, SlaProperties properties) {
        return new TicketService(ticketRepo, techRepo, clock, properties.getNormal(), properties.getUrgent());
    }
}