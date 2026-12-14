package repairdesk.repair_desk;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.TestPropertySource;
import repairdesk.repair_desk.application.service.TicketService;
import repairdesk.repair_desk.domain.model.Priority;
import repairdesk.repair_desk.domain.model.Ticket;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestPropertySource(properties = {"repair.sla.urgent=4h"})
class IntegrationTest {

    @LocalServerPort
    private int port;

    @Autowired
    private TicketService ticketService;

    @Test
    void shouldPerformFullHttpCycle() {
        try {
            var client = java.net.http.HttpClient.newHttpClient();
            var request = java.net.http.HttpRequest.newBuilder()
                    .uri(java.net.URI.create("http://localhost:" + port + "/tickets"))
                    .header("Content-Type", "application/json")
                    .POST(java.net.http.HttpRequest.BodyPublishers.ofString(
                            "{\"deviceName\": \"Test Device\", \"issueDescription\": \"Test issue\"}"))
                    .build();
            var response = client.send(request, java.net.http.HttpResponse.BodyHandlers.ofString());
            assertEquals(201, response.statusCode());
        } catch (Exception e) {
            fail("HTTP request failed: " + e.getMessage());
        }
    }

    @Test
    void shouldOverrideUrgentSlaFromYaml() {
        Ticket urgentTicket = ticketService.createTicket("Test", "Urgent test", Priority.URGENT);
        Duration actual = Duration.between(urgentTicket.getReceivedAt(), urgentTicket.getRepairDeadline());
        assertEquals(Duration.ofHours(4), actual);
    }
}