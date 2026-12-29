package com.branch_master.ecovolt360.ticket.application.service;

import com.branch_master.ecovolt360.auth.application.exception.ForbiddenException;
import com.branch_master.ecovolt360.auth.domain.entity.Role;
import com.branch_master.ecovolt360.auth.domain.entity.User;
import com.branch_master.ecovolt360.auth.domain.repository.UserRepository;
import com.branch_master.ecovolt360.customer.domain.entity.Customer;
import com.branch_master.ecovolt360.customer.domain.repository.CustomerRepository;
import com.branch_master.ecovolt360.messages.application.dto.MessageDTO;
import com.branch_master.ecovolt360.messages.application.dto.MessagePageDTO;
import com.branch_master.ecovolt360.messages.domain.entity.Message;
import com.branch_master.ecovolt360.messages.domain.repository.MessageRepository;
import com.branch_master.ecovolt360.project.application.exception.ProjectNotFoundException;
import com.branch_master.ecovolt360.project.domain.repository.ProjectRepository;
import com.branch_master.ecovolt360.support.domain.entity.Support;
import com.branch_master.ecovolt360.support.domain.repository.SupportRepository;
import com.branch_master.ecovolt360.ticket.application.dto.*;
import com.branch_master.ecovolt360.ticket.application.exception.TicketAlreadyAssignedException;
import com.branch_master.ecovolt360.ticket.application.exception.TicketAlreadyClosedException;
import com.branch_master.ecovolt360.ticket.application.exception.TicketAlreadyEvaluatedException;
import com.branch_master.ecovolt360.ticket.application.exception.TicketClosedException;
import com.branch_master.ecovolt360.ticket.application.exception.TicketNotEvaluatedException;
import com.branch_master.ecovolt360.ticket.application.exception.TicketNotFoundException;
import com.branch_master.ecovolt360.ticket.domain.entity.Ticket;
import com.branch_master.ecovolt360.ticket.domain.entity.TicketStatus;
import com.branch_master.ecovolt360.ticket.domain.repository.TicketRepository;
import jakarta.validation.Valid;
import org.springframework.transaction.annotation.Transactional;

import java.text.Collator;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

public class TicketService {

    private static final int MESSAGE_PAGE_SIZE = 4;

    private final TicketRepository ticketRepository;
    private final CustomerRepository customerRepository;
    private final MessageRepository messageRepository;
    private final UserRepository userRepository;
    private final SupportRepository supportRepository;
    private final ProjectRepository projectRepository;

    public TicketService(
            TicketRepository ticketRepository,
            CustomerRepository customerRepository,
            MessageRepository messageRepository,
            UserRepository userRepository,
            SupportRepository supportRepository,
            ProjectRepository projectRepository
    ) {
        this.ticketRepository = ticketRepository;
        this.customerRepository = customerRepository;
        this.messageRepository = messageRepository;
        this.userRepository = userRepository;
        this.supportRepository = supportRepository;
        this.projectRepository = projectRepository;
    }

    public TicketDetailsDTO processTicket(UUID userId, TicketBodyDTO ticketDTO) {
        Customer customer = findCustomer(userId);
        if (!projectRepository.existsByIdAndCustomerId(ticketDTO.projectId(), customer.getId())) {
            throw new ProjectNotFoundException();
        }
        Ticket newTicket = ticketRepository.save(new Ticket(
                customer.getId(),
                ticketDTO.projectId(),
                ticketDTO.title(),
                ticketDTO.description()
        ));
        return toDetails(newTicket, pageMessages(List.of(), 0));
    }

    // Fila do suporte (/support/tickets/all): os chamados dele e os sem responsável (SCRUM-216).
    public List<TicketSummaryDTO> listAvailableSupportTickets(UUID userId) {
        Support support = findSupport(userId);
        return ticketRepository.findVisibleToSupport(support.getId()).stream()
                .map(ticket -> new TicketSummaryDTO(ticket, supportName(ticket)))
                .toList();
    }

