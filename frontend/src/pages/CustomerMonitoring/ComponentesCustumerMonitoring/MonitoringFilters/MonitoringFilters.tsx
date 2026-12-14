import { useState } from "react";
import { Box, chakra, Flex, NativeSelect, Text } from "@chakra-ui/react";
import { PiCaretDown } from "react-icons/pi";
import {
  ALL_PROJECTS,
  useSelectedProject,
} from "../SelectedProjectProvider/selectedProjectContext";
import { formatCurrentMonthRange } from "./currentMonthRange";
import styles from "./MonitoringFilters.module.css";

type MonitoringPeriod = "day" | "month" | "year";

const periodOptions: { value: MonitoringPeriod; label: string }[] = [
  { value: "day", label: "Hoje" },
  { value: "month", label: "Mês" },
  { value: "year", label: "Ano" },
];

// Os períodos ainda são apenas visuais: não filtram nenhum dado.

function MonitoringFilters() {
  const { projects, selectedValue, showAllOption, selectProject, loading, error } =
    useSelectedProject();
  const [period, setPeriod] = useState<MonitoringPeriod>("month");

  const placeholder = loading
    ? "Carregando projetos..."
    : error
      ? error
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
          {periodOptions.map((option) => (
            <chakra.button
              key={option.value}
              type="button"
              aria-pressed={period === option.value}
              className={styles.tab}
              onClick={() => setPeriod(option.value)}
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
