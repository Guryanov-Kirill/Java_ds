package com.example.helpdesk.service;

import com.example.helpdesk.dto.CommentResponse;
import com.example.helpdesk.dto.CreateCommentRequest;
import com.example.helpdesk.dto.CreateTicketRequest;
import com.example.helpdesk.dto.TicketResponse;
import com.example.helpdesk.dto.UpdateStatusRequest;
import com.example.helpdesk.model.Comment;
import com.example.helpdesk.model.Ticket;
import com.example.helpdesk.repository.CommentRepository;
import com.example.helpdesk.repository.TicketRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class TicketService {
    private final TicketRepository tickets;
    private final CommentRepository comments;

    public TicketService(TicketRepository tickets, CommentRepository comments) {
        this.tickets = tickets;
        this.comments = comments;
    }

    @Transactional
    public TicketResponse createTicket(CreateTicketRequest request) {
        var ticket = new Ticket(request.title(), request.description());
        return toTicketResponse(tickets.save(ticket));
    }

    public List<TicketResponse> listTickets() {
        return tickets.findAll(Sort.by("id")).stream()
                .map(this::toTicketResponse)
                .toList();
    }

    public TicketResponse getTicket(long id) {
        return toTicketResponse(findTicket(id));
    }

    @Transactional
    public TicketResponse updateStatus(long id, UpdateStatusRequest request) {
        var ticket = findTicket(id);
        ticket.setStatus(request.status());
        return toTicketResponse(ticket);
    }

    @Transactional
    public CommentResponse addComment(long id, CreateCommentRequest request) {
        var comment = new Comment(findTicket(id), request.text());
        return toCommentResponse(comments.save(comment));
    }

    public List<CommentResponse> listComments(long id) {
        if (!tickets.existsById(id)) {
            throw ticketNotFound(id);
        }
        return comments.findByTicketIdOrderById(id).stream()
                .map(this::toCommentResponse)
                .toList();
    }

    private Ticket findTicket(long id) {
        return tickets.findById(id).orElseThrow(() -> ticketNotFound(id));
    }

    private ResponseStatusException ticketNotFound(long id) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket " + id + " not found");
    }

    private TicketResponse toTicketResponse(Ticket ticket) {
        return new TicketResponse(ticket.getId(), ticket.getTitle(), ticket.getDescription(),
                ticket.getStatus(), ticket.getCreatedAt());
    }

    private CommentResponse toCommentResponse(Comment comment) {
        return new CommentResponse(comment.getId(), comment.getTicket().getId(),
                comment.getText(), comment.getCreatedAt());
    }
}
