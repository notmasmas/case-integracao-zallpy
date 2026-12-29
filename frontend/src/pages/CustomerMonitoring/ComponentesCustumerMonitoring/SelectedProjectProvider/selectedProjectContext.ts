import { createContext, useContext } from "react";
import type { CustomerProject } from "../../../../api/projects";
import type { MonitoringPeriod } from "./monitoringPeriod";

/** Valor da opção "Todos" no seletor de projeto. */
export const ALL_PROJECTS = "all";

export type SelectedProjectContextValue = {
  projects: CustomerProject[];
  /** Valor atual do seletor: ALL_PROJECTS ou o id de um projeto. */
  selectedValue: string;
  /** Projeto escolhido; null quando "Todos" está selecionado ou não há projetos. */
  selectedProject: CustomerProject | null;
  /** true quando "Todos" está selecionado. */
  isAllSelected: boolean;
  /** "Todos" só aparece quando o cliente tem mais de um projeto. */
  showAllOption: boolean;
  selectProject: (value: string) => void;
  /** Período do filtro (LTFH, MTD, YTD), compartilhado entre filtros e gráficos. */
  period: MonitoringPeriod;
  selectPeriod: (period: MonitoringPeriod) => void;
  loading: boolean;
  error: string | null;
};

export const SelectedProjectContext =
  createContext<SelectedProjectContextValue | null>(null);

export function useSelectedProject(): SelectedProjectContextValue {
  const context = useContext(SelectedProjectContext);

  if (!context) {
    throw new Error(
      "useSelectedProject deve ser usado dentro de SelectedProjectProvider.",
    );
  }

  return context;
}