    public List<TicketSummaryDTO> listCustomerTickets(UUID userId) {
        Customer customer = findCustomer(userId);
        return ticketRepository.findByCustomerId(customer.getId()).stream()
                .map(ticket -> new TicketSummaryDTO(ticket, supportName(ticket)))
                .toList();
    }

    public List<TicketSummaryDTO> listSupportTickets(UUID userId) {
        Support support = findSupport(userId);
        return ticketRepository.findBySupportId(support.getId()).stream()
                .map(ticket -> new TicketSummaryDTO(ticket, supportName(ticket)))
                .toList();
    }

    public TicketDetailsDTO getCustomerTicket(UUID userId, UUID ticketId, int page) {
        Customer customer = findCustomer(userId);
        Ticket ticket = findCustomerTicket(ticketId, customer.getId());
        return toDetails(ticket, pageMessages(messageRepository.findByTicketId(ticket.getId()), page));
    }

    public MessagePageDTO listCustomerMessages(UUID userId, UUID ticketId, int page) {
        Customer customer = findCustomer(userId);
        Ticket ticket = findCustomerTicket(ticketId, customer.getId());
        return pageMessages(messageRepository.findByTicketId(ticket.getId()), page);
    }

    // Chamado de outro suporte responde 404, como as demais rotas com dono (SCRUM-216).
    public MessagePageDTO listSupportMessages(UUID userId, UUID ticketId, int page) {
        Support support = findSupport(userId);
        Ticket ticket = ticketRepository.findByIdVisibleToSupport(ticketId, support.getId())
                .orElseThrow(TicketNotFoundException::new);
        return pageMessages(messageRepository.findByTicketId(ticket.getId()), page);
    }

