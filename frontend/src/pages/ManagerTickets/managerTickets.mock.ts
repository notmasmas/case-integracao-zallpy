import type {
  CustomerTicket,
  TicketMessage,
  TicketMessagesPage,
} from "../../api/tickets";
import {
  ticketStatusLabels,
  type TicketStatus,
} from "../../models/ticketStatus";

// Dados provisórios da tela "Chamados da equipe" (US08) até a integração com o
// backend. As funções assíncronas imitam a API para que a troca futura seja só
// substituí-las pelas chamadas de src/api/.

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

type ManagerTicketMock = CustomerTicket & { supportId: string | null };

const supportsMock = [
  { id: "sup-1", name: "Gilnei Silva" },
  { id: "sup-2", name: "Carla Mendes" },
  { id: "sup-3", name: "Rafael Souza" },
];

export const managerFilterOptionsMock: ManagerFilterOptions = {
  supports: [
    { value: UNASSIGNED_SUPPORT_ID, label: "Sem responsável" },
    ...supportsMock.map((support) => ({ value: support.id, label: support.name })),
  ],
  statuses: (Object.keys(ticketStatusLabels) as TicketStatus[]).map((status) => ({
    value: status,
    label: ticketStatusLabels[status],
  })),
};

const managerTicketsMock: ManagerTicketMock[] = [
  {
    id: "ID-2026-0015",
    title: "Inversor piscando luz vermelha",
    description:
      "Após a tempestade com raios ontem à noite, a caixinha do painel parou de atualizar.",
    category: "EQUIPMENT",
    status: "in_progress",
    createdAt: "30/08/2026, 07:50",
    updatedAt: "31/08/2026, 10:12",
    supportId: "sup-1",
    supportName: "Gilnei Silva",
    customerName: "Residencial Sol e Luz",
    evaluate: null,
    evaluateComment: null,
    isEvaluated: false,
  },
  {
    id: "ID-2026-0014",
    title: "Cobrança da taxa de disponibilidade da CEEE",
    description:
      "Tive uma cobrança de 98,40 reais este mês referente a custo de disponibilidade trifásico. Gostaria de entender se isso está correto.",
    category: "PAYMENT",
    status: "resolved",
    createdAt: "28/08/2026, 14:05",
    updatedAt: "29/08/2026, 09:40",
    supportId: "sup-1",
    supportName: "Gilnei Silva",
    customerName: "Residencial Sol e Luz",
    evaluate: 4,
    evaluateComment: "Atendimento rápido e explicação clara.",
    isEvaluated: true,
  },
  {
    id: "ID-2026-0013",
    title: "Aplicativo não mostra a geração do dia",
    description:
      "Desde segunda-feira o gráfico de geração aparece zerado, mas os painéis estão funcionando.",
    category: null,
    status: "pending",
    createdAt: "27/08/2026, 18:22",
    updatedAt: "27/08/2026, 18:22",
    supportId: null,
    supportName: "Não atribuído",
    customerName: "Mercado Bom Preço",
    evaluate: null,
    evaluateComment: null,
    isEvaluated: false,
  },
  {
    id: "ID-2026-0012",
    title: "Reagendar visita técnica",
    description:
      "Não estarei em casa na data marcada para a manutenção preventiva. Podemos remarcar?",
    category: "SCHEDULING",
    status: "waiting_customer",
    createdAt: "25/08/2026, 11:00",
    updatedAt: "26/08/2026, 15:30",
    supportId: "sup-2",
    supportName: "Carla Mendes",
    customerName: "Condomínio Vila Verde",
    evaluate: null,
    evaluateComment: null,
    isEvaluated: false,
  },
  {
    id: "ID-2026-0011",
    title: "Dúvida sobre ampliação do sistema",
    description:
      "Quero instalar mais quatro módulos. Preciso de um novo projeto junto à concessionária?",
    category: "PROJECT",
    status: "under_review",
    createdAt: "22/08/2026, 09:15",
    updatedAt: "23/08/2026, 08:02",
    supportId: "sup-3",
    supportName: "Rafael Souza",
    customerName: "Padaria Pão Dourado",
    evaluate: null,
    evaluateComment: null,
    isEvaluated: false,
  },
  {
    id: "ID-2026-0010",
    title: "Sem acesso ao portal",
    description: "Não consigo entrar no portal com minha senha antiga.",
    category: "ACCESS",
    status: "closed",
    createdAt: "18/08/2026, 16:45",
    updatedAt: "19/08/2026, 10:00",
    supportId: "sup-2",
    supportName: "Carla Mendes",
    customerName: "Residencial Sol e Luz",
    evaluate: 5,
    evaluateComment: null,
    isEvaluated: true,
  },
  {
    id: "ID-2026-0009",
    title: "Chamado removido",
    description:
      "Este chamado aparece na lista, mas não tem detalhes: serve para visualizar o estado \"Chamado indisponível\".",
    category: "OTHER",
    status: "pending",
    createdAt: "15/08/2026, 08:30",
    updatedAt: "15/08/2026, 08:30",
    supportId: null,
    supportName: "Não atribuído",
    customerName: "Mercado Bom Preço",
    evaluate: null,
    evaluateComment: null,
    isEvaluated: false,
  },
];

