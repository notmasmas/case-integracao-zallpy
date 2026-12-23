import { Text } from "@chakra-ui/react";
import { formatLastUpdate, useProjectIndicators } from "../../../../api/projects";
import { useSelectedProject } from "../SelectedProjectProvider/selectedProjectContext";

type LastUpdateTagProps = {
  className?: string;
};

// O lastUpdatedAt é a última leitura do projeto e não depende do período;
// usamos MONTH porque é o período padrão da tela.
const indicatorsPeriod = "MONTH";

function LastUpdateTag({ className }: LastUpdateTagProps) {
  const { selectedProject, loading: loadingProjects } = useSelectedProject();
  const { indicators, error, loading } = useProjectIndicators(
    selectedProject?.id ?? null,
    indicatorsPeriod,
  );

  let value: string;

  if (loadingProjects || loading) {
    value = "carregando...";
  } else if (error || !selectedProject) {
    value = "indisponível";
  } else if (!indicators?.lastUpdatedAt) {
    value = "sem leituras";
  } else {
    value = formatLastUpdate(indicators.lastUpdatedAt) ?? "indisponível";
  }

  return (
    <Text as="span" className={className}>
      Última atualização: {value}
    </Text>
  );
}

export default LastUpdateTag;
