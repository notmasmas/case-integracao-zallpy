package com.branch_master.ecovolt360.ticket.presentation.controller;

import com.branch_master.ecovolt360.auth.domain.entity.User;
import com.branch_master.ecovolt360.auth.domain.repository.UserRepository;
import com.branch_master.ecovolt360.customer.domain.repository.CustomerRepository;
import com.branch_master.ecovolt360.messages.domain.repository.MessageRepository;
import com.branch_master.ecovolt360.project.domain.repository.ProjectRepository;
import com.branch_master.ecovolt360.support.domain.entity.Support;
import com.branch_master.ecovolt360.support.domain.repository.SupportRepository;
import com.branch_master.ecovolt360.ticket.application.dto.TicketFilter;
import com.branch_master.ecovolt360.ticket.application.service.TicketService;
import com.branch_master.ecovolt360.ticket.domain.entity.Ticket;
import com.branch_master.ecovolt360.ticket.domain.entity.TicketCategory;
import com.branch_master.ecovolt360.ticket.domain.entity.TicketStatus;
import com.branch_master.ecovolt360.ticket.domain.repository.TicketRepository;
import com.branch_master.ecovolt360.ticket.presentation.exception.ManagerTicketExceptionHandler;
import com.branch_master.ecovolt360.ticket.presentation.exception.TicketExceptionHandler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.aop.framework.ProxyFactory;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.validation.beanvalidation.MethodValidationInterceptor;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ManagerTicketControllerTest {

    @Mock
    private TicketRepository ticketRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Mock
    private MessageRepository messageRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SupportRepository supportRepository;

    @Mock
    private ProjectRepository projectRepository;

    private MockMvc mockMvc;

    private final UUID ticketId = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        TicketService ticketService = new TicketService(
                ticketRepository,
                customerRepository,
                messageRepository,
                userRepository,
                supportRepository,
                projectRepository
        );

        // Com @Validated na classe, o Spring MVC não valida @Min sozinho: quem valida é o proxy AOP
        // (ConstraintViolationException). O standalone não cria esse proxy, então o teste cria.
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        ProxyFactory proxyFactory = new ProxyFactory(new ManagerTicketController(ticketService));
        proxyFactory.setProxyTargetClass(true);
        proxyFactory.addAdvice(new MethodValidationInterceptor((jakarta.validation.Validator) validator));
        ManagerTicketController controller = (ManagerTicketController) proxyFactory.getProxy();

        mockMvc = MockMvcBuilders
                .standaloneSetup(controller)
                .setControllerAdvice(new ManagerTicketExceptionHandler(), new TicketExceptionHandler())
                .build();
    }

    private Ticket ticket(UUID id, UUID supportId, TicketCategory category) {
        Ticket ticket = new Ticket(UUID.randomUUID(), UUID.randomUUID(), "Inversor", "Inversor apitando");
        ticket.setId(id);
        ticket.setSupportId(supportId);
        ticket.setCategory(category);
        ticket.setStatus(TicketStatus.IN_PROGRESS);
        return ticket;
    }

    private Support support(UUID userId) {
        Support support = new Support(userId);
        support.setId(UUID.randomUUID());
        return support;
    }

    private User user(UUID id, String name) {
        User user = mock(User.class);
        when(user.getId()).thenReturn(id);
        when(user.getName()).thenReturn(name);
        return user;
    }

    @Test
    void shouldListAllTicketsWithoutFilter() throws Exception {
        UUID supportUserId = UUID.randomUUID();
        Support support = support(supportUserId);
        List<User> users = List.of(user(supportUserId, "Ana Souza"));
        when(ticketRepository.findByFilter(new TicketFilter(null, null, false))).thenReturn(List.of(
                ticket(UUID.randomUUID(), support.getId(), TicketCategory.EQUIPMENT),
                ticket(UUID.randomUUID(), null, null)
        ));
        when(supportRepository.findAll()).thenReturn(List.of(support));
        when(userRepository.findByIdIn(any())).thenReturn(users);

        mockMvc.perform(get("/manager/tickets"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].supportName").value("Ana Souza"))
                .andExpect(jsonPath("$[1].supportId").value(nullValue()))
                .andExpect(jsonPath("$[1].supportName").value(nullValue()))
                .andExpect(jsonPath("$[1].category").value(nullValue()));
    }

    @Test
    void shouldPassUnassignedAndStatusFilterToRepository() throws Exception {
        when(ticketRepository.findByFilter(new TicketFilter(TicketStatus.IN_PROGRESS, null, true)))
                .thenReturn(List.of());

        mockMvc.perform(get("/manager/tickets")
                        .param("status", "IN_PROGRESS")
                        .param("supportId", "UNASSIGNED"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void shouldRejectInvalidStatus() throws Exception {
        mockMvc.perform(get("/manager/tickets").param("status", "FOO"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_FILTER"))
                .andExpect(jsonPath("$.fieldErrors.status").exists());

        verifyNoInteractions(ticketRepository);
    }

    @Test
    void shouldRejectInvalidSupportId() throws Exception {
        mockMvc.perform(get("/manager/tickets").param("supportId", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_FILTER"))
                .andExpect(jsonPath("$.fieldErrors.supportId").exists());

        verifyNoInteractions(ticketRepository);
    }

    @Test
    void shouldReturnFilterOptions() throws Exception {
        UUID supportUserId = UUID.randomUUID();
        Support support = support(supportUserId);
        List<User> users = List.of(user(supportUserId, "Ana Souza"));
        when(supportRepository.findAll()).thenReturn(List.of(support));
        when(userRepository.findByIdIn(any())).thenReturn(users);

        mockMvc.perform(get("/manager/tickets/filter-options"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statuses.length()").value(6))
                .andExpect(jsonPath("$.supports[0].id").value(support.getId().toString()))
                .andExpect(jsonPath("$.supports[0].name").value("Ana Souza"));
    }

    @Test
    void shouldReturnTicketDetailsWithFirstPage() throws Exception {
        when(ticketRepository.findById(ticketId)).thenReturn(Optional.of(ticket(ticketId, null, null)));
        when(messageRepository.findByTicketId(ticketId)).thenReturn(List.of());

        mockMvc.perform(get("/manager/tickets/{ticketId}", ticketId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ticketId.toString()))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.messages").isArray())
                .andExpect(jsonPath("$.supportName").value(nullValue()));
    }

    @Test
    void shouldReturnMessagesPage() throws Exception {
        when(ticketRepository.findById(ticketId)).thenReturn(Optional.of(ticket(ticketId, null, null)));
        when(messageRepository.findByTicketId(ticketId)).thenReturn(List.of());

        mockMvc.perform(get("/manager/tickets/{ticketId}/messages", ticketId).param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page").value(1))
                .andExpect(jsonPath("$.messages.length()").value(0));
    }

    @Test
    void shouldReturnNotFoundWhenTicketDoesNotExist() throws Exception {
        when(ticketRepository.findById(ticketId)).thenReturn(Optional.empty());

        mockMvc.perform(get("/manager/tickets/{ticketId}", ticketId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TICKET_NOT_FOUND"));
    }

    @Test
    void shouldRejectTicketIdThatIsNotUuid() throws Exception {
        mockMvc.perform(get("/manager/tickets/{ticketId}", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"))
                .andExpect(jsonPath("$.fieldErrors.ticketId").exists());

        verifyNoInteractions(ticketRepository);
    }

    @Test
    void shouldRejectNegativeMessagesPage() throws Exception {
        mockMvc.perform(get("/manager/tickets/{ticketId}/messages", ticketId).param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));

        verifyNoInteractions(ticketRepository);
    }

    @Test
    void shouldRejectNegativeDetailsPage() throws Exception {
        mockMvc.perform(get("/manager/tickets/{ticketId}", ticketId).param("page", "-1"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_PARAMETER"));

        verifyNoInteractions(ticketRepository);
    }

    @Test
    void shouldReturnApiErrorWithoutInternalDetailsOnUnexpectedFailure() throws Exception {
        when(ticketRepository.findByFilter(any())).thenThrow(new RuntimeException("detalhe interno"));

        mockMvc.perform(get("/manager/tickets"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.code").value("INTERNAL_ERROR"))
                .andExpect(jsonPath("$.message").value(not(containsString("detalhe interno"))));
    }
}
