package repairdesk.repair_desk.web.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import repairdesk.repair_desk.domain.model.Priority;
import repairdesk.repair_desk.domain.model.Technician;
import repairdesk.repair_desk.domain.model.Ticket;
import repairdesk.repair_desk.domain.repository.TechnicianRepository;
import repairdesk.repair_desk.domain.repository.TicketRepository;

import java.time.Duration;
import java.time.Instant;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class TicketControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TicketRepository ticketRepository;

    @Autowired
    private TechnicianRepository technicianRepository;

    @Test
    void shouldCreateTicketAndReturn201WithLocation() throws Exception {
        String body = "{\"deviceName\": \"iPhone\", \"issueDescription\": \"Broken screen\"}";

        mockMvc.perform(post("/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.status").value("RECEIVED"));
    }

    @Test
    void shouldChangeStatusSuccessfully() throws Exception {
        technicianRepository.save(new Technician(1L, "Test Master"));

        Ticket ticket = new Ticket(
                100L,
                "Phone",
                "Broken",
                Priority.NORMAL,
                Instant.now(),
                Duration.ofHours(48)
        );
        ticketRepository.save(ticket);

        String body = "{\"status\": \"IN_PROGRESS\", \"technicianId\": 1}";

        mockMvc.perform(patch("/tickets/100/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.technicianId").value(1));
    }

    @Test
    void shouldReturn400ForInvalidRequest() throws Exception {
        String body = "{\"deviceName\": \"\", \"issueDescription\": \"Broken\"}";

        mockMvc.perform(post("/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
    }

    @Test
    void shouldReturn404ForUnknownTicket() throws Exception {
        mockMvc.perform(get("/tickets/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TICKET_NOT_FOUND"));
    }

    @Test
    void shouldReturn409ForInvalidTransition() throws Exception {
        Ticket ticket = new Ticket(
                200L,
                "Phone",
                "Broken",
                Priority.NORMAL,
                Instant.now(),
                Duration.ofHours(48)
        );
        ticketRepository.save(ticket);

        String body = "{\"status\": \"ISSUED\"}";

        mockMvc.perform(patch("/tickets/200/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("INVALID_TRANSITION"));
    }
}