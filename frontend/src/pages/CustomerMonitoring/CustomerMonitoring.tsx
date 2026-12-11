import { Box, Flex, Heading, Text } from "@chakra-ui/react";
import MonitoringCharts from "./ComponentesCustumerMonitoring/MonitoringCharts/MonitoringCharts";
import MonitoringFilters from "./ComponentesCustumerMonitoring/MonitoringFilters/MonitoringFilters";
import SelectedProjectProvider from "./ComponentesCustumerMonitoring/SelectedProjectProvider/SelectedProjectProvider";
import styles from "./CustomerMonitoring.module.css";

const lastUpdate = "09/12/2026 às 11:05";

function CustomerMonitoring() {
  return (
    <SelectedProjectProvider>
      <Box className={styles.page}>
        <Flex as="header" className={styles.header}>
          <Box>
            <Text className={styles.breadcrumb}>
              Painel do Cliente / Monitoramento
            </Text>
            <Heading as="h1" className={styles.title}>
              Monitoramento
            </Heading>
            <Text className={styles.subtitle}>
              Acompanhe a energia e os benefícios do seu projeto.
            </Text>
          </Box>

          <Flex className={styles.tags}>
            <Text as="span" className={`${styles.tag} ${styles.tagNeutral}`}>
              Última atualização: {lastUpdate}
            </Text>
            <Text as="span" className={`${styles.tag} ${styles.tagInfo}`}>
              Dados simulados · Fonte: PVGIS
            </Text>
          </Flex>
        </Flex>

        <MonitoringFilters />
        <MonitoringCharts />
      </Box>
    </SelectedProjectProvider>
  );
}

export default CustomerMonitoring;
