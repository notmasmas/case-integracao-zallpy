import { Box } from "@chakra-ui/react";
import { useEffect, useId, useRef, useState } from "react";
import "./TicketDetailsModal.css";
import { MdClose } from "react-icons/md";
import TicketStatusBadge from "../TicketStatusBadge";
import { FiChevronLeft, FiChevronRight, FiSend } from "react-icons/fi";
import { FaRegStar, FaStar } from "react-icons/fa";
import CategoryDropdown from "./CategoryDropdown";
import StatusDropdown from "./StatusDropdown";
import {
  categoryLabel,
  assignTicket,
  getManagerTicket,
  getTicketMessages,
  isTicketNotFoundError,
  resumeTicketAfterCustomerReply,
  sendSupportTicketMessage,
  sendTicketMessage,
  updateTicketStatus,
  type CustomerTicket,
  type ManagerTicketDetails,
  type TicketCategory,
  type TicketMessage,
  type TicketMessagesPage,
} from "../../api/tickets";
import { useAuth } from "../../context/AuthContext";
import UserComment from "./UserComment/UserComment";
import type { TicketStatus } from "../../models/ticketStatus";
import { toaster } from "../ui/toaster";

type TicketDetailsModalProps = {
  ticket: CustomerTicket | null;
  onClose: () => void;
  onTicketUpdated?: (ticket: CustomerTicket) => void;
  // Somente leitura (gerente): busca os dados em /manager/tickets, não mostra
  // dropdowns nem o envio de mensagens e não dispara nenhuma chamada de escrita.
  readOnly?: boolean;
  // Chamado no modo readOnly quando a API responde 404 para o chamado.
  onTicketUnavailable?: () => void;
};

const STAR_COUNT = 5;

