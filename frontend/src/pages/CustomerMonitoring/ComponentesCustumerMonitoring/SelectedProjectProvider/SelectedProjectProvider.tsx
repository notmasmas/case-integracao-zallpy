import { useMemo, useState, type ReactNode } from "react";
import { useCustomerProjects } from "../../../../api/projects";
import {
  SelectedProjectContext,
  type SelectedProjectContextValue,
} from "./selectedProjectContext";

type SelectedProjectProviderProps = {
  children: ReactNode;
};

function SelectedProjectProvider({ children }: SelectedProjectProviderProps) {
  const { projects, error, loading } = useCustomerProjects();
  const [selectedProjectId, setSelectedProjectId] = useState<string | null>(
    null,
  );

  const value = useMemo<SelectedProjectContextValue>(() => {
    const selectedProject =
      projects.find((project) => project.id === selectedProjectId) ??
      projects[0] ??
      null;

    return {
      projects,
      selectedProject,
      selectProject: setSelectedProjectId,
      loading,
      error,
    };
  }, [projects, selectedProjectId, loading, error]);

  return (
    <SelectedProjectContext.Provider value={value}>
      {children}
    </SelectedProjectContext.Provider>
  );
}

export default SelectedProjectProvider;
