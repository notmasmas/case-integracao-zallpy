import { useMemo } from "react";
import { Box, Flex, Text } from "@chakra-ui/react";
import { useProjectIndicators, type ProjectIndicatorsPeriod } from "../../../../api/projects";
import DailyGenerationChart, {
  type DailyGenerationSeries,
  type GenerationPoint,
} from "../DailyGenerationChart/DailyGenerationChart";
import EnergyGeneratedCard from "../EnergyGeneratedCard/EnergyGeneratedCard";
import SavingsChart from "../SavingsChart/SavingsChart";
import { toSavingsChartData } from "../SavingsChart/savingsChartData";
import SavingsGeneratedCard from "../SavingsGeneratedCard/SavingsGeneratedCard";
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
  // Cards "Energia gerada" e "Economia gerada": uma única consulta no período do
  // seletor (US23); os dois cards usam a mesma resposta.
  const indicators = useProjectIndicators(
    selectedProject?.id ?? null,
    periodOption.apiPeriod,
  );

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

  // Gráfico "Economia Gerada (R$)": savings.series (R$ por barra, calculado no back)
  // das mesmas respostas do gráfico de geração, no período do filtro.
  const savingsChartData = useMemo(() => {
    const byProject = generation.byProject;
    return toSavingsChartData(
      chartProjects
        .filter((project) => byProject?.[project.id])
        .map((project) => ({
          projectId: project.id,
          projectName: project.name,
          series: byProject?.[project.id].savings.series ?? [],
        })),
    );
  }, [generation.byProject, chartProjects]);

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

  const savingsCard = (
    <SavingsGeneratedCard
      loading={indicators.loading}
      error={indicators.error}
      onRetry={indicators.refetch}
      hasData={indicators.indicators?.hasData ?? null}
      estimated={indicators.indicators?.savings.estimated ?? true}
      amountBrl={
        indicators.indicators ? Number(indicators.indicators.savings.amountBrl) : null
      }
      accumulatedBrl={
        indicators.indicators ? Number(indicators.indicators.savings.accumulatedBrl) : null
      }
      tariffBrlPerKwh={
        indicators.indicators ? Number(indicators.indicators.savings.tariffBrlPerKwh) : null
      }
    />
  );

  return (
    <Flex className={styles.section}>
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
        {/* Cards só com um projeto: "Todos" usa o endpoint consolidado (fora do escopo). */}
        {isAllSelected ? null : (
          <EnergyGeneratedCard
            loading={indicators.loading}
            error={indicators.error}
            periodLabel={periodOption.description}
            totalKwh={
              indicators.indicators ? Number(indicators.indicators.energy.kwh) : null
            }
          />
        )}
      </Flex>
      {/* Figma: gráfico de economia à esquerda, big number "Economia gerada" à direita. */}
      <Flex className={styles.charts}>
        <Box className={styles.chart}>
          <SavingsChart
            rows={savingsChartData.rows}
            series={savingsChartData.series}
            unit={chartData.unit}
            legendLabel={`Economia estimada · ${periodOption.description}`}
            currentLabel={currentBucketLabels[chartData.unit]}
          />
        </Box>
        {isAllSelected ? null : savingsCard}
      </Flex>
    </Flex>
  );
}

export default MonitoringCharts;
