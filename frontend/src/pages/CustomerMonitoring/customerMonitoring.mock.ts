// Dados simulados do monitoramento enquanto a API não existe.
// O formato abaixo é o contrato esperado da futura resposta da API.

export type DailyGeneration = {
  day: number;
  kwh: number;
};

export type WeeklySavedEnergy = {
  month: string;
  week1: number;
  week2: number;
  week3: number;
  week4: number;
};

export type ProjectMonitoring = {
  projectId: string;
  dailyGeneration: {
    periodLabel: string;
    days: DailyGeneration[];
  };
  savedEnergy: WeeklySavedEnergy[];
};

const baseDailyKwh = [
  41.3, 46.2, 50.1, 54.1, 47.2, 43.2, 49.1, 52.1, 56.0, 50.1, 44.2, 39.3, 47.2,
  51.1, 53.1, 57.0, 55.0, 48.2, 42.3, 45.2, 50.1, 53.1, 51.1, 45.2, 43.2, 49.1,
  54.1, 52.1, 54.2, 48.3,
];

const baseSavedEnergy: WeeklySavedEnergy[] = [
  { month: "Jan", week1: 8.1, week2: 8.8, week3: 13.9, week4: 7.0 },
  { month: "Fev", week1: 9.3, week2: 10.0, week3: 16.0, week4: 11.6 },
  { month: "Mar", week1: 8.1, week2: 8.8, week3: 13.9, week4: 7.0 },
  { month: "Abr", week1: 8.1, week2: 8.8, week3: 13.9, week4: 1.9 },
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
    savedEnergy: baseSavedEnergy.map((month) => ({
      month: month.month,
      week1: round1(month.week1 * factor),
      week2: round1(month.week2 * factor),
      week3: round1(month.week3 * factor),
      week4: round1(month.week4 * factor),
    })),
  };
}
