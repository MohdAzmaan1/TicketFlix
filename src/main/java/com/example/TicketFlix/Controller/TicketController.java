package com.example.TicketFlix.controller;

import com.example.TicketFlix.entrydtos.DeleteTicketEntryDTO;
import com.example.TicketFlix.entrydtos.TicketEntryDTO;
import com.example.TicketFlix.response.ApiResponse;
import com.example.TicketFlix.response.TicketResponseDTO;
import com.example.TicketFlix.response.ResponseFactory;
import com.example.TicketFlix.service.TicketService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.servlet.http.HttpServletRequest;
import java.util.Collections;
import java.util.List;

@RestController
@RequestMapping("/tickets")
@RequiredArgsConstructor
public class TicketController {

    private final TicketService ticketService;

    @PostMapping("/book")
    public ResponseEntity<ApiResponse<Void>> addTicket(@RequestBody TicketEntryDTO ticketEntryDTO,
            HttpServletRequest request) throws Exception {
        String response = ticketService.addTicket(ticketEntryDTO);
        ApiResponse<Void> body = ResponseFactory.ack(response, request);
        return new ResponseEntity<>(body, HttpStatus.ACCEPTED);
    }

    @DeleteMapping("/cancel-ticket")
    public ResponseEntity<ApiResponse<Void>> cancelTicket(@RequestBody DeleteTicketEntryDTO deleteTicketEntryDto,
            HttpServletRequest request) throws Exception {
        String response = ticketService.cancelTicket(deleteTicketEntryDto);
        ApiResponse<Void> body = ResponseFactory.ack(response, request);
        return new ResponseEntity<>(body, HttpStatus.ACCEPTED);
    }

    @GetMapping("/get-all")
    public ResponseEntity<ApiResponse<List<TicketResponseDTO>>> getAllTickets(HttpServletRequest request)
            throws Exception {
        List<TicketResponseDTO> tickets = ticketService.getAllTickets();
        return new ResponseEntity<>(ResponseFactory.success(tickets, "Tickets fetched successfully", request),
                HttpStatus.OK);
    }

    @GetMapping("/get/{ticketId}")
    public ResponseEntity<ApiResponse<TicketResponseDTO>> getTicketById(@PathVariable int ticketId,
            HttpServletRequest request) throws Exception {
        TicketResponseDTO ticket = ticketService.getTicketById(ticketId);
        return new ResponseEntity<>(ResponseFactory.success(ticket, "Ticket fetched successfully", request),
                HttpStatus.OK);
    }

    @GetMapping("/get-by-ticket-id/{ticketId}")
    public ResponseEntity<ApiResponse<TicketResponseDTO>> getTicketByTicketId(@PathVariable String ticketId,
            HttpServletRequest request) throws Exception {
        TicketResponseDTO ticket = ticketService.getTicketById(Integer.parseInt(ticketId));
        return new ResponseEntity<>(ResponseFactory.success(ticket, "Ticket fetched successfully", request),
                HttpStatus.OK);
    }

    @GetMapping("/get-by-user/{userId}")
    public ResponseEntity<ApiResponse<List<TicketResponseDTO>>> getTicketsByUser(@PathVariable int userId,
            HttpServletRequest request) throws Exception {
        List<TicketResponseDTO> tickets = ticketService.getTicketsByUser(userId);
        return new ResponseEntity<>(ResponseFactory.success(tickets, "Tickets fetched successfully", request),
                HttpStatus.OK);
    }

    @GetMapping("/get-by-show/{showId}")
    public ResponseEntity<ApiResponse<List<TicketResponseDTO>>> getTicketsByShow(@PathVariable int showId,
            HttpServletRequest request) throws Exception {
        List<TicketResponseDTO> tickets = ticketService.getTicketsByShow(showId);
        return new ResponseEntity<>(ResponseFactory.success(tickets, "Tickets fetched successfully", request),
                HttpStatus.OK);
    }
}
