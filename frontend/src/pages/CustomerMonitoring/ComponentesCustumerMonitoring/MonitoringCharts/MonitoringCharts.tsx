import { useMemo } from "react";
import { Box, Flex, Text } from "@chakra-ui/react";
import { useProjectIndicators, type ProjectIndicatorsPeriod } from "../../../../api/projects";
import DailyGenerationChart, {
  type DailyGenerationSeries,
  type GenerationPoint,
} from "../DailyGenerationChart/DailyGenerationChart";
import EnergyGeneratedCard from "../EnergyGeneratedCard/EnergyGeneratedCard";
import { monitoringPeriodOption } from "../SelectedProjectProvider/monitoringPeriod";
import { useSelectedProject } from "../SelectedProjectProvider/selectedProjectContext";
import {
  buildGenerationPoints,
  currentBucketLabels,
  generationTitles,
  type EnergyUnit,
} from "./generationPoints";
import { useGenerationIndicators } from "./useGenerationIndicators";
import styles from "./MonitoringCharts.module.css";

// Tamanho de cada barra que a API devolve para cada período.
const unitByPeriod: Record<ProjectIndicatorsPeriod, EnergyUnit> = {
  DAY: "HOUR",
  WEEK: "DAY",
  MONTH: "WEEK",
  YEAR: "MONTH",
};

type ChartData = {
  unit: EnergyUnit;
  points: GenerationPoint[];
  series: DailyGenerationSeries[];
};

function MonitoringCharts() {
  const {
    projects,
    selectedProject,
    isAllSelected,
    period,
    loading: loadingProjects,
    error: projectsError,
  } = useSelectedProject();
  const periodOption = monitoringPeriodOption(period);

  // "Todos": todos os projetos do cliente; senão, só o selecionado.
  const chartProjects = useMemo(
    () => (isAllSelected ? projects : selectedProject ? [selectedProject] : []),
    [isAllSelected, projects, selectedProject],
  );
  const projectIds = useMemo(
    () => chartProjects.map((project) => project.id),
    [chartProjects],
  );
  const generation = useGenerationIndicators(projectIds, periodOption.apiPeriod);
  // Total do card "Energia gerada": energy.kwh de period=MONTH (≈ últimos 30 dias).
  const indicators = useProjectIndicators(selectedProject?.id ?? null, "MONTH");

  const chartData = useMemo<ChartData | null>(() => {
    const byProject = generation.byProject;
    if (!byProject) {
      return null;
    }

    const withIndicators = chartProjects
      .filter((project) => byProject[project.id])
      .map((project) => ({ id: project.id, indicators: byProject[project.id] }));
    const unit =
      withIndicators[0]?.indicators.energy.unit ?? unitByPeriod[periodOption.apiPeriod];

    return {
      unit,
      points: buildGenerationPoints(withIndicators, unit),
      series: chartProjects.map((project) => ({ key: project.id, label: project.name })),
    };
  }, [generation.byProject, chartProjects, periodOption.apiPeriod]);

  if (loadingProjects || generation.loading) {
    return <Text className={styles.status}>Carregando gráficos...</Text>;
  }

  const error = projectsError ?? generation.error;
  if (error) {
    return (
      <Text role="alert" className={styles.status}>
        {error}
      </Text>
    );
  }

  if (!chartData) {
    return null;
  }

  return (
    <Flex className={styles.charts}>
      <Box className={styles.chart}>
        <DailyGenerationChart
          title={generationTitles[chartData.unit]}
          points={chartData.points}
          series={chartData.series}
          legendLabel={`Geração simulada · ${periodOption.description}`}
          currentLabel={currentBucketLabels[chartData.unit]}
        />
      </Box>
      {/* "Todos" ainda não tem dado consolidado no backend (SCRUM-183). */}
      {isAllSelected ? null : (
        <EnergyGeneratedCard
          loading={indicators.loading}
          error={indicators.error}
          totalKwh={
            indicators.indicators ? Number(indicators.indicators.energy.kwh) : null
          }
        />
      )}
    </Flex>
  );
}

export default MonitoringCharts;
