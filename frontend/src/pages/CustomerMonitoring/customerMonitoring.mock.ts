// Dados simulados do monitoramento enquanto a API não existe.
// O formato abaixo é o contrato esperado da futura resposta da API.

export type DailyGeneration = {
  day: number;
  kwh: number;
};

export type ProjectMonitoring = {
  projectId: string;
  dailyGeneration: {
    periodLabel: string;
    days: DailyGeneration[];
  };
};

const baseDailyKwh = [
  41.3, 46.2, 50.1, 54.1, 47.2, 43.2, 49.1, 52.1, 56.0, 50.1, 44.2, 39.3, 47.2,
  51.1, 53.1, 57.0, 55.0, 48.2, 42.3, 45.2, 50.1, 53.1, 51.1, 45.2, 43.2, 49.1,
  54.1, 52.1, 54.2, 48.3,
];

// Fator estável por projeto (0,8 a 1,0), para que cada projeto mostre
// números diferentes, mas sempre os mesmos para o mesmo projeto.
function projectFactor(projectId: string): number {
  let hash = 0;
  for (const char of projectId) {
    hash = (hash * 31 + char.charCodeAt(0)) >>> 0;
  }
  return 0.8 + (hash % 21) / 100;
}

const round1 = (value: number) => Math.round(value * 10) / 10;

/** Um projeto na visão "Todos" (uma série empilhada do gráfico). */
export type ConsolidatedProjectSeries = {
  projectId: string;
  projectName: string;
};

/** Um dia na visão "Todos": total do dia e o kWh de cada projeto. */
export type ConsolidatedDailyGeneration = {
  day: number;
  totalKwh: number;
  /** kWh por projeto, indexado por projectId. */
  projectsKwh: Record<string, number>;
};

export type ConsolidatedMonitoring = {
  dailyGeneration: {
    periodLabel: string;
    projects: ConsolidatedProjectSeries[];
    days: ConsolidatedDailyGeneration[];
  };
};

/**
 * Simula a consulta consolidada de "Todos" (SCRUM-183): no backend real o
 * agrupamento e os totais virão prontos em uma única resposta.
 */
export function getConsolidatedMonitoringMock(
  projects: { id: string; name: string }[],
): ConsolidatedMonitoring {
  const perProject = projects.map((project) => ({
    project,
    days: getProjectMonitoringMock(project.id).dailyGeneration.days,
  }));

  return {
    dailyGeneration: {
      periodLabel: "Novembro de 2026",
      projects: projects.map((project) => ({
        projectId: project.id,
        projectName: project.name,
      })),
      days: baseDailyKwh.map((_, index) => {
        const projectsKwh: Record<string, number> = {};
        for (const { project, days } of perProject) {
          projectsKwh[project.id] = days[index].kwh;
        }
        return {
          day: index + 1,
          totalKwh: round1(
            Object.values(projectsKwh).reduce((total, kwh) => total + kwh, 0),
          ),
          projectsKwh,
        };
      }),
    },
  };
}

export function getProjectMonitoringMock(projectId: string): ProjectMonitoring {
  const factor = projectFactor(projectId);

  return {
    projectId,
    dailyGeneration: {
      periodLabel: "Novembro de 2026",
      days: baseDailyKwh.map((kwh, index) => ({
        day: index + 1,
        kwh: round1(kwh * factor),
      })),
    },
  };
}
