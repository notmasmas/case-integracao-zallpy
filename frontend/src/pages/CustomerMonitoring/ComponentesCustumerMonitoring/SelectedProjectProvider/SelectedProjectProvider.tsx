import { useMemo, useState, type ReactNode } from "react";
import { useCustomerProjects } from "../../../../api/projects";
import {
  ALL_PROJECTS,
  SelectedProjectContext,
  type SelectedProjectContextValue,
} from "./selectedProjectContext";

type SelectedProjectProviderProps = {
  children: ReactNode;
};

function SelectedProjectProvider({ children }: SelectedProjectProviderProps) {
  const { projects, error, loading } = useCustomerProjects();
  // "Todos" é o padrão.
  const [chosenValue, setChosenValue] = useState<string>(ALL_PROJECTS);

  const value = useMemo<SelectedProjectContextValue>(() => {
    const showAllOption = projects.length > 1;

    let selectedValue = ALL_PROJECTS;
    if (projects.length === 1) {
      // Cliente com um único projeto: ele vem selecionado e "Todos" não aparece.
      selectedValue = projects[0].id;
    } else if (projects.some((project) => project.id === chosenValue)) {
      selectedValue = chosenValue;
    }

    const selectedProject =
      projects.find((project) => project.id === selectedValue) ?? null;

    return {
      projects,
      selectedValue,
      selectedProject,
      isAllSelected: projects.length > 1 && selectedValue === ALL_PROJECTS,
      showAllOption,
      selectProject: setChosenValue,
      loading,
      error,
    };
  }, [projects, chosenValue, loading, error]);

  return (
    <SelectedProjectContext.Provider value={value}>
      {children}
    </SelectedProjectContext.Provider>
  );
}

export default SelectedProjectProvider;
