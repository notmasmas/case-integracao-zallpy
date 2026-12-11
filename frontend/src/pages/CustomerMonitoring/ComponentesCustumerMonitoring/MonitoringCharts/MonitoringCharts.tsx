import { Flex, Text } from "@chakra-ui/react";
import DailyGenerationChart from "../DailyGenerationChart/DailyGenerationChart";
import SavedEnergyChart from "../SavedEnergyChart/SavedEnergyChart";
import { useSelectedProject } from "../SelectedProjectProvider/selectedProjectContext";
import { useProjectMonitoring } from "./useProjectMonitoring";
import styles from "./MonitoringCharts.module.css";

function MonitoringCharts() {
  const { selectedProject, loading: loadingProjects } = useSelectedProject();
  const { data, error, loading } = useProjectMonitoring(
    selectedProject?.id ?? null,
  );

  if (loadingProjects || loading) {
    return <Text className={styles.status}>Carregando gráficos...</Text>;
  }

  if (error) {
    return <Text className={styles.status}>{error}</Text>;
  }

  if (!data) {
    return null;
  }

  return (
    <Flex className={styles.charts}>
      <DailyGenerationChart
        days={data.dailyGeneration.days}
        periodLabel={data.dailyGeneration.periodLabel}
      />
      <SavedEnergyChart months={data.savedEnergy} />
    </Flex>
  );
}

export default MonitoringCharts;
