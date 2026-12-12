package com.example.helpdesk.controller;

import com.example.helpdesk.dto.CommentResponse;
import com.example.helpdesk.dto.CreateCommentRequest;
import com.example.helpdesk.dto.CreateTicketRequest;
import com.example.helpdesk.dto.TicketResponse;
import com.example.helpdesk.dto.UpdateStatusRequest;
import com.example.helpdesk.service.TicketService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/tickets")
public class TicketController {
    private final TicketService service;

    public TicketController(TicketService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TicketResponse createTicket(@Valid @RequestBody CreateTicketRequest request) {
        return service.createTicket(request);
    }

    @GetMapping
    public List<TicketResponse> listTickets() {
        return service.listTickets();
    }

    @GetMapping("/{id}")
    public TicketResponse getTicket(@PathVariable @Positive long id) {
        return service.getTicket(id);
    }

    @PutMapping("/{id}/status")
    public TicketResponse updateStatus(@PathVariable @Positive long id, @Valid @RequestBody UpdateStatusRequest request) {
        return service.updateStatus(id, request);
    }

    @PostMapping("/{id}/comments")
    @ResponseStatus(HttpStatus.CREATED)
    public CommentResponse addComment(@PathVariable @Positive long id, @Valid @RequestBody CreateCommentRequest request) {
        return service.addComment(id, request);
    }

    @GetMapping("/{id}/comments")
    public List<CommentResponse> listComments(@PathVariable @Positive long id) {
        return service.listComments(id);
    }
}
