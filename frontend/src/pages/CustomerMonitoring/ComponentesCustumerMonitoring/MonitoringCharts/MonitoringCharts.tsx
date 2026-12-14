import { useMemo } from "react";
import { Box, Flex, Text } from "@chakra-ui/react";
import { useProjectIndicators } from "../../../../api/projects";
import { getConsolidatedMonitoringMock } from "../../customerMonitoring.mock";
import DailyGenerationChart, {
  type DailyGenerationDay,
  type DailyGenerationSeries,
} from "../DailyGenerationChart/DailyGenerationChart";
import EnergyGeneratedCard from "../EnergyGeneratedCard/EnergyGeneratedCard";
import { useSelectedProject } from "../SelectedProjectProvider/selectedProjectContext";
import { useProjectMonitoring } from "./useProjectMonitoring";
import styles from "./MonitoringCharts.module.css";

type ChartData = {
  days: DailyGenerationDay[];
  series: DailyGenerationSeries[];
  periodLabel: string;
};

function MonitoringCharts() {
  const {
    projects,
    selectedProject,
    isAllSelected,
    loading: loadingProjects,
  } = useSelectedProject();
  const { data, error, loading } = useProjectMonitoring(
    selectedProject?.id ?? null,
  );
  // Total do card "Energia gerada": energy.kwh de period=MONTH (≈ últimos 30 dias).
  const indicators = useProjectIndicators(selectedProject?.id ?? null, "MONTH");

  const chartData = useMemo<ChartData | null>(() => {
    if (isAllSelected) {
      // "Todos": barras empilhadas por projeto. Mock até a SCRUM-183.
      const consolidated = getConsolidatedMonitoringMock(projects).dailyGeneration;
      return {
        periodLabel: consolidated.periodLabel,
        series: consolidated.projects.map((project) => ({
          key: project.projectId,
          label: project.projectName,
        })),
        days: consolidated.days.map((day) => ({
          day: day.day,
          totalKwh: day.totalKwh,
          valuesKwh: day.projectsKwh,
        })),
      };
    }

    if (!data || !selectedProject) {
      return null;
    }

    return {
      periodLabel: data.dailyGeneration.periodLabel,
      series: [{ key: selectedProject.id, label: selectedProject.name }],
      days: data.dailyGeneration.days.map((day) => ({
        day: day.day,
        totalKwh: day.kwh,
        valuesKwh: { [selectedProject.id]: day.kwh },
      })),
    };
  }, [isAllSelected, projects, data, selectedProject]);

  if (loadingProjects || (!isAllSelected && loading)) {
    return <Text className={styles.status}>Carregando gráficos...</Text>;
  }

  if (!isAllSelected && error) {
    return <Text className={styles.status}>{error}</Text>;
  }

  if (!chartData) {
    return null;
  }

  return (
    <Flex className={styles.charts}>
      <Box className={styles.chart}>
        <DailyGenerationChart
          days={chartData.days}
          series={chartData.series}
          periodLabel={chartData.periodLabel}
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
