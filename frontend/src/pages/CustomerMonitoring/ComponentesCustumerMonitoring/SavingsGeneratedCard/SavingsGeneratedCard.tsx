import { useId } from "react";
import { Box, Flex, Text } from "@chakra-ui/react";
import {
  LuBanknote,
  LuChartColumn,
  LuCircleAlert,
  LuDollarSign,
  LuLoaderCircle,
} from "react-icons/lu";
import {
  formatBrl,
  formatTariffBrlPerKwh,
  getSavingsCardStatus,
} from "./savingsCardModel";
import styles from "./SavingsGeneratedCard.module.css";

type SavingsGeneratedCardProps = {
  /** Economia do período, em R$; null enquanto carrega ou se não houver valor. */
  amountBrl: number | null;
  /** Economia acumulada desde o início, em R$. */
  accumulatedBrl: number | null;
  /** Tarifa usada no cálculo, em R$/kWh. */
  tariffBrlPerKwh: number | null;
  /** null enquanto a resposta não chegou. */
  hasData: boolean | null;
  /** Exibe o selo "Estimativa". */
  estimated: boolean;
  loading?: boolean;
  error?: string | null;
  onRetry?: () => void;
  onChangePeriod?: () => void;
};

const PLACEHOLDER = "—";

function SavingsGeneratedCard({
  amountBrl,
  accumulatedBrl,
  tariffBrlPerKwh,
  hasData,
  estimated,
  loading = false,
  error = null,
  onRetry,
  onChangePeriod,
}: SavingsGeneratedCardProps) {
  const titleId = useId();
  const status = getSavingsCardStatus({
    loading: !!loading,
    error: error ?? null,
    hasData,
  });
  const isError = status === "error";

  const cardClass = isError ? `${styles.card} ${styles.cardError}` : styles.card;

  return (
    <Box
      as="section"
      aria-labelledby={titleId}
      aria-busy={status === "loading" ? "true" : undefined}
      className={cardClass}
    >
      <Flex className={styles.header}>
        <LuBanknote aria-hidden="true" className={styles.icon} />
        <Text as="h2" id={titleId} className={styles.title}>
          Economia gerada
        </Text>
        {estimated && <Text as="span" className={styles.badge}>Estimativa</Text>}
      </Flex>

      {status === "loading" && (
        <>
          <Flex className={`${styles.label} ${styles.loadingRow}`}>
            <LuLoaderCircle aria-hidden="true" className={styles.spinner} />
            <Text as="span" role="status">
              Calculando economia…
            </Text>
          </Flex>
          <span className={`${styles.skeleton} ${styles.skeletonValue}`} />
          <span className={`${styles.skeleton} ${styles.skeletonCaption}`} />
          <hr className={styles.divider} />
          <span className={styles.skeleton} />
          <span className={styles.skeleton} />
        </>
      )}

      {status === "empty" && (
        <>
          <LuChartColumn aria-hidden="true" className={styles.stateIcon} />
          <Text className={styles.stateTitle}>Sem dados neste período</Text>
          <Text className={styles.stateText}>
            A economia aparecerá quando houver dados de geração neste período.
          </Text>
          {onChangePeriod && (
            <button
              type="button"
              className={styles.linkButton}
              onClick={onChangePeriod}
            >
              Alterar período
            </button>
          )}
        </>
      )}

      {status === "error" && (
        <Flex direction="column">
          <LuCircleAlert aria-hidden="true" className={styles.stateIcon} />
          <Flex direction="column" role="alert">
            <Text className={`${styles.stateTitle} ${styles.stateTitleError}`}>
              Não foi possível estimar
            </Text>
            <Text className={styles.stateText}>
              Não foi possível calcular a economia. Tente carregar os dados novamente.
            </Text>
          </Flex>
          {onRetry && (
            <button
              type="button"
              className={styles.actionButton}
              onClick={onRetry}
            >
              Tentar novamente
            </button>
          )}
        </Flex>
      )}

      {status === "success" && (
        <>
          <Text className={styles.value}>
            {amountBrl === null ? PLACEHOLDER : formatBrl(amountBrl)}
          </Text>
          <Text className={styles.label}>No período selecionado</Text>
          <hr className={styles.divider} />
          <Flex className={styles.row}>
            <Text as="span" className={styles.rowLabel}>
              Acumulado desde o início
            </Text>
            <Text as="span" className={styles.rowValue}>
              {accumulatedBrl === null ? PLACEHOLDER : formatBrl(accumulatedBrl)}
            </Text>
          </Flex>
          <Flex className={styles.row}>
            <Text as="span" className={styles.rowLabel}>
              <LuDollarSign aria-hidden="true" />
              Taxa por kWh
            </Text>
            <Text as="span" className={styles.rowValue}>
              {tariffBrlPerKwh === null
                ? PLACEHOLDER
                : formatTariffBrlPerKwh(tariffBrlPerKwh)}
            </Text>
          </Flex>
        </>
      )}
    </Box>
  );
}

export default SavingsGeneratedCard;
