package com.branch_master.ecovolt360.ticket.presentation.controller;

import com.branch_master.ecovolt360.messages.application.dto.MessagePageDTO;
import com.branch_master.ecovolt360.ticket.application.dto.TicketDetailsDTO;
import com.branch_master.ecovolt360.ticket.application.dto.TicketFilter;
import com.branch_master.ecovolt360.ticket.application.dto.TicketFilterOptionsDTO;
import com.branch_master.ecovolt360.ticket.application.dto.TicketSummaryDTO;
import com.branch_master.ecovolt360.ticket.application.service.TicketService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * Consulta de chamados pelo gerente (SCRUM-82). Somente leitura: não há rota de escrita aqui.
 */
@RestController
@RequestMapping("/manager/tickets")
@Validated
@SecurityRequirement(name = "bearer-key")
public class ManagerTicketController {

    private final TicketService ticketService;

    public ManagerTicketController(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @GetMapping
    public ResponseEntity<List<TicketSummaryDTO>> listTickets(@RequestParam(required = false) String status,
                                                              @RequestParam(required = false) String supportId) {
        return ResponseEntity.ok(ticketService.listManagerTickets(TicketFilter.of(status, supportId)));
    }

    @GetMapping("/filter-options")
    public ResponseEntity<TicketFilterOptionsDTO> listFilterOptions() {
        return ResponseEntity.ok(ticketService.listFilterOptions());
    }

    @GetMapping("/{ticketId}")
    public ResponseEntity<TicketDetailsDTO> getTicket(@PathVariable UUID ticketId,
                                                      @RequestParam(defaultValue = "0") @Min(0) int page) {
        return ResponseEntity.ok(ticketService.getManagerTicket(ticketId, page));
    }

    @GetMapping("/{ticketId}/messages")
    public ResponseEntity<MessagePageDTO> listMessages(@PathVariable UUID ticketId,
                                                       @RequestParam(defaultValue = "0") @Min(0) int page) {
        return ResponseEntity.ok(ticketService.listSupportMessages(ticketId, page));
    }
}
