package com.example.helpdesk.service;

import com.example.helpdesk.dto.CreateCommentRequest;
import com.example.helpdesk.dto.CreateTicketRequest;
import com.example.helpdesk.dto.UpdateStatusRequest;
import com.example.helpdesk.model.Comment;
import com.example.helpdesk.model.Ticket;
import com.example.helpdesk.model.TicketStatus;
import com.example.helpdesk.repository.CommentRepository;
import com.example.helpdesk.repository.TicketRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.function.Executable;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {
    @Mock
    private TicketRepository tickets;

    @Mock
    private CommentRepository comments;

    private TicketService service;

    @BeforeEach
    void setUp() {
        service = new TicketService(tickets, comments);
    }

    @Test
    void createsTicketWithNewStatus() {
        when(tickets.save(any(Ticket.class))).thenAnswer(call -> {
            Ticket ticket = call.getArgument(0);
            ReflectionTestUtils.setField(ticket, "id", 7L);
            return ticket;
        });

        var response = service.createTicket(new CreateTicketRequest("VPN", "Connection fails"));

        var saved = ArgumentCaptor.forClass(Ticket.class);
        verify(tickets).save(saved.capture());
        assertEquals(TicketStatus.NEW, saved.getValue().getStatus());
        assertEquals(7L, response.id());
        assertEquals("VPN", response.title());
        assertEquals("Connection fails", response.description());
        assertEquals(TicketStatus.NEW, response.status());
        assertNotNull(response.createdAt());
    }

    @Test
    void listsTickets() {
        when(tickets.findAll(Sort.by("id"))).thenReturn(List.of(ticket(7L), ticket(9L)));

        var result = service.listTickets();

        assertEquals(2, result.size());
        assertEquals(7L, result.get(0).id());
        assertEquals(9L, result.get(1).id());
    }

    @Test
    void findsTicketById() {
        when(tickets.findById(7L)).thenReturn(Optional.of(ticket(7L)));

        var result = service.getTicket(7L);

        assertEquals(7L, result.id());
        assertEquals("VPN", result.title());
    }

    @Test
    void rejectsReadingMissingTicket() {
        when(tickets.findById(42L)).thenReturn(Optional.empty());

        assertNotFound(() -> service.getTicket(42L));
    }

    @Test
    void updatesStatusOfExistingTicket() {
        var ticket = ticket(7L);
        when(tickets.findById(7L)).thenReturn(Optional.of(ticket));

        var result = service.updateStatus(7L, new UpdateStatusRequest(TicketStatus.IN_PROGRESS));

        assertEquals(7L, result.id());
        assertEquals(TicketStatus.IN_PROGRESS, result.status());
        assertEquals(TicketStatus.IN_PROGRESS, ticket.getStatus());
    }

    @Test
    void rejectsUpdatingStatusOfMissingTicket() {
        when(tickets.findById(42L)).thenReturn(Optional.empty());

        assertNotFound(() -> service.updateStatus(42L, new UpdateStatusRequest(TicketStatus.CLOSED)));
    }

    @Test
    void attachesCommentToRequestedTicket() {
        var ticket = ticket(7L);
        when(tickets.findById(7L)).thenReturn(Optional.of(ticket));
        when(comments.save(any(Comment.class))).thenAnswer(call -> {
            Comment comment = call.getArgument(0);
            ReflectionTestUtils.setField(comment, "id", 3L);
            return comment;
        });

        var result = service.addComment(7L, new CreateCommentRequest("Fixed"));

        var saved = ArgumentCaptor.forClass(Comment.class);
        verify(comments).save(saved.capture());
        assertSame(ticket, saved.getValue().getTicket());
        assertEquals(3L, result.id());
        assertEquals(7L, result.ticketId());
        assertEquals("Fixed", result.text());
        assertNotNull(result.createdAt());
    }

    @Test
    void rejectsAddingCommentToMissingTicket() {
        when(tickets.findById(42L)).thenReturn(Optional.empty());

        assertNotFound(() -> service.addComment(42L, new CreateCommentRequest("Fixed")));
        verifyNoInteractions(comments);
    }

    @Test
    void listsCommentsOfRequestedTicket() {
        var ticket = ticket(7L);
        when(tickets.existsById(7L)).thenReturn(true);
        when(comments.findByTicketIdOrderById(7L))
                .thenReturn(List.of(new Comment(ticket, "Checking"), new Comment(ticket, "Fixed")));

        var result = service.listComments(7L);

        assertEquals(2, result.size());
        assertEquals("Checking", result.get(0).text());
        assertEquals("Fixed", result.get(1).text());
        assertEquals(7L, result.get(1).ticketId());
    }

    @Test
    void returnsEmptyListForTicketWithoutComments() {
        when(tickets.existsById(7L)).thenReturn(true);
        when(comments.findByTicketIdOrderById(7L)).thenReturn(List.of());

        assertEquals(List.of(), service.listComments(7L));
    }

    @Test
    void rejectsListingCommentsOfMissingTicket() {
        when(tickets.existsById(42L)).thenReturn(false);

        assertNotFound(() -> service.listComments(42L));
        verifyNoInteractions(comments);
    }

    private Ticket ticket(long id) {
        var ticket = new Ticket("VPN", "Connection fails");
        ReflectionTestUtils.setField(ticket, "id", id);
        return ticket;
    }

    private void assertNotFound(Executable action) {
        var error = assertThrows(ResponseStatusException.class, action);
        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
    }
}
