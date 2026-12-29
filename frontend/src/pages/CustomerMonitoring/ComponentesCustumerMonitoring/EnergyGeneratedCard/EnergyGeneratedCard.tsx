import { useId } from "react";
import { Box, Flex, Text } from "@chakra-ui/react";
import { LuSun } from "react-icons/lu";
import { formatKwh } from "../chartTheme";
import styles from "./EnergyGeneratedCard.module.css";

type EnergyGeneratedCardProps = {
  /** Total gerado no período, em kWh; null enquanto carrega ou se houver erro. */
  totalKwh: number | null;
  loading?: boolean;
  /** Mensagem de erro da requisição; quando presente, substitui o texto de apoio. */
  error?: string | null;
  /** Período do seletor (US23), ex. "Últimas 24h". */
  periodLabel?: string;
};

function EnergyGeneratedCard({
  totalKwh,
  loading = false,
  error = null,
  periodLabel = "Últimos 30 dias",
}: EnergyGeneratedCardProps) {
  const titleId = useId();
  const value = loading
    ? "Carregando..."
    : error || totalKwh === null
      ? "—"
      : `${formatKwh(totalKwh)} kWh`;

  return (
    <Box as="section" aria-labelledby={titleId} className={styles.card}>
      <Flex className={styles.header}>
        <LuSun aria-hidden="true" className={styles.icon} />
        <Text as="h2" id={titleId} className={styles.title}>
          Energia gerada
        </Text>
      </Flex>
      <Text className={styles.value}>{value}</Text>
      <Text className={styles.label} role={error ? "alert" : undefined}>
        {error && !loading ? error : periodLabel}
      </Text>
    </Box>
  );
}

export default EnergyGeneratedCard;
