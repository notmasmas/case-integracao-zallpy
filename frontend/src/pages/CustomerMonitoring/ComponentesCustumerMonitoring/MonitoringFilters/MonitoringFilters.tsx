import { Box, chakra, Flex, NativeSelect, Text } from "@chakra-ui/react";
import { PiCaretDown } from "react-icons/pi";
import {
  ALL_PROJECTS,
  useSelectedProject,
} from "../SelectedProjectProvider/selectedProjectContext";
import { monitoringPeriodOptions } from "../SelectedProjectProvider/monitoringPeriod";
import { formatCurrentMonthRange } from "./currentMonthRange";
import styles from "./MonitoringFilters.module.css";

function MonitoringFilters() {
  const {
    projects,
    selectedValue,
    showAllOption,
    selectProject,
    period,
    selectPeriod,
    loading,
    error,
  } = useSelectedProject();

  const placeholder = loading
    ? "Carregando projetos..."
    : error
      ? // A mensagem completa aparece na área dos gráficos.
        "Projetos indisponíveis"
      : "Nenhum projeto encontrado";
  const hasProjects = projects.length > 0;

  return (
    <Flex as="section" aria-label="Filtros" className={styles.filters}>
      <Box className={styles.group}>
        <label htmlFor="monitoring-project" className={styles.label}>
          Projeto
        </label>
        <NativeSelect.Root
          size="sm"
          disabled={!hasProjects}
          className={styles.selectRoot}
        >
          <NativeSelect.Field
            id="monitoring-project"
            className={styles.select}
            value={hasProjects ? selectedValue : ""}
            onChange={(event) => selectProject(event.currentTarget.value)}
          >
            {hasProjects ? (
              <>
                {showAllOption ? (
                  <option value={ALL_PROJECTS}>Todos</option>
                ) : null}
                {projects.map((project) => (
                  <option key={project.id} value={project.id}>
                    {project.name}
                  </option>
                ))}
              </>
            ) : (
              <option value="">{placeholder}</option>
            )}
          </NativeSelect.Field>
          <NativeSelect.Indicator className={styles.selectIndicator}>
            <PiCaretDown />
          </NativeSelect.Indicator>
        </NativeSelect.Root>
      </Box>

      <Box className={styles.group}>
        <Text id="monitoring-period" className={styles.label}>
          Período
        </Text>
        <Flex
          role="group"
          aria-labelledby="monitoring-period"
          className={styles.tabs}
        >
          {monitoringPeriodOptions.map((option) => (
            <chakra.button
              key={option.value}
              type="button"
              aria-pressed={period === option.value}
              data-tooltip={option.description}
              aria-label={`${option.label} (${option.description})`}
              className={styles.tab}
              onClick={() => selectPeriod(option.value)}
            >
              {option.label}
            </chakra.button>
          ))}
        </Flex>
      </Box>

      <Text className={styles.periodRange}>{formatCurrentMonthRange()}</Text>
    </Flex>
  );
}

export default MonitoringFilters;
