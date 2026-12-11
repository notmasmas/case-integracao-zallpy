import { createContext, useContext } from "react";
import type { CustomerProject } from "../../../../api/projects";

export type SelectedProjectContextValue = {
  projects: CustomerProject[];
  selectedProject: CustomerProject | null;
  selectProject: (projectId: string) => void;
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
