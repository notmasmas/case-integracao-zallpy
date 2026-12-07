import axios from "axios";
import { useCallback, useEffect, useState } from "react";
import api from "./api";
import {
  ticketStatusLabels,
  type TicketStatus,
} from "../models/ticketStatus";

export const ticketCategories = [
  "SYSTEM_MONITORING",
  "EQUIPMENT",
  "INSTALLATION",
  "MAINTENANCE",
  "SCHEDULING",
  "PAYMENT",
  "PROJECT",
  "ACCESS",
  "OTHER",
] as const;

export type TicketCategory = (typeof ticketCategories)[number];

export const categoryLabels: Record<TicketCategory, string> = {
  SYSTEM_MONITORING: "Monitoramento do sistema",
  EQUIPMENT: "Equipamento",
  INSTALLATION: "Instalação",
  MAINTENANCE: "Manutenção",
  SCHEDULING: "Agendamento",
  PAYMENT: "Pagamento",
  PROJECT: "Projeto",
  ACCESS: "Acesso",
  OTHER: "Outro",
};

export const statusByApiValue: Record<string, TicketStatus> = {
  PENDING: "pending",
  UNDER_REVIEW: "under_review",
  IN_PROGRESS: "in_progress",
  WAITING_CUSTOMER: "waiting_customer",
  RESOLVED: "resolved",
  CLOSED: "closed",
};

export const apiValueByStatus: Record<TicketStatus, string> = {
  pending: "PENDING",
  under_review: "UNDER_REVIEW",
  in_progress: "IN_PROGRESS",
  waiting_customer: "WAITING_CUSTOMER",
  resolved: "RESOLVED",
  closed: "CLOSED",
};

export type CustomerTicket = {
  id: string;
  title: string;
  description: string;
  category: TicketCategory | null;
  status: TicketStatus;
  createdAt: string;
  supportName: string;
  evaluate: number | null;
  evaluateComment: string | null;
  isEvaluated: boolean;
  isAssignedToCurrentSupport?: boolean;
};

type TicketSummaryResponse = {
  id: string;
  title: string;
  description: string;
  category: string | null;
  status: string;
  createdAt: string;
  supportName: string | null;
  evaluate: number | null;
  evaluateComment: string | null;
  isEvaluated: boolean;
};

type TicketAssignmentResponse = {
  category: TicketCategory;
  supportName: string;
};

export type TicketMessage = {
  id: string;
  senderUserId: string;
  role: string;
  content: string;
  createdAt: string;
};

export type TicketMessagesPage = {
  messages: TicketMessage[];
  page: number;
  totalPages: number;
  totalMessages: number;
};



export function categoryLabel(category: TicketCategory | null): string {
  if (!category || !categoryLabels[category]) {
    return "Sem categoria";
  }
  return categoryLabels[category];
}

function isTicketCategory(value: string | null): value is TicketCategory {
  return (
    value !== null &&
    (ticketCategories as readonly string[]).includes(value)
  );
}

function formatTicketDate(value: string): string {
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value;
  }
  return new Intl.DateTimeFormat("pt-BR", {
    dateStyle: "short",
    timeStyle: "short",
  }).format(date);
}

function toCustomerTicket(ticket: TicketSummaryResponse): CustomerTicket {
  return {
    id: ticket.id,
    title: ticket.title,
    description: ticket.description,
    category: isTicketCategory(ticket.category) ? ticket.category : null,
    status: statusByApiValue[ticket.status] ?? "pending",
    createdAt: formatTicketDate(ticket.createdAt),
    supportName: ticket.supportName?.trim() ? ticket.supportName : "Não atribuído",
    evaluate: ticket.evaluate,
    evaluateComment: ticket.evaluateComment,
    isEvaluated: ticket.isEvaluated,
  };
}

export async function listTickets(): Promise<CustomerTicket[]> {
  const response = await api.get<TicketSummaryResponse[]>("support/tickets/all");
  return response.data.map(toCustomerTicket);
}

export async function listCustomerTickets(): Promise<CustomerTicket[]> {
  const response = await api.get<TicketSummaryResponse[]>("/tickets");
  return response.data.map(toCustomerTicket);
}

export async function listSupportTickets(): Promise<CustomerTicket[]> {
  const response = await api.get<TicketSummaryResponse[]>("/support/tickets");
  return response.data.map(toCustomerTicket);
}


export async function evaluateTicket(
  ticketId: string,
  evaluation: number,
  comment: string | null,
): Promise<void> {
  await api.patch(`/tickets/${ticketId}/evaluation`, {
    evaluation,
    comment,
  });
}

export async function updateTicketStatus(
  ticketId: string,
  status: TicketStatus,
): Promise<TicketStatus> {
  const apiStatus = apiValueByStatus[status];
  const response = await api.patch<{ status: string }>(
    `/support/tickets/${encodeURIComponent(ticketId)}/status`,
    { status: apiStatus },
  );
  const updatedStatus = statusByApiValue[response.data.status];
  if (!updatedStatus) {
    throw new Error(`Unexpected ticket status returned by API: ${response.data.status}`);
  }
  return updatedStatus;
}

