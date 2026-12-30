import { useCallback, useEffect, useState } from "react";
import axios from "axios";
import api from "./api";

export type CustomerProject = {
  id: string;
  name: string;
  status: string | null;
  installationDate?: string | null;
  address?: {
    cep: string;
    state: string;
    city: string;
    neighborhood: string;
    street: string;
    number: string;
    complement: string;
  } | null;
  createdAt: string;
  updatedAt?: string | null;
};

const projectStatusLabels: Record<string, string> = {
  AWAITING_INSTALLATION: "Aguardando instalação",
  AWAITING_APPROVAL: "Aguardando aprovação",
  INSTALLATION_SCHEDULE: "Instalação agendada",
  INSTALLATION_IN_PROGRESS: "Instalação em andamento",
  IN_PROGRESS: "Em andamento",
  INSTALLED: "Instalado",
  COMPLETED: "Concluído",
  CANCELLED: "Cancelado"
};

export function projectStatusLabel(status: string | null): string {
  if (!status?.trim()) {
    return "Status não informado";
  }

  return (
    projectStatusLabels[status] ??
    status.toLocaleLowerCase("pt-BR").replaceAll("_", " ")
  );
}

export function projectErrorMessage(error: unknown, defaultMessage: string): string {
  if (!axios.isAxiosError(error)) {
    return defaultMessage;
  }
  if (!error.response) {
    return `${defaultMessage} Tente novamente mais tarde.`;
  }
  const { status } = error.response;
  return status === 403 || status === 404 ? "Projeto não está disponível" : defaultMessage;
}

export async function listCustomerProjects(): Promise<CustomerProject[]> {
  const response = await api.get<CustomerProject[]>("/projects");
  return response.data;
}

export type ProjectIndicatorsPeriod = "DAY" | "WEEK" | "MONTH" | "YEAR";

// Espelha o ProjectIndicatorsDTO de GET /projects/{projectId}/indicators.
export type ProjectIndicators = {
  projectId: string;
  period: ProjectIndicatorsPeriod;
  hasData: boolean;
  /** ISO-8601 com offset (fuso America/Sao_Paulo) ou null quando não há leituras. */
  lastUpdatedAt: string | null;
  source: string;
  simulated: boolean;
  energy: {
    kwh: number;
    unit: "HOUR" | "DAY" | "WEEK" | "MONTH";
    series: { label: string; kwh: number }[];
  };
  savings: {
    amountBrl: number;
    accumulatedBrl: number;
    tariffBrlPerKwh: number;
    estimated: boolean;
    /** Economia de cada barra de energy.series (mesmos labels), em R$, calculada no back. */
    series: { label: string; amountBrl: number }[];
  };
  environmental: {
    co2AvoidedKg: number;
    treesEquivalent: number;
    emissionFactorKgPerKwh: number;
    estimated: boolean;
  };
};

export async function getProjectIndicators(
  projectId: string,
  period: ProjectIndicatorsPeriod,
): Promise<ProjectIndicators> {
  const response = await api.get<ProjectIndicators>(
    `/projects/${projectId}/indicators`,
    { params: { period } },
  );
  return response.data;
}

type ProjectIndicatorsState = {
  key: string | null;
  indicators: ProjectIndicators | null;
  error: string | null;
};

export function useProjectIndicators(
  projectId: string | null,
  period: ProjectIndicatorsPeriod,
) {
  const [state, setState] = useState<ProjectIndicatorsState>({
    key: null,
    indicators: null,
    error: null,
  });
  // Incrementado por refetch(): muda a key, então a consulta se repete e,
  // até a resposta chegar, loading volta a true e o erro anterior some.
  const [attempt, setAttempt] = useState(0);
  const key = projectId ? `${projectId}:${period}:${attempt}` : null;
  const refetch = useCallback(() => setAttempt((current) => current + 1), []);

  useEffect(() => {
    if (!projectId || !key) {
      return;
    }

    let active = true;

    getProjectIndicators(projectId, period)
      .then((indicators) => {
        if (active) {
          setState({ key, indicators, error: null });
        }
      })
      .catch((error: unknown) => {
        if (active) {
          setState({
            key,
            indicators: null,
            error: projectErrorMessage(
              error,
              "Não foi possível carregar os indicadores do projeto.",
            ),
          });
        }
      });

    return () => {
      active = false;
    };
  }, [projectId, period, key]);

  const isCurrent = key !== null && state.key === key;

  return {
    indicators: isCurrent ? state.indicators : null,
    error: isCurrent ? state.error : null,
    loading: key !== null && !isCurrent,
    refetch,
  };
}

const lastUpdateDateFormat = new Intl.DateTimeFormat("pt-BR", {
  day: "2-digit",
  month: "2-digit",
  year: "numeric",
  timeZone: "America/Sao_Paulo",
});

const lastUpdateTimeFormat = new Intl.DateTimeFormat("pt-BR", {
  hour: "2-digit",
  minute: "2-digit",
  timeZone: "America/Sao_Paulo",
});

/** Formata o lastUpdatedAt da API como "dd/MM/yyyy às HH:mm" (horário de Brasília). */
export function formatLastUpdate(lastUpdatedAt: string): string | null {
  // Remove um eventual sufixo de zona "[America/Sao_Paulo]" do ZonedDateTime.
  const date = new Date(lastUpdatedAt.replace(/\[.*\]$/, ""));

  if (Number.isNaN(date.getTime())) {
    return null;
  }

  return `${lastUpdateDateFormat.format(date)} às ${lastUpdateTimeFormat.format(date)}`;
}

export function useCustomerProjects() {
  const [projects, setProjects] = useState<CustomerProject[]>([]);
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;

    listCustomerProjects()
      .then((data) => {
        if (active) {
          setProjects(data);
          setError(null);
        }
      })
      .catch((error: unknown) => {
        if (active) {
          setProjects([]);
          setError(projectErrorMessage(error, "Não foi possível carregar os projetos."));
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

  return { projects, error, loading };
}