    // Gerente lê as mensagens de qualquer chamado.
    @Transactional(readOnly = true)
    public MessagePageDTO listManagerMessages(UUID ticketId, int page) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(TicketNotFoundException::new);
        return pageMessages(messageRepository.findByTicketId(ticket.getId()), page);
    }

    @Transactional(readOnly = true)
    public List<TicketSummaryDTO> listManagerTickets(TicketFilter filter) {
        List<Ticket> tickets = ticketRepository.findByFilter(filter);
        if (tickets.isEmpty()) {
            return List.of();
        }
        Map<UUID, String> supportNames = supportNamesById();
        return tickets.stream()
                .map(ticket -> new TicketSummaryDTO(
                        ticket,
                        ticket.getSupportId() == null ? null : supportNames.get(ticket.getSupportId())
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public TicketDetailsDTO getManagerTicket(UUID ticketId, int page) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(TicketNotFoundException::new);
        MessagePageDTO messagePage = pageMessages(messageRepository.findByTicketId(ticket.getId()), page);
        return new TicketDetailsDTO(
                ticket,
                nullableSupportName(ticket),
                messagePage.messages(),
                messagePage.page(),
                messagePage.totalPages(),
                messagePage.totalMessages()
        );
    }

    @Transactional(readOnly = true)
    public TicketFilterOptionsDTO listFilterOptions() {
        Collator collator = Collator.getInstance(Locale.of("pt", "BR"));
        collator.setStrength(Collator.PRIMARY);

        List<SupportOptionDTO> supports = supportNamesById().entrySet().stream()
                .map(entry -> new SupportOptionDTO(entry.getKey(), entry.getValue()))
                .sorted(Comparator.comparing(SupportOptionDTO::name, Comparator.nullsLast(collator)))
                .toList();
        return new TicketFilterOptionsDTO(List.of(TicketStatus.values()), supports);
    }

    @Transactional
    public TicketDetailsDTO evaluateTicket(UUID userId, UUID ticketId, TicketBodyEvaluateDTO ticketBodyEvaluateDTO) {
        Customer customer = findCustomer(userId);
        Ticket current = findCustomerTicket(ticketId, customer.getId());
        if (current.getStatus() != TicketStatus.CLOSED && current.getStatus() != TicketStatus.RESOLVED) {
            throw new TicketNotEvaluatedException();
        }
        if (current.isEvaluated()) {
            throw new TicketAlreadyEvaluatedException();
        }
        int updated = ticketRepository.updateEvaluation(
                ticketId,
                customer.getId(),
                ticketBodyEvaluateDTO.evaluation(),
                ticketBodyEvaluateDTO.comment(),
                ZonedDateTime.now(ZoneId.of("America/Sao_Paulo"))
        );
        if (updated == 0) {
            Ticket latest = findCustomerTicket(ticketId, customer.getId());
            if (latest.isEvaluated()) {
                throw new TicketAlreadyEvaluatedException();
            }
            throw new TicketNotEvaluatedException();
        }
        Ticket ticket = findCustomerTicket(ticketId, customer.getId());
        return toDetails(ticket, pageMessages(messageRepository.findByTicketId(ticket.getId()), 0));
    }

    @Transactional
    public TicketDetailsDTO updateStatus(UUID userId, UUID ticketId, TicketBodyStatusDTO ticketBodyStatusDTO) {
        Support support = findSupport(userId);
        Ticket current = findSupportTicket(ticketId, support.getId());
        if (current.getStatus() == TicketStatus.CLOSED) {
            throw new TicketAlreadyClosedException();
        }
        int updated = ticketRepository.updateStatus(
                ticketId,
                ticketBodyStatusDTO.status(),
                ZonedDateTime.now(ZoneId.of("America/Sao_Paulo")),
                support.getId()
        );
        if (updated == 0) {
            Ticket latest = findSupportTicket(ticketId, support.getId());
            if (latest.getStatus() == TicketStatus.CLOSED) {
                throw new TicketAlreadyClosedException();
            }
            throw new TicketNotFoundException();
        }
        Ticket ticket = findSupportTicket(ticketId, support.getId());
        return toDetails(ticket, pageMessages(messageRepository.findByTicketId(ticket.getId()), 0));
    }

    @Transactional
    public TicketDetailsDTO resumeAfterCustomerReply(UUID userId, UUID ticketId) {
        Customer customer = findCustomer(userId);
        Ticket current = findCustomerTicket(ticketId, customer.getId());
        if (current.getStatus() == TicketStatus.WAITING_CUSTOMER) {
            ticketRepository.resumeAfterCustomerReply(
                    ticketId,
                    customer.getId(),
                    ZonedDateTime.now(ZoneId.of("America/Sao_Paulo"))
            );
            current = findCustomerTicket(ticketId, customer.getId());
        }
        return toDetails(current, pageMessages(messageRepository.findByTicketId(current.getId()), 0));
    }

    public TicketDetailsDTO updateCategory(UUID ticketId, @Valid TicketBodyCategoryDTO ticketBodyCategoryDTO) {
        int updated = ticketRepository.updateCategory(
                ticketId,
                ticketBodyCategoryDTO.category(),
                ZonedDateTime.now(ZoneId.of("America/Sao_Paulo"))
        );

        if (updated == 0) {
            throw new TicketNotFoundException();
        }
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(TicketNotFoundException::new);

        return toDetails(ticket, pageMessages(messageRepository.findByTicketId(ticket.getId()), 0));
    }

    private MessagePageDTO pageMessages(List<Message> messages, int page) {
        int totalMessages = messages.size();
        int totalPages = totalMessages == 0 ? 0 : (totalMessages + MESSAGE_PAGE_SIZE - 1) / MESSAGE_PAGE_SIZE;
        int end = totalMessages - page * MESSAGE_PAGE_SIZE;
        if (end <= 0) {
            return new MessagePageDTO(List.of(), page, totalPages, totalMessages);
        }
        int start = Math.max(0, end - MESSAGE_PAGE_SIZE);
        return new MessagePageDTO(toMessageDTOs(messages.subList(start, end)), page, totalPages, totalMessages);
    }

    private TicketDetailsDTO toDetails(Ticket ticket, MessagePageDTO messagePage) {
        return new TicketDetailsDTO(
                ticket,
                supportName(ticket),
                messagePage.messages(),
                messagePage.page(),
                messagePage.totalPages(),
                messagePage.totalMessages()
        );
    }

    private String supportName(Ticket ticket) {
        if (ticket.getSupportId() == null) {
            return "";
        }
        return supportRepository.findById(ticket.getSupportId())
                .map(support -> userRepository.findByIdIn(List.of(support.getUserId())))
                .filter(users -> !users.isEmpty())
                .map(users -> users.getFirst().getName())
                .orElse("");
    }

    // Rotas do gerente: sem responsável (ou suporte sem usuário) vira null, não "" (D1).
    private String nullableSupportName(Ticket ticket) {
        if (ticket.getSupportId() == null) {
            return null;
        }
        return supportRepository.findById(ticket.getSupportId())
                .map(support -> userRepository.findByIdIn(List.of(support.getUserId())))
                .filter(users -> !users.isEmpty())
                .map(users -> users.getFirst().getName())
                .orElse(null);
    }

    // Nome de todos os suportes em duas consultas (D11). Suporte sem usuário fica com valor null (A2).
    private Map<UUID, String> supportNamesById() {
        List<Support> supports = supportRepository.findAll();
        Map<UUID, String> namesBySupportId = new HashMap<>();
        if (supports.isEmpty()) {
            return namesBySupportId;
        }
        List<UUID> userIds = supports.stream()
                .map(Support::getUserId)
                .filter(Objects::nonNull)
                .distinct()
                .toList();
        Map<UUID, String> namesByUserId = new HashMap<>();
        if (!userIds.isEmpty()) {
            userRepository.findByIdIn(userIds).forEach(user -> namesByUserId.put(user.getId(), user.getName()));
        }
        supports.forEach(support -> namesBySupportId.put(support.getId(), namesByUserId.get(support.getUserId())));
        return namesBySupportId;
    }

    private Ticket findCustomerTicket(UUID ticketId, UUID customerId) {
        return ticketRepository.findByIdAndCustomerId(ticketId, customerId)
                .orElseThrow(TicketNotFoundException::new);
    }

    private Ticket findSupportTicket(UUID ticketId, UUID supportId) {
        return ticketRepository.findByIdAndSupportId(ticketId, supportId)
                .orElseThrow(TicketNotFoundException::new);
    }

    private List<MessageDTO> toMessageDTOs(List<Message> messages) {
        if (messages.isEmpty()) {
            return List.of();
        }

        List<UUID> senderIds = messages.stream()
                .map(Message::getSenderUserId)
                .distinct()
                .toList();
        Map<UUID, Role> rolesByUserId = userRepository.findByIdIn(senderIds).stream()
                .collect(Collectors.toMap(User::getId, User::getRole));

        return messages.stream()
                .map(message -> new MessageDTO(message, rolesByUserId.get(message.getSenderUserId())))
                .toList();
    }

    private Customer findCustomer(UUID userId) {
        return customerRepository.findByUserId(userId)
                .orElseThrow(ForbiddenException::new);
    }

    private Support findSupport(UUID userId) {
        return supportRepository.findByUserId(userId)
                .orElseThrow(ForbiddenException::new);
    }

    @Transactional
    public TicketDetailsDTO assignTicket(
            UUID userId,
            UUID ticketId,
            TicketBodyAssignDTO dto
    ) {
        Support support = findSupport(userId);
        ZonedDateTime now = ZonedDateTime.now(ZoneId.of("America/Sao_Paulo"));
        int updated = ticketRepository.assign(ticketId, support.getId(), dto.category(), now);
        if (updated == 0) {
            Ticket latest = ticketRepository.findById(ticketId)
                    .orElseThrow(TicketNotFoundException::new);
            if (latest.getStatus() == TicketStatus.RESOLVED || latest.getStatus() == TicketStatus.CLOSED) {
                throw new TicketClosedException();
            }
            throw new TicketAlreadyAssignedException();
        }
        Ticket ticket = findSupportTicket(ticketId, support.getId());
        return toDetails(ticket, pageMessages(messageRepository.findByTicketId(ticket.getId()), 0));
    }
}