export async function resumeTicketAfterCustomerReply(
  ticketId: string,
): Promise<TicketStatus> {
  const response = await api.patch<{ status: string }>(
    `/tickets/${encodeURIComponent(ticketId)}/status`,
  );
  const updatedStatus = statusByApiValue[response.data.status];
  if (!updatedStatus) {
    throw new Error(`Unexpected ticket status returned by API: ${response.data.status}`);
  }
  return updatedStatus;
}

export async function assignTicket(
  ticketId: string,
  category: TicketCategory,
): Promise<TicketAssignmentResponse> {
  const response = await api.patch<TicketAssignmentResponse>(
    `/support/tickets/${encodeURIComponent(ticketId)}/assign`,
    { category },
  );
  return response.data;
}

export async function getTicketMessages(
  ticketId: string,
  page: number,
  role: "CUSTOMER" | "SUPPORT" | "MANAGER",
): Promise<TicketMessagesPage> {
  const basePaths = {
    CUSTOMER: "/tickets",
    SUPPORT: "/support/tickets",
    MANAGER: "/manager/tickets",
  };
  const basePath = basePaths[role];
  const response = await api.get<TicketMessagesPage>(
    `${basePath}/${encodeURIComponent(ticketId)}/messages`,
    { params: { page } },
  );
  return response.data;
}

export async function sendTicketMessage(ticketId: string, content: string): Promise<void> {
  const url = `/tickets/${encodeURIComponent(ticketId)}/messages`;
  await api.post(url, { content });
}

export async function sendSupportTicketMessage(
  ticketId: string,
  content: string,
): Promise<void> {
  const url = `/support/tickets/${encodeURIComponent(ticketId)}/messages`;
  await api.post(url, { content });
}



export function useCustomerTickets() {
  const [tickets, setTickets] = useState<CustomerTicket[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;

    listCustomerTickets()
      .then((data) => {
        if (!active) {
          return;
        }
        setTickets(data);
        setError(null);
      })
      .catch(() => {
        if (!active) {
          return;
        }
        setTickets([]);
        setError("Não foi possível carregar os chamados.");
      })
      .finally(() => {
        if (active) {
          setLoading(false);
        }
      });

    return () => {
      active = false;
    };
  }, []);

  const markTicketEvaluated = (
    ticketId: string,
    evaluation: number,
    comment: string | null,
  ) => {
    setTickets((current) =>
      current.map((ticket) =>
        ticket.id === ticketId
          ? {
              ...ticket,
              evaluate: evaluation,
              evaluateComment: comment,
              isEvaluated: true,
            }
          : ticket,
      ),
    );
  };

  const updateTicket = (updatedTicket: CustomerTicket) => {
    setTickets((current) =>
      current.map((ticket) =>
        ticket.id === updatedTicket.id ? updatedTicket : ticket,
      ),
    );
  };

  return { tickets, error, loading, markTicketEvaluated, updateTicket };
}

export function useAllTickets() {
  const [tickets, setTickets] = useState<CustomerTicket[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;

    Promise.all([listTickets(), listSupportTickets()])
      .then(([allTickets, supportTickets]) => {
        if (!active) {
          return;
        }
        const ownedTicketIds = new Set(supportTickets.map((ticket) => ticket.id));
        setTickets(
          allTickets.map((ticket) => ({
            ...ticket,
            isAssignedToCurrentSupport: ownedTicketIds.has(ticket.id),
          })),
        );
        setError(null);
      })
      .catch(() => {
        if (!active) {
          return;
        }
        setTickets([]);
        setError("Não foi possível carregar os chamados.");
      })
      .finally(() => {
        if (active) {
          setLoading(false);
        }
      });

    return () => {
      active = false;
    };
  }, []);

  const updateTicket = (updatedTicket: CustomerTicket) => {
    setTickets((current) =>
      current.map((ticket) =>
        ticket.id === updatedTicket.id ? updatedTicket : ticket,
      ),
    );
  };

  return { tickets, error, loading, updateTicket };
}

export function useSupportTickets() {
  const [tickets, setTickets] = useState<CustomerTicket[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;

    listSupportTickets()
      .then((data) => {
        if (!active) {
          return;
        }
        setTickets(data);
        setError(null);
      })
      .catch(() => {
        if (!active) {
          return;
        }
        setTickets([]);
        setError("Não foi possível carregar os chamados.");
      })
      .finally(() => {
        if (active) {
          setLoading(false);
        }
      });

    return () => {
      active = false;
    };
  }, []);

  return { tickets, error, loading };
}

// Gerente (SCRUM-82): consulta somente leitura. A filtragem é feita no back-end.

export const UNASSIGNED_SUPPORT_FILTER = "UNASSIGNED";
export const noSupportLabel = "Sem responsável";