function TicketDetailsModal({
  ticket,
  onClose,
  onTicketUpdated,
  readOnly = false,
  onTicketUnavailable,
}: TicketDetailsModalProps) {
  const { session } = useAuth();
  const ticketId = ticket?.id;
  const titleId = useId();
  const dialogRef = useRef<HTMLDivElement>(null);
  const onCloseRef = useRef(onClose);
  const onTicketUnavailableRef = useRef(onTicketUnavailable);
  const [managerDetails, setManagerDetails] = useState<ManagerTicketDetails | null>(null);
  const [isUnavailable, setIsUnavailable] = useState(false);
  const [messages, setMessages] = useState<TicketMessage[]>([]);
  const [messagesLoading, setMessagesLoading] = useState(false);
  const [messagesError, setMessagesError] = useState<string | null>(null);
  const [page, setPage] = useState(0);
  const [totalPages, setTotalPages] = useState(0);
  const [totalMessages, setTotalMessages] = useState(0);
  const [inputError, setInputError] = useState<string | null>(null);
  const [reloadKey, setReloadKey] = useState(0);
  const [activeTicketId, setActiveTicketId] = useState(ticketId);
  const [selectedCategory, setSelectedCategory] = useState<TicketCategory | null>(ticket?.category ?? null);
  const [selectedStatus, setSelectedStatus] = useState<TicketStatus>(ticket?.status ?? "pending");
  const [assignedSupportName, setAssignedSupportName] = useState(ticket?.supportName ?? "");
  const [isAssigning, setIsAssigning] = useState(false);
  const [isUpdatingStatus, setIsUpdatingStatus] = useState(false);

  if (ticketId !== activeTicketId) {
    setActiveTicketId(ticketId);
    setPage(0);
    setMessages([]);
    setTotalPages(0);
    setTotalMessages(0);
    setMessagesError(null);
    setInputError(null);
    setSelectedCategory(ticket?.category ?? null);
    setSelectedStatus(ticket?.status ?? "pending");
    setAssignedSupportName(ticket?.supportName ?? "");
    setIsAssigning(false);
    setIsUpdatingStatus(false);
    setManagerDetails(null);
    setIsUnavailable(false);
  }

  useEffect(() => {
    onCloseRef.current = onClose;
    onTicketUnavailableRef.current = onTicketUnavailable;
  });

  useEffect(() => {
    if (!ticketId) {
      return;
    }

    dialogRef.current?.focus();

    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape") {
        onCloseRef.current();
      }
    }

    document.addEventListener("keydown", handleKeyDown);
    return () => document.removeEventListener("keydown", handleKeyDown);
  }, [ticketId]);

  useEffect(() => {
    if (!ticketId) {
      setMessagesLoading(false);
      return;
    }

    let active = true;
    setMessagesLoading(true);
    setMessagesError(null);

    // No modo readOnly a página 0 vem com os detalhes atualizados do chamado
    // (GET /manager/tickets/{id}); as seguintes vêm do endpoint de mensagens.
    let request: Promise<TicketMessagesPage>;
    if (readOnly && page === 0) {
      request = getManagerTicket(ticketId, 0).then((details) => {
        if (active) {
          setManagerDetails(details);
        }
        return details.messagesPage;
      });
    } else if (readOnly) {
      request = getTicketMessages(ticketId, page, "MANAGER");
    } else {
      request = getTicketMessages(
        ticketId,
        page,
        session?.role === "SUPPORT" ? "SUPPORT" : "CUSTOMER",
      );
    }

    request
      .then((data) => {
        if (active) {
          setMessages(data.messages);
          setTotalPages(data.totalPages);
          setTotalMessages(data.totalMessages);
        }
      })
      .catch((error: unknown) => {
        if (!active) {
          return;
        }
        setMessages([]);
        if (readOnly && isTicketNotFoundError(error)) {
          setIsUnavailable(true);
          onTicketUnavailableRef.current?.();
          return;
        }
        setMessagesError("Não foi possível carregar as respostas.");
      })
      .finally(() => {
        if (active) {
          setMessagesLoading(false);
        }
      });

    return () => {
      active = false;
    };
  }, [ticketId, page, reloadKey, session?.role, readOnly]);

  if (!ticket) {
    return null;
  }

  function renderMessages() {
    return (
      <Box className="client-ticket-modal__client-comments__section">
        <h3>Respostas ({totalMessages})</h3>
        {messagesLoading && <p>Carregando respostas...</p>}
        {!messagesLoading && messagesError && <p>{messagesError}</p>}
        {!messagesLoading && !messagesError && messages.length === 0 && (
          <p>Nenhuma resposta para este chamado.</p>
        )}
        {!messagesLoading &&
          !messagesError &&
          messages.map((message) => (
            <UserComment key={message.id} message={message} />
          ))}
        {totalPages > 1 && (
          <Box className="client-ticket-modal__pagination">
            <button
              type="button"
              aria-label="Mensagens mais recentes"
              disabled={messagesLoading || page === 0}
              onClick={() => setPage((current) => current - 1)}
            >
              <FiChevronLeft aria-hidden="true" />
            </button>
            <span>
              {page + 1} / {totalPages}
            </span>
            <button
              type="button"
              aria-label="Mensagens mais antigas"
              disabled={messagesLoading || page >= totalPages - 1}
              onClick={() => setPage((current) => current + 1)}
            >
              <FiChevronRight aria-hidden="true" />
            </button>
          </Box>
        )}
      </Box>
    );
  }

  const closeButton = (
    <button type="button" aria-label="Fechar" onClick={onClose}>
      <MdClose aria-hidden="true" />
    </button>
  );

  if (readOnly) {
    const shownTicket = managerDetails?.ticket ?? ticket;
    return (
      <Box
        ref={dialogRef}
        className="client-ticket-modal"
        role="dialog"
        aria-modal="true"
        aria-labelledby={titleId}
        tabIndex={-1}
      >
        <Box className="client-ticket-modal__header">
          <Box className="client-ticket-modal__title">
            <h3 id={titleId}>{shownTicket.title}</h3>
            {closeButton}
          </Box>
        </Box>
        {isUnavailable ? (
          <Box className="client-ticket-modal__main">
            <p className="client-ticket-modal__unavailable" role="alert">
              Este chamado não está mais disponível para consulta.
            </p>
          </Box>
        ) : (
          <Box className="client-ticket-modal__main">
            <Box className="client-ticket-modal__informations">
              <Box className="client-ticket-modal__informations__item1">
                <span>
                  Chamado {shownTicket.id} • Aberto em {shownTicket.createdAt}
                  {managerDetails ? ` • Atualizado em ${managerDetails.updatedAt}` : ""}
                </span>
              </Box>
              <Box className="client-ticket-modal__informations__item2">
                <Box className="client-ticket-modal__informations__item2__details">
                  <h3>Atendente responsável:</h3>
                  <span>{shownTicket.supportName}</span>
                </Box>
                <Box className="client-ticket-modal__informations__item2__details">
                  <h3>Categoria:</h3>
                  <span>{categoryLabel(shownTicket.category)}</span>
                </Box>
              </Box>
              <TicketStatusBadge status={shownTicket.status} />
            </Box>
            <Box className="client-ticket-modal__client-description">
              <h3>Descrição do problema pelo cliente</h3>
              <Box className="client-ticket-modal__client-description__text">
                <p>{shownTicket.description}</p>
              </Box>
            </Box>
            {shownTicket.isEvaluated && (
              <Box className="client-ticket-modal__evaluation">
                <h3>Avaliação do cliente</h3>
                <Box className="client-ticket-modal__client-description__text">
                  <Box
                    className="client-ticket-modal__evaluation__stars"
                    role="img"
                    aria-label={`Avaliado com ${shownTicket.evaluate ?? 0} de ${STAR_COUNT} estrelas`}
                  >
                    {Array.from({ length: STAR_COUNT }, (_, index) => {
                      const filled = index < (shownTicket.evaluate ?? 0);
                      const Icon = filled ? FaStar : FaRegStar;
                      return (
                        <Icon
                          key={index}
                          aria-hidden="true"
                          className={
                            filled
                              ? "client-ticket-modal__evaluation__star client-ticket-modal__evaluation__star--filled"
                              : "client-ticket-modal__evaluation__star"
                          }
                        />
                      );
                    })}
                  </Box>
                  <p>{shownTicket.evaluateComment?.trim() || "Sem comentário"}</p>
                </Box>
              </Box>
            )}
            {renderMessages()}
          </Box>
        )}
      </Box>
    );
  }

  const hasAssignedSupport =
    assignedSupportName.trim() !== "" && assignedSupportName !== "Não atribuído";
  const isAssignedToAnotherSupport =
    session?.role === "SUPPORT" &&
    hasAssignedSupport &&
    (ticket.isAssignedToCurrentSupport === undefined
      ? assignedSupportName !== session.name
      : !ticket.isAssignedToCurrentSupport);
  const canEditAsSupport =
    session?.role === "SUPPORT" && !isAssignedToAnotherSupport;
  const canChangeCategory =
    canEditAsSupport &&
    ticket.status !== "resolved" &&
    ticket.status !== "closed";
  const canReply =
    session?.role === "CUSTOMER" ||
    (session?.role === "SUPPORT" &&
      hasAssignedSupport &&
      !isAssignedToAnotherSupport);

  function verifyMessageContentLength(content: string): boolean {

    const buttonElement = document.querySelector<HTMLButtonElement>(
      ".client-ticket-modal__send-button"
    );
    if (buttonElement) {
      buttonElement.disabled = content.length > 150 || content.trim().length === 0;
    }

    if (content.length > 150) {
      setInputError("O conteúdo da mensagem não pode exceder 150 caracteres.");
      return false;
    }
    else if (content.trim().length === 0) {
      setInputError("O conteúdo da mensagem não pode estar vazio.");
      return false; 
    }
    setInputError(null);
    return true;  
  }

  function handleSendMessage() {
    const inputElement = document.querySelector<HTMLInputElement>(
      ".client-ticket-modal__send-input"
    );
    if (!inputElement || !ticketId) {
      return;
    }

    const content = inputElement.value.trim();

    if (!verifyMessageContentLength(content)) {
      return;
    }

    const sendMessage =
      session?.role === "SUPPORT" ? sendSupportTicketMessage : sendTicketMessage;
    sendMessage(ticketId, content)
      .then(async () => {
        inputElement.value = "";
        setInputError(null);
        setPage(0);
        setReloadKey((current) => current + 1);

        if (
          session?.role === "CUSTOMER" &&
          ticket.status === "waiting_customer"
        ) {
          const updatedStatus = await resumeTicketAfterCustomerReply(ticketId);
          setSelectedStatus(updatedStatus);
          onTicketUpdated?.({ ...ticket, status: updatedStatus });
        }
      })
      .catch(() => {
        setMessagesError("Não foi possível enviar ou atualizar as respostas.");
      });
  }

  async function handleCategoryChange(category: TicketCategory | null) {
    if (!ticketId || !category || isAssigning) {
      setSelectedCategory(ticket?.category ?? null);
      return;
    }

    setSelectedCategory(category);
    setIsAssigning(true);
    try {
      const assignment = await assignTicket(ticketId, category);
      const supportName = assignment.supportName.trim()
        ? assignment.supportName
        : "Não atribuído";
      const updatedTicket = {
        ...ticket,
        category: assignment.category,
        supportName,
        isAssignedToCurrentSupport: true,
      };
      setSelectedCategory(assignment.category);
      setAssignedSupportName(supportName);
      onTicketUpdated?.(updatedTicket);
    } catch {
      setSelectedCategory(ticket.category);
      toaster.create({
        type: "error",
        title: "Não foi possível atribuir o chamado ou atualizar a categoria",
        description: "Tente novamente.",
      });
    } finally {
      setIsAssigning(false);
    }
  }

  async function handleStatusChange(status: TicketStatus) {
    setSelectedStatus(status);
    if (!ticketId || isUpdatingStatus) {
      return;
    }

    setIsUpdatingStatus(true);
    try {
      const updatedStatus = await updateTicketStatus(ticketId, status);
      setSelectedStatus(updatedStatus);
      onTicketUpdated?.({ ...ticket, status: updatedStatus });
    } catch {
      setSelectedStatus(ticket.status);
      toaster.create({
        type: "error",
        title: "Não foi possível atualizar o status",
        description: "Tente novamente.",
      });
    } finally {
      setIsUpdatingStatus(false);
    }
  }

  return (
    <Box
      ref={dialogRef}
      className="client-ticket-modal"
      role="dialog"
      aria-modal="true"
      aria-labelledby={titleId}
      tabIndex={-1}
    >
      <Box className="client-ticket-modal__header">
        <Box className="client-ticket-modal__title">
          <h3 id={titleId}>{ticket.title}</h3>
          {closeButton}
        </Box>
      </Box>
      <Box className="client-ticket-modal__main">
        <Box className="client-ticket-modal__informations">
          <Box className="client-ticket-modal__informations__item1">
            <span>Aberto por {session?.name || "Cliente"} • Chamado {ticket.id}</span>
          </Box>
          <Box className="client-ticket-modal__informations__item2">
            <Box className="client-ticket-modal__informations__item2__details">
              <h3>Atendente responsável:</h3>
              <span>{assignedSupportName || "Suporte não atribuído"}</span>
            </Box>
            <Box className="client-ticket-modal__informations__item2__details">
              <h3>Categoria:</h3>
              {canChangeCategory ? (
                <CategoryDropdown
                  selectedCategory={selectedCategory}
                  setSelectedCategory={handleCategoryChange}
                  disabled={isAssigning}
                />
              ) : (
                <span>{selectedCategory ? categoryLabel(selectedCategory) : "Categoria não atribuída"}</span>
              )}
            </Box>
          </Box>
          <Box>
            {canEditAsSupport && hasAssignedSupport ? (
              <StatusDropdown
                status={selectedStatus}
                onChange={handleStatusChange}
                disabled={isUpdatingStatus}
              />
            ) : (
              <TicketStatusBadge status={ticket.status} />
            )}
          </Box>
        </Box>
        <Box className="client-ticket-modal__client-description">
          <h3>Descrição do problema pelo cliente</h3>
          <Box className="client-ticket-modal__client-description__text">
            <p>{ticket.description}</p>
          </Box>
        </Box>
        {renderMessages()}
      </Box>
      <Box className="client-ticket-modal__send-comment__section">
        <h3>Adicionar resposta no chamado</h3>
        <Box className="client-ticket-modal__send-comment__input-section">
          {!canReply ? (
            <p>
              {isAssignedToAnotherSupport
                ? "Somente o suporte responsável pode interagir com este chamado."
                : "Selecione uma categoria para assumir o chamado antes de responder."}
            </p>
          ) : (
            ticket.status === "resolved" || ticket.status === "closed" ?
            "Este chamado foi encerrado e não aceita novas mensagens."
            : (
             <>
             <input className="client-ticket-modal__send-input" onChange={(e) => verifyMessageContentLength(e.target.value)} />
             <button className="client-ticket-modal__send-button" onClick={handleSendMessage}>
               <FiSend /> Enviar
             </button>
             </>
            )
          )}
        </Box>
        {inputError && <p className="client-ticket-modal__send-error">{inputError}</p>}
      </Box>
    </Box>
  );
}
export default TicketDetailsModal;
