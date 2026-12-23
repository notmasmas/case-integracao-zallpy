import { useEffect, useState } from "react";
import {
  getProjectIndicators,
  projectErrorMessage,
  type ProjectIndicators,
  type ProjectIndicatorsPeriod,
} from "../../../../api/projects";

type GenerationState = {
  key: string | null;
  byProject: Record<string, ProjectIndicators> | null;
  error: string | null;
};

/**
 * Busca GET /projects/{projectId}/indicators de cada projeto, em paralelo, no período dado.
 * Com um projeto alimenta o gráfico simples; com vários ("Todos"), as barras empilhadas.
 * Enquanto não houver endpoint consolidado (SCRUM-183), "Todos" é montado no front.
 */
export function useGenerationIndicators(
  projectIds: string[],
  period: ProjectIndicatorsPeriod,
) {
  const [state, setState] = useState<GenerationState>({
    key: null,
    byProject: null,
    error: null,
  });
  const key = projectIds.length > 0 ? `${period}:${projectIds.join(",")}` : null;

  useEffect(() => {
    if (!key) {
      return;
    }

    let active = true;
    const ids = key.slice(key.indexOf(":") + 1).split(",");

    Promise.all(ids.map((id) => getProjectIndicators(id, period)))
      .then((results) => {
        if (active) {
          const byProject: Record<string, ProjectIndicators> = {};
          results.forEach((indicators, index) => {
            byProject[ids[index]] = indicators;
          });
          setState({ key, byProject, error: null });
        }
      })
      .catch((error: unknown) => {
        if (active) {
          setState({
            key,
            byProject: null,
            error: projectErrorMessage(error, "Não foi possível carregar a geração do projeto."),
          });
        }
      });

    return () => {
      active = false;
    };
  }, [key, period]);

  const isCurrent = key !== null && state.key === key;

  return {
    byProject: isCurrent ? state.byProject : null,
    error: isCurrent ? state.error : null,
    loading: key !== null && !isCurrent,
  };
}