export type ManagerTicketFilters = {
  status?: TicketStatus;
  // Id do suporte ou UNASSIGNED_SUPPORT_FILTER para chamados sem responsável.
  supportId?: string;
};

export type ManagerSupportOption = {
  id: string;
  name: string;
};

export type ManagerFilterOptions = {
  statuses: TicketStatus[];
  supports: ManagerSupportOption[];
};

export type ManagerTicketDetails = {
  ticket: CustomerTicket;
  updatedAt: string;
  messagesPage: TicketMessagesPage;
};

type ManagerFilterOptionsResponse = {
  statuses: string[];
  supports: { id: string; name: string | null }[];
};

type TicketDetailsResponse = TicketSummaryResponse & {
  messages: TicketMessage[];
  page: number;
  totalPages: number;
  totalMessages: number;
  updatedAt: string;
};

function toManagerTicket(ticket: TicketSummaryResponse): CustomerTicket {
  return {
    ...toCustomerTicket(ticket),
    supportName: ticket.supportName?.trim() ? ticket.supportName : noSupportLabel,
  };
}

export async function listManagerTickets(
  filters: ManagerTicketFilters,
  signal?: AbortSignal,
): Promise<CustomerTicket[]> {
  const params: Record<string, string> = {};
  if (filters.status) {
    params.status = apiValueByStatus[filters.status];
  }
  if (filters.supportId) {
    params.supportId = filters.supportId;
  }
  const response = await api.get<TicketSummaryResponse[]>("/manager/tickets", {
    params,
    signal,
  });
  return response.data.map(toManagerTicket);
}

export async function getManagerFilterOptions(): Promise<ManagerFilterOptions> {
  const response = await api.get<ManagerFilterOptionsResponse>(
    "/manager/tickets/filter-options",
  );
  return {
    statuses: response.data.statuses
      .map((status) => statusByApiValue[status])
      .filter((status): status is TicketStatus => status !== undefined),
    supports: response.data.supports.map((support) => ({
      id: support.id,
      name: support.name?.trim() ? support.name : "Suporte sem nome",
    })),
  };
}

export async function getManagerTicket(
  ticketId: string,
  page = 0,
  signal?: AbortSignal,
): Promise<ManagerTicketDetails> {
  const response = await api.get<TicketDetailsResponse>(
    `/manager/tickets/${encodeURIComponent(ticketId)}`,
    { params: { page }, signal },
  );
  const { messages, totalPages, totalMessages, updatedAt, ...summary } =
    response.data;
  return {
    ticket: toManagerTicket(summary),
    updatedAt: formatTicketDate(updatedAt),
    messagesPage: { messages, page: response.data.page, totalPages, totalMessages },
  };
}

export function isTicketNotFoundError(error: unknown): boolean {
  return axios.isAxiosError(error) && error.response?.status === 404;
}

function ticketsLoadErrorMessage(error: unknown): string {
  if (axios.isAxiosError(error) && !error.response) {
    return "Não foi possível conectar ao servidor. Verifique sua conexão e tente novamente.";
  }
  return "Não foi possível carregar os chamados.";
}

export function useManagerTickets(filters: ManagerTicketFilters) {
  const { status, supportId } = filters;
  const [tickets, setTickets] = useState<CustomerTicket[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    // Cada consulta tem o próprio AbortController: ao trocar de filtro a anterior
    // é cancelada, e uma resposta antiga nunca sobrescreve a mais recente.
    const controller = new AbortController();
    setLoading(true);
    setError(null);

    listManagerTickets({ status, supportId }, controller.signal)
      .then((data) => {
        if (!controller.signal.aborted) {
          setTickets(data);
        }
      })
      .catch((requestError: unknown) => {
        if (controller.signal.aborted) {
          return;
        }
        setTickets([]);
        setError(ticketsLoadErrorMessage(requestError));
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setLoading(false);
        }
      });

    return () => controller.abort();
  }, [status, supportId, reloadKey]);

  const reload = useCallback(() => setReloadKey((current) => current + 1), []);

  return { tickets, error, loading, reload };
}

export function useManagerFilterOptions() {
  const [options, setOptions] = useState<ManagerFilterOptions>({
    statuses: [],
    supports: [],
  });
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;

    getManagerFilterOptions()
      .then((data) => {
        if (active) {
          setOptions(data);
          setError(null);
        }
      })
      .catch(() => {
        if (active) {
          setError("Não foi possível carregar as opções de filtro.");
        }
      })
      .finally(() => {
        if (active) {
          setLoading(false);
        }
      });

    return () => {
      active = false;
    };
  }, []);

  return { options, error, loading };
}

export function ticketMatchesSearch(ticket: CustomerTicket, search: string): boolean {
  const normalizedSearch = search.trim().toLowerCase();
  if (normalizedSearch === "") {
    return true;
  }

  return (
    ticket.title.toLowerCase().includes(normalizedSearch) ||
    ticket.status.toLowerCase().includes(normalizedSearch) ||
    ticketStatusLabels[ticket.status].toLowerCase().includes(normalizedSearch)
  );
}
