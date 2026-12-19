package com.example.helpdesk.controller;

import com.example.helpdesk.dto.CreateCommentRequest;
import com.example.helpdesk.dto.CreateTicketRequest;
import com.example.helpdesk.repository.CommentRepository;
import com.example.helpdesk.repository.TicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:helpdesk_test;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.username=sa",
        "spring.datasource.password="
})
@AutoConfigureMockMvc
class TicketControllerIntegrationTest {
    @Autowired
    private MockMvc mvc;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private TicketRepository tickets;

    @Autowired
    private CommentRepository comments;

    @BeforeEach
    void clearDatabase() {
        comments.deleteAllInBatch();
        tickets.deleteAllInBatch();
    }

    @Test
    void createsAndReadsTicket() throws Exception {
        long id = createTicket("VPN");

        mvc.perform(get("/tickets/{id}", id))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.title").value("VPN"))
                .andExpect(jsonPath("$.description").value("Connection fails"))
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.createdAt").isString());

        assertEquals(1, tickets.count());
    }

    @Test
    void listsTickets() throws Exception {
        mvc.perform(get("/tickets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        long first = createTicket("VPN");
        long second = createTicket("Printer");

        mvc.perform(get("/tickets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].id").value(first))
                .andExpect(jsonPath("$[1].id").value(second));
    }

    @Test
    void updatesStatusAndReadsPersistedValue() throws Exception {
        long id = createTicket("VPN");

        mvc.perform(put("/tickets/{id}/status", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"IN_PROGRESS"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"));

        mvc.perform(get("/tickets/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_PROGRESS"))
                .andExpect(jsonPath("$.title").value("VPN"));
    }

    @Test
    void addsAndListsOnlyCommentsOfRequestedTicket() throws Exception {
        long id = createTicket("VPN");
        long otherId = createTicket("Printer");

        mvc.perform(get("/tickets/{id}/comments", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        addComment(id, "Checking");
        addComment(id, "Fixed");
        addComment(otherId, "Other ticket");

        mvc.perform(get("/tickets/{id}/comments", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].ticketId").value(id))
                .andExpect(jsonPath("$[0].text").value("Checking"))
                .andExpect(jsonPath("$[1].text").value("Fixed"));

        mvc.perform(get("/tickets/{id}/comments", otherId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].ticketId").value(otherId))
                .andExpect(jsonPath("$[0].text").value("Other ticket"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"title\":\"  \",\"description\":\"Issue\"}",
            "{\"title\":\"VPN\",\"description\":\"\"}"})
    void rejectsInvalidTicket(String body) throws Exception {
        mvc.perform(post("/tickets").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        assertEquals(0, tickets.count());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"status\":\"UNKNOWN\"}", "{\"status\":1}", "{\"status\":null}"})
    void rejectsInvalidStatus(String body) throws Exception {
        long id = createTicket("VPN");

        mvc.perform(put("/tickets/{id}/status", id)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mvc.perform(get("/tickets/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("NEW"));
    }

    @Test
    void rejectsBlankComment() throws Exception {
        long id = createTicket("VPN");

        mvc.perform(post("/tickets/{id}/comments", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text":"  "}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        assertEquals(0, comments.count());
    }

    @Test
    void rejectsInvalidTicketId() throws Exception {
        mvc.perform(get("/tickets/0"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/tickets/abc"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void returnsNotFoundForMissingTicketAndItsComments() throws Exception {
        long missing = 1000000L;

        mvc.perform(get("/tickets/{id}", missing))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
        mvc.perform(put("/tickets/{id}/status", missing)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"status":"CLOSED"}
                                """))
                .andExpect(status().isNotFound());
        mvc.perform(post("/tickets/{id}/comments", missing)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"text":"Comment"}
                                """))
                .andExpect(status().isNotFound());
        mvc.perform(get("/tickets/{id}/comments", missing))
                .andExpect(status().isNotFound());

        assertEquals(0, comments.count());
    }

    @Test
    void publishesOpenApiContractForAllRoutes() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Helpdesk Service API"))
                .andExpect(jsonPath("$.paths['/tickets'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/tickets'].post.responses['400']").exists())
                .andExpect(jsonPath("$.paths['/tickets'].get.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/tickets/{id}'].get.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/tickets/{id}'].get.responses['400']").exists())
                .andExpect(jsonPath("$.paths['/tickets/{id}'].get.responses['404']").exists())
                .andExpect(jsonPath("$.paths['/tickets/{id}/status'].put.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/tickets/{id}/status'].put.responses['400']").exists())
                .andExpect(jsonPath("$.paths['/tickets/{id}/status'].put.responses['404']").exists())
                .andExpect(jsonPath("$.paths['/tickets/{id}/comments'].post.responses['201']").exists())
                .andExpect(jsonPath("$.paths['/tickets/{id}/comments'].post.responses['400']").exists())
                .andExpect(jsonPath("$.paths['/tickets/{id}/comments'].post.responses['404']").exists())
                .andExpect(jsonPath("$.paths['/tickets/{id}/comments'].get.responses['200']").exists())
                .andExpect(jsonPath("$.paths['/tickets/{id}/comments'].get.responses['400']").exists())
                .andExpect(jsonPath("$.paths['/tickets/{id}/comments'].get.responses['404']").exists())
                .andExpect(jsonPath("$.paths['/tickets'].post.requestBody.required").value(true))
                .andExpect(jsonPath("$.paths['/tickets'].post.responses['201'].content['application/json'].schema['$ref']")
                        .value("#/components/schemas/TicketResponse"))
                .andExpect(jsonPath("$.paths['/tickets'].get.responses['200'].content['application/json'].schema.type")
                        .value("array"))
                .andExpect(jsonPath("$.paths['/tickets/{id}'].get.responses['404'].content['application/problem+json'].schema['$ref']")
                        .value("#/components/schemas/ProblemDetail"))
                .andExpect(jsonPath("$.components.schemas.CreateTicketRequest.required", hasItems("title", "description")))
                .andExpect(jsonPath("$.components.schemas.CreateCommentRequest.required", hasItems("text")))
                .andExpect(jsonPath("$.components.schemas.UpdateStatusRequest.required", hasItems("status")))
                .andExpect(jsonPath("$.components.schemas.UpdateStatusRequest.properties.status.enum",
                        hasItems("NEW", "IN_PROGRESS", "CLOSED")));
    }

    @Test
    void servesSwaggerUi() throws Exception {
        mvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML));
    }

    private long createTicket(String title) throws Exception {
        var result = mvc.perform(post("/tickets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(new CreateTicketRequest(title, "Connection fails"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value(title))
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.createdAt").isString())
                .andReturn();

        return jsonMapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    private void addComment(long id, String text) throws Exception {
        mvc.perform(post("/tickets/{id}/comments", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonMapper.writeValueAsString(new CreateCommentRequest(text))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.ticketId").value(id))
                .andExpect(jsonPath("$.text").value(text))
                .andExpect(jsonPath("$.createdAt").isString());
    }
}