// Simula um chamado excluído entre a listagem e a abertura dos detalhes.
const unavailableTicketIds = new Set(["ID-2026-0009"]);

const MESSAGES_PAGE_SIZE = 3;

function buildMessagesMock(ticket: ManagerTicketMock): TicketMessage[] {
  if (ticket.supportId === null) {
    return [];
  }
  const replies = [
    { role: "SUPPORT", content: "Olá! Recebemos seu chamado e já estamos analisando." },
    { role: "CUSTOMER", content: "Obrigado pelo retorno, fico no aguardo." },
    { role: "SUPPORT", content: "Pode nos enviar uma foto do equipamento, por favor?" },
    { role: "CUSTOMER", content: "Claro, acabei de anexar a foto no aplicativo." },
    { role: "SUPPORT", content: "Identificamos o problema e vamos seguir com a solução." },
  ];
  return replies.map((reply, index) => ({
    id: `${ticket.id}-msg-${index}`,
    senderUserId: reply.role === "SUPPORT" ? (ticket.supportId ?? "") : "customer",
    role: reply.role,
    content: reply.content,
    createdAt: new Date(2026, 7, 20 + index, 9 + index, 0).toISOString(),
  }));
}

function delay(ms = 400): Promise<void> {
  return new Promise((resolve) => setTimeout(resolve, ms));
}

function toPublicTicket({ supportId: _supportId, ...ticket }: ManagerTicketMock): CustomerTicket {
  return ticket;
}

export async function getManagerFilterOptionsMock(): Promise<ManagerFilterOptions> {
  await delay(200);
  return managerFilterOptionsMock;
}

export async function listManagerTicketsMock(
  filters: ManagerTicketsFilters,
): Promise<CustomerTicket[]> {
  await delay();
  return managerTicketsMock
    .filter((ticket) => {
      if (filters.supportId === undefined) {
        return true;
      }
      if (filters.supportId === UNASSIGNED_SUPPORT_ID) {
        return ticket.supportId === null;
      }
      return ticket.supportId === filters.supportId;
    })
    .filter((ticket) => filters.status === undefined || ticket.status === filters.status)
    .map(toPublicTicket);
}

export async function getManagerTicketMock(ticketId: string): Promise<CustomerTicket | null> {
  await delay(200);
  if (unavailableTicketIds.has(ticketId)) {
    return null;
  }
  const ticket = managerTicketsMock.find((candidate) => candidate.id === ticketId);
  return ticket ? toPublicTicket(ticket) : null;
}

export async function getManagerTicketMessagesMock(
  ticketId: string,
  page: number,
): Promise<TicketMessagesPage> {
  await delay(300);
  const ticket = managerTicketsMock.find((candidate) => candidate.id === ticketId);
  // Mais recentes primeiro, como na API.
  const messages = ticket ? buildMessagesMock(ticket).reverse() : [];
  const totalPages = Math.ceil(messages.length / MESSAGES_PAGE_SIZE);
  return {
    messages: messages.slice(page * MESSAGES_PAGE_SIZE, (page + 1) * MESSAGES_PAGE_SIZE),
    page,
    totalPages,
    totalMessages: messages.length,
  };
}
