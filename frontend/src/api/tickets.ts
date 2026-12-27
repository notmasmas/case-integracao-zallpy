import { useEffect, useState } from "react";
import axios from "axios";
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

export const apiStatusByStatus: Record<TicketStatus, string> = {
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
  customerName?: string;
  updatedAt?: string;
};

type TicketSummaryResponse = {
  id: string;
  title: string;
  description: string;
  category: string | null;
  status: string;
  createdAt: string;
  supportName: string;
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


export type NewTicket = {
  projectId: string;
  title: string;
  description: string;
};

type CreatedTicketResponse = Omit<TicketSummaryResponse, "isEvaluated"> & {
  isEvaluated?: boolean;
  // O record do backend não anota isEvaluated: dependendo do Jackson, chega como "evaluated".
  evaluated?: boolean;
};

export async function createTicket(ticket: NewTicket): Promise<CustomerTicket> {
  const response = await api.post<CreatedTicketResponse>("/tickets", {
    projectId: ticket.projectId,
    title: ticket.title.trim(),
    description: ticket.description.trim(),
  });
  const created = response.data;
  return toCustomerTicket({
    ...created,
    isEvaluated: created.isEvaluated ?? created.evaluated ?? false,
  });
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
  const apiStatus = apiStatusByStatus[status];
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
  role: "CUSTOMER" | "SUPPORT",
): Promise<TicketMessagesPage> {
  const basePath = role === "SUPPORT" ? "/support/tickets" : "/tickets";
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

  const addTicket = (newTicket: CustomerTicket) => {
    setTickets((current) => [newTicket, ...current]);
  };

  return { tickets, error, loading, markTicketEvaluated, updateTicket, addTicket };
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

// ====== Gerente (somente leitura) ======

/** Valor de `supportId` que o backend entende como "chamados sem responsável". */
export const UNASSIGNED_SUPPORT_ID = "UNASSIGNED";

export type ManagerTicketsFilters = {
  supportId?: string;
  status?: TicketStatus;
};

export type ManagerFilterOption = {
  value: string;
  label: string;
};

export type ManagerFilterOptions = {
  supports: ManagerFilterOption[];
  statuses: ManagerFilterOption[];
};

type ManagerFilterOptionsResponse = {
  statuses: string[];
  supports: { id: string; name: string | null }[];
};

type ManagerTicketDetailsResponse = {
  id: string;
  title: string;
  description: string;
  category: string | null;
  status: string;
  supportName: string | null;
  evaluate: number | null;
  evaluateComment: string | null;
  isEvaluated?: boolean;
  // O record do backend não anota isEvaluated: dependendo do Jackson, chega como "evaluated".
  evaluated?: boolean;
  createdAt: string;
  updatedAt: string | null;
};

export async function listManagerTickets(
  filters: ManagerTicketsFilters,
): Promise<CustomerTicket[]> {
  // Só os filtros escolhidos vão na consulta.
  const params: Record<string, string> = {};
  if (filters.supportId) {
    params.supportId = filters.supportId;
  }
  if (filters.status) {
    params.status = apiStatusByStatus[filters.status];
  }
  const response = await api.get<TicketSummaryResponse[]>("/manager/tickets", { params });
  return response.data.map(toCustomerTicket);
}

export async function getManagerFilterOptions(): Promise<ManagerFilterOptions> {
  const response = await api.get<ManagerFilterOptionsResponse>(
    "/manager/tickets/filter-options",
  );
  return {
    supports: [
      { value: UNASSIGNED_SUPPORT_ID, label: "Sem responsável" },
      ...response.data.supports.map((support) => ({
        value: support.id,
        label: support.name?.trim() ? support.name : "Suporte sem nome",
      })),
    ],
    statuses: response.data.statuses
      .map((status) => statusByApiValue[status])
      .filter((status): status is TicketStatus => status !== undefined)
      .map((status) => ({ value: status, label: ticketStatusLabels[status] })),
  };
}

export async function getManagerTicket(ticketId: string): Promise<CustomerTicket> {
  const response = await api.get<ManagerTicketDetailsResponse>(
    `/manager/tickets/${encodeURIComponent(ticketId)}`,
  );
  const ticket = response.data;
  return {
    id: ticket.id,
    title: ticket.title,
    description: ticket.description,
    category: isTicketCategory(ticket.category) ? ticket.category : null,
    status: statusByApiValue[ticket.status] ?? "pending",
    createdAt: formatTicketDate(ticket.createdAt),
    updatedAt: ticket.updatedAt ? formatTicketDate(ticket.updatedAt) : undefined,
    supportName: ticket.supportName?.trim() ? ticket.supportName : "Não atribuído",
    evaluate: ticket.evaluate,
    evaluateComment: ticket.evaluateComment,
    isEvaluated: ticket.isEvaluated ?? ticket.evaluated ?? false,
  };
}

export async function getManagerTicketMessages(
  ticketId: string,
  page: number,
): Promise<TicketMessagesPage> {
  const response = await api.get<TicketMessagesPage>(
    `/manager/tickets/${encodeURIComponent(ticketId)}/messages`,
    { params: { page } },
  );
  return response.data;
}

function managerLoadErrorMessage(error: unknown, fallback: string): string {
  if (axios.isAxiosError(error) && !error.response) {
    return "Sem conexão com o servidor. Verifique sua conexão e tente novamente.";
  }
  return fallback;
}

/** Recarrega sempre que o suporte ou o status escolhido mudar. */
export function useManagerTickets(filters: ManagerTicketsFilters) {
  const { supportId, status } = filters;
  const [tickets, setTickets] = useState<CustomerTicket[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);
  const [reloadKey, setReloadKey] = useState(0);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError(null);

    listManagerTickets({ supportId, status })
      .then((data) => {
        if (active) {
          setTickets(data);
        }
      })
      .catch((requestError: unknown) => {
        if (active) {
          setTickets([]);
          setError(
            managerLoadErrorMessage(requestError, "Não foi possível carregar os chamados."),
          );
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
  }, [supportId, status, reloadKey]);

  const reload = () => setReloadKey((current) => current + 1);

  return { tickets, error, loading, reload };
}

export function useManagerFilterOptions() {
  const [options, setOptions] = useState<ManagerFilterOptions | null>(null);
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
      .catch((requestError: unknown) => {
        if (active) {
          setOptions(null);
          setError(
            managerLoadErrorMessage(
              requestError,
              "Não foi possível carregar as opções de filtro.",
            ),
          );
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

/** true quando o chamado não existe mais (404) ou o id é inválido (400). */
export function isTicketUnavailableError(error: unknown): boolean {
  return (
    axios.isAxiosError(error) &&
    (error.response?.status === 404 || error.response?.status === 400)
  );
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
