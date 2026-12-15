import { Box } from "@chakra-ui/react";
import { useEffect, useRef, useState } from "react";
import "./TicketDetailsModal.css";
import { MdClose } from "react-icons/md";
import { FaRegStar, FaStar } from "react-icons/fa";
import TicketStatusBadge from "../TicketStatusBadge";
import { FiChevronLeft, FiChevronRight, FiSend } from "react-icons/fi";
import CategoryDropdown from "./CategoryDropdown";
import StatusDropdown from "./StatusDropdown";
import {
  categoryLabel,
  assignTicket,
  getTicketMessages,
  resumeTicketAfterCustomerReply,
  sendSupportTicketMessage,
  sendTicketMessage,
  updateTicketStatus,
  type CustomerTicket,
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
  /** Variante só de leitura (gerente): sem dropdowns, sem envio de mensagens. */
  readOnly?: boolean;
  /** Substitui a busca padrão das mensagens (ex.: mock enquanto não há integração). */
  loadMessages?: (ticketId: string, page: number) => Promise<TicketMessagesPage>;
};

const STAR_COUNT = 5;

function TicketDetailsModal({
  ticket,
  onClose,
  onTicketUpdated,
  readOnly = false,
  loadMessages,
}: TicketDetailsModalProps) {
  const { session } = useAuth();
  const ticketId = ticket?.id;
  const closeButtonRef = useRef<HTMLButtonElement>(null);
  const onCloseRef = useRef(onClose);

  useEffect(() => {
    onCloseRef.current = onClose;
  }, [onClose]);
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
  }

  useEffect(() => {
    if (!ticketId) {
      setMessagesLoading(false);
      return;
    }

    let active = true;
    setMessagesLoading(true);
    setMessagesError(null);

    const request = loadMessages
      ? loadMessages(ticketId, page)
      : getTicketMessages(
          ticketId,
          page,
          session?.role === "SUPPORT" ? "SUPPORT" : "CUSTOMER",
        );

    request
      .then((data) => {
        if (active) {
          setMessages(data.messages);
          setTotalPages(data.totalPages);
          setTotalMessages(data.totalMessages);
        }
      })
      .catch(() => {
        if (active) {
          setMessages([]);
          setMessagesError("Não foi possível carregar as respostas.");
        }
      })
      .finally(() => {
        if (active) {
          setMessagesLoading(false);
        }
      });

    return () => {
      active = false;
    };
  }, [ticketId, page, reloadKey, session?.role, loadMessages]);

  useEffect(() => {
    if (!ticketId) {
      return;
    }

    closeButtonRef.current?.focus();

    function handleKeyDown(event: KeyboardEvent) {
      if (event.key === "Escape") {
        onCloseRef.current();
      }
    }

    window.addEventListener("keydown", handleKeyDown);
    return () => window.removeEventListener("keydown", handleKeyDown);
  }, [ticketId]);

  if (!ticket) {
    return null;
  }

  const titleId = `ticket-details-title-${ticket.id}`;

  const hasAssignedSupport =
    assignedSupportName.trim() !== "" && assignedSupportName !== "Não atribuído";
  const isAssignedToAnotherSupport =
    session?.role === "SUPPORT" &&
    hasAssignedSupport &&
    (ticket.isAssignedToCurrentSupport === undefined
      ? assignedSupportName !== session.name
      : !ticket.isAssignedToCurrentSupport);
  const canEditAsSupport =
    !readOnly && session?.role === "SUPPORT" && !isAssignedToAnotherSupport;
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
      className="client-ticket-modal"
      role="dialog"
      aria-modal="true"
      aria-labelledby={titleId}
    >
      <Box className="client-ticket-modal__header">
        <Box className="client-ticket-modal__title">
          <h3 id={titleId}>{ticket.title}</h3>
          <button
            type="button"
            ref={closeButtonRef}
            aria-label="Fechar detalhes do chamado"
            onClick={onClose}
          >
            <MdClose aria-hidden="true" />
          </button>
        </Box>
      </Box>
      <Box className="client-ticket-modal__main">
        <Box className="client-ticket-modal__informations">
          <Box className="client-ticket-modal__informations__item1">
            <span>
              Aberto por {ticket.customerName || session?.name || "Cliente"} • Chamado {ticket.id}
            </span>
          </Box>
          <Box className="client-ticket-modal__informations__item2">
            <Box className="client-ticket-modal__informations__item2__details">
              <h3>Atendente responsável:</h3>
              <span>
                {readOnly
                  ? hasAssignedSupport
                    ? assignedSupportName
                    : "Sem responsável"
                  : assignedSupportName || "Suporte não atribuído"}
              </span>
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
                <span>
                  {selectedCategory
                    ? categoryLabel(selectedCategory)
                    : readOnly
                      ? "Sem categoria"
                      : "Categoria não atribuída"}
                </span>
              )}
            </Box>
            {readOnly && (
              <>
                <Box className="client-ticket-modal__informations__item2__details">
                  <h3>Aberto em:</h3>
                  <span>{ticket.createdAt}</span>
                </Box>
                {ticket.updatedAt && (
                  <Box className="client-ticket-modal__informations__item2__details">
                    <h3>Atualizado em:</h3>
                    <span>{ticket.updatedAt}</span>
                  </Box>
                )}
              </>
            )}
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
        {readOnly && ticket.isEvaluated && (
          <Box className="client-ticket-modal__evaluation">
            <h3>Avaliação do cliente</h3>
            <Box className="client-ticket-modal__evaluation__text">
              <Box
                className="client-ticket-modal__evaluation__stars"
                role="img"
                aria-label={`Avaliado com ${ticket.evaluate ?? 0} de ${STAR_COUNT} estrelas`}
              >
                {Array.from({ length: STAR_COUNT }, (_, index) => {
                  const filled = index < (ticket.evaluate ?? 0);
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
                <span>
                  {ticket.evaluate ?? 0}/{STAR_COUNT}
                </span>
              </Box>
              <p>{ticket.evaluateComment?.trim() || "Sem comentário"}</p>
            </Box>
          </Box>
        )}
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
      </Box>
      {!readOnly && (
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
      )}
    </Box>
  );
}
export default TicketDetailsModal;
