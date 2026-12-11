import { useEffect, useState } from "react";
import {
  getProjectMonitoringMock,
  type ProjectMonitoring,
} from "../../customerMonitoring.mock";

// Ponto único de troca para a API: substituir o corpo por
// `api.get<ProjectMonitoring>(...)` quando o endpoint existir.
async function fetchProjectMonitoring(
  projectId: string,
): Promise<ProjectMonitoring> {
  return getProjectMonitoringMock(projectId);
}

type MonitoringState = {
  projectId: string | null;
  data: ProjectMonitoring | null;
  error: string | null;
};

export function useProjectMonitoring(projectId: string | null) {
  const [state, setState] = useState<MonitoringState>({
    projectId: null,
    data: null,
    error: null,
  });

  useEffect(() => {
    if (!projectId) {
      return;
    }

    let active = true;

    fetchProjectMonitoring(projectId)
      .then((data) => {
        if (active) {
          setState({ projectId, data, error: null });
        }
      })
      .catch(() => {
        if (active) {
          setState({
            projectId,
            data: null,
            error: "Não foi possível carregar o monitoramento do projeto.",
          });
        }
      });

    return () => {
      active = false;
    };
  }, [projectId]);

  const isCurrent = projectId !== null && state.projectId === projectId;

  return {
    data: isCurrent ? state.data : null,
    error: isCurrent ? state.error : null,
    loading: projectId !== null && !isCurrent,
  };
}